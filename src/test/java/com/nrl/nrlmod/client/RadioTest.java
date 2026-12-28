package com.nrl.nrlmod.client;

import com.nrl.nrlmod.audio.AudioCapture;
import com.nrl.nrlmod.audio.AudioPlayer;
import com.nrl.nrlmod.client.gui.CheckingCanvas;
import com.nrl.nrlmod.client.gui.NRLHUDOverlay;
import com.nrl.nrlmod.client.gui.RadioPanel;
import com.nrl.nrlmod.config.ConnectionProfile;
import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLPacket;
import com.nrl.nrlmod.network.NRLProtocol;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

/** 仅使用回环网络，测试时不枚举或打开任何真实音频设备。 */
@Timeout(12)
class RadioTest {
    private final DatagramSocket server;
    private final HttpServer directory;
    private final String oldPlatform = NRLConfig.PLATFORM_HOST.get();
    private final AtomicInteger opens = new AtomicInteger();
    private final CountDownLatch micGate = new CountDownLatch(1);
    private final CountDownLatch closed = new CountDownLatch(1);
    private SocketAddress client;
    private final NRLRadioManager radio = new NRLRadioManager(
            () -> new AudioPlayer() {
                @Override public boolean open() { return false; }
            },
            callback -> new AudioCapture(callback) {
                private boolean active;
                @Override public boolean open() {
                    opens.incrementAndGet();
                    try {
                        return micGate.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                }
                @Override public void setPTT(boolean active) { this.active = active; }
                @Override public boolean isPTTActive() { return active; }
                @Override public void close() { closed.countDown(); }
            });

    RadioTest() throws Exception {
        server = new DatagramSocket(new InetSocketAddress("127.0.0.1", 0));
        server.setSoTimeout(4000);
        directory = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }

    @BeforeEach
    void setup() {
        NRLConfig.PLATFORM_HOST.set("http://127.0.0.1:" + directory.getAddress().getPort());
        directory.createContext("/platform/list", exchange -> {
            byte[] json = """
                    {"code":20000,"data":{"items":[null,{"host":"invalid","port":-1},
                    {"name":"本地台","host":"127.0.0.1","port":"60050","online":3,"total":20}]}}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, json.length);
            exchange.getResponseBody().write(json);
            exchange.close();
        });
        directory.start();
    }

    @AfterEach
    void cleanup() {
        micGate.countDown();
        radio.disconnect();
        server.close();
        directory.stop(0);
        NRLConfig.PLATFORM_HOST.set(oldPlatform);
    }

    private void connect() throws Exception {
        String port = Integer.toString(server.getLocalPort());
        radio.connect(new ConnectionProfile("127.0.0.1", port, "TEST", "1", "42", ""), "测试台").get();
        NRLPacket hello = receive();
        assertEquals(NRLProtocol.TYPE_HEARTBEAT, hello.getType());
        assertEquals(0, hello.getCount());
        assertEquals(NRLProtocol.OP_GET_GROUP_LIST, receive().getData()[0]);
        assertFalse(radio.isOnline(), "发送心跳不代表服务器已响应");
        assertFalse(radio.isCurrentServer("127.0.0.1", port));
        reply(hello);
        await(radio::isOnline);
        assertTrue(radio.isCurrentServer("127.0.0.1", port));
        assertFalse(radio.isCurrentServer("127.0.0.1", "0"));
        assertEquals("测试台", radio.getCurrentServerName());
        assertEquals("TEST-1", radio.getIdentity());
    }

    @Test
    void directoryChannelMessagesAndReconnect() throws Exception {
        assertFalse(radio.sendTextMessage("保留草稿"));
        connect();
        await(() -> !radio.isFetchingServers());
        assertEquals(1, radio.getServerList().size());
        assertEquals("本地台", radio.getServerList().get(0).name);
        assertFalse(radio.fetchServerList());
        assertEquals(0, opens.get());
        NRLPacket groups = NRLPacket.createGetGroupList("S", 1, 5, "", 200);
        groups.setData("\u00020,大厅\n1,一号\n错误\n1,华东,测试\n".getBytes(StandardCharsets.UTF_8));
        reply(groups);
        await(() -> radio.getGroups().size() == 2);
        assertEquals("华东,测试", radio.getGroups().get(1).name);
        radio.switchGroup(1);
        assertEquals(0, radio.getGroup().id);
        assertEquals(1, radio.getPendingGroup());
        radio.startPTT();
        assertFalse(radio.isPTTRequested());
        assertFalse(radio.sendTextMessage("不能错发"));
        reply(NRLPacket.createTextMessage("OTHER", 2, 5, "", 107, "1,这是普通消息"));
        await(() -> !radio.getMessages().isEmpty());
        assertEquals(0, radio.getGroup().id);
        assertEquals("1,这是普通消息", radio.pollChat().content);
        reply(NRLPacket.createTextMessage("SERVER", 1, 5, "", 200, "1,华东,测试"));
        await(() -> radio.getPendingGroup() < 0);
        assertEquals(1, radio.getGroup().id);
        assertEquals("华东,测试", radio.getGroup().name);
        assertTrue(radio.sendTextMessage("hello"));
        assertTrue(radio.getMessages().get(2).isSelf());
        assertEquals("hello", radio.pollChat().content);

        radio.disconnect();
        assertFalse(radio.isOnline());
        assertEquals(0, radio.getGroup().id);
        assertTrue(radio.getGroups().isEmpty());
        assertTrue(radio.getMessages().isEmpty());
        assertEquals("", radio.getIdentity());
    }

    @Test
    void releasingWhileMicrophoneOpensCannotStartTransmission() throws Exception {
        connect();
        radio.startPTT();
        await(() -> opens.get() == 1);
        radio.stopPTT();
        micGate.countDown();
        assertTrue(closed.await(3, TimeUnit.SECONDS));
        assertFalse(radio.isPTTActive());
        assertFalse(radio.isPTTRequested());
    }

    @Test
    void confirmedConflictAndPttEndPacket() throws Exception {
        connect();
        reply(NRLPacket.createHeartbeat("TEST", 1, 55, "", 100));
        await(() -> radio.getIdentity().equals("TEST-2"));
        micGate.countDown();
        radio.startPTT();
        await(radio::isPTTActive);
        radio.stopPTT();
        NRLPacket end;
        do {
            end = receive();
        } while (end.getType() == NRLProtocol.TYPE_HEARTBEAT);
        assertEquals(NRLProtocol.TYPE_VOICE_G711, end.getType());
        assertEquals(0, end.getData().length);
        assertEquals(0, end.getStatus());
        assertEquals(2, end.getSsid());
        assertFalse(radio.isPTTActive());
    }

    @Test
    void cancelledConnectionCannotRevive() throws Exception {
        for (int i = 0; i < 10; i++) {
            var attempt = radio.connect(new ConnectionProfile("127.0.0.1", "38688", "TEST", "1", "1", ""), "");
            radio.disconnect();
            attempt.get();
            assertEquals(NRLRadioManager.ConnectionState.DISCONNECTED, radio.getState());
        }
    }

    @Test
    void longChannelListSupportsKeyboardAndSelectionWithoutAccidentalSend() throws Exception {
        connect();
        StringBuilder csv = new StringBuilder("\u0002");
        for (int i = 0; i < 50; i++) csv.append(i).append(",超长频道名称 Main Station ".repeat(6)).append(i).append('\n');
        NRLPacket groups = NRLPacket.createGetGroupList("REMOTE", 3, 1, "", 200);
        groups.setData(csv.toString().getBytes(StandardCharsets.UTF_8));
        reply(groups);
        await(() -> radio.getGroups().size() == 50);
        RadioPanel panel = new RadioPanel(radio, () -> {});
        CheckingCanvas c = new CheckingCanvas("zh_cn");
        paint(panel, c, 320, 240);
        click(panel, "tab.1");
        paint(panel, c, 320, 240);
        click(panel, "field.search");
        assertTrue(panel.editing());
        assertFalse(panel.wheel(0, 0, -1));
        for (int i = 0; i < 21; i++) {
            panel.key(RadioPanel.Key.DOWN, false);
            paint(panel, c, 320, 240);
        }
        assertEquals("channel.20", panel.focused().id);
        assertEquals(0, radio.getGroup().id);
        panel.key(RadioPanel.Key.ENTER, false);
        assertEquals(20, radio.getPendingGroup());
        paint(panel, c, 320, 240);
        assertTrue(c.drawn.contains("切换中"));
        reply(NRLPacket.createTextMessage("SERVER", 1, 1, "", 200, "20,切换成功"));
        await(() -> radio.getGroup().id == 20);
        paint(panel, c, 320, 240);
        assertTrue(c.drawn.contains("当前"));
        click(panel, "field.search");
        panel.focused().input.value = "no-match";
        paint(panel, c, 320, 240);
        assertTrue(c.drawn.contains("没有匹配的频道"));
    }

    @Test
    void historyWrapScrollAndLatest() throws Exception {
        connect();
        for (int i = 0; i < 15; i++) {
            reply(NRLPacket.createTextMessage("TESTB", 1, 123, "", 101, "Line " + i + "  这里是一条长文本".repeat(6)));
        }
        await(() -> radio.getMessages().size() == 15);
        RadioPanel panel = new RadioPanel(radio, () -> {});
        CheckingCanvas c = new CheckingCanvas("en_us");
        paint(panel, c, 320, 240);
        click(panel, "tab.2");
        paint(panel, c, 320, 240);
        assertTrue(panel.wheel(120, 120, 1));
        paint(panel, c, 320, 240);
        var before = c.drawn.stream().filter(t -> t.contains("Line ")).toList();
        assertFalse(before.isEmpty());
        reply(NRLPacket.createTextMessage("XYZ", 1, 123, "", 101, "End of history"));
        await(() -> radio.getMessages().size() == 16);
        paint(panel, c, 320, 240);
        assertEquals(before, c.drawn.stream().filter(t -> t.contains("Line ")).toList());
        click(panel, "latest");
        paint(panel, c, 320, 240);
        assertTrue(c.drawn.stream().anyMatch(t -> t.contains("End of history")));
    }

    @Test
    void hudRespectsCornersAndLongText() throws Exception {
        connect();
        reply(NRLPacket.createTextMessage("SERVER", 1, 5, "", 200, "1," + "超长名称".repeat(50)));
        await(() -> radio.getGroup().id == 1);
        CheckingCanvas canvas = new CheckingCanvas("en_us");
        try {
            for (int i = 0; i < 4; i++) {
                NRLConfig.HUD_CORNER.set(i);
                for (int offset : new int[]{Integer.MIN_VALUE, 4, 28, 90, 155, Integer.MAX_VALUE}) {
                    NRLConfig.HUD_X.set(offset);
                    NRLConfig.HUD_Y.set(offset);
                    for (int w : new int[]{120, 176, 256, 257, 288, 319, 320, 360, 480, 854}) {
                        canvas.resize(w, 120);
                        NRLHUDOverlay.render(canvas, w, 120, radio);
                        assertTrue(canvas.drawn.contains("No output"));
                        for (int height : new int[]{152, 178, 240, 270, 450}) {
                            canvas.resize(w, height);
                            NRLHUDOverlay.render(canvas, w, height, radio);
                            assertTrue(canvas.drawn.contains("No output"));
                            canvas.assertClear(w / 2 - 122, height - 64, 244, 64);
                            canvas.assertClear(w - 160, 0, 160, 32);
                            if (w >= 256) canvas.assertClear(w / 2 - 8, height / 2 - 8, 16, 16);
                        }
                    }
                }
            }
            radio.toggleMute();
            canvas.resize(320, 240);
            NRLHUDOverlay.render(canvas, 320, 240, radio);
            assertTrue(canvas.drawn.contains("Muted"));
            radio.disconnect();
            canvas.resize(320, 240);
            NRLHUDOverlay.render(canvas, 320, 240, radio);
            assertTrue(canvas.drawn.isEmpty());
        } finally {
            NRLConfig.HUD_CORNER.set(0);
            NRLConfig.HUD_X.set(4);
            NRLConfig.HUD_Y.set(4);
        }
    }

    private static void paint(RadioPanel panel, CheckingCanvas c, int w, int h) {
        c.resize(w, h);
        panel.draw(c, w, h, -1, -1, true);
    }

    private static void click(RadioPanel panel, String id) {
        var item = panel.controls().stream().filter(ctrl -> ctrl.id.equals(id)).findFirst().orElseThrow();
        assertTrue(panel.click(item.x + 1, item.y + 1));
    }

    private NRLPacket receive() throws Exception {
        DatagramPacket wire = new DatagramPacket(new byte[4096], 4096);
        server.receive(wire);
        client = wire.getSocketAddress();
        return NRLPacket.decode(Arrays.copyOf(wire.getData(), wire.getLength()));
    }

    private void reply(NRLPacket packet) throws Exception {
        byte[] bytes = packet.encode();
        server.send(new DatagramPacket(bytes, bytes.length, client));
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        while (!condition.getAsBoolean() && System.nanoTime() < end) Thread.sleep(10);
        assertTrue(condition.getAsBoolean(), "等待本地模拟服务响应超时");
    }
}
