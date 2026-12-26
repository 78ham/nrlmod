package com.nrl.nrlmod.client;

import com.nrl.nrlmod.NRLMod;
import com.nrl.nrlmod.audio.AudioCapture;
import com.nrl.nrlmod.audio.AudioPlayer;
import com.nrl.nrlmod.config.ConnectionProfile;
import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLPacket;
import com.nrl.nrlmod.network.NRLProtocol;
import com.nrl.nrlmod.network.NRLUDPClient;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * 无线电会话。耗时的 DNS、音频设备和 HTTP 操作在后台执行。
 * 所有回调检查所属会话，读界面只需读取不可变快照。
 */
public final class NRLRadioManager {
    public enum ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }

    private static final NRLRadioManager INSTANCE = new NRLRadioManager(
            () -> new AudioPlayer(NRLConfig.AUDIO_OUTPUT_DEVICE.get()),
            callback -> new AudioCapture(callback, NRLConfig.AUDIO_INPUT_DEVICE.get()));

    private final Supplier<AudioPlayer> playerFactory;
    private final Function<Consumer<byte[]>, AudioCapture> captureFactory;
    private final ServerDirectory directory = new ServerDirectory();
    private final Map<String, OnlineDevice> devices = new ConcurrentHashMap<>();
    private final ArrayBlockingQueue<TextMessage> chat = new ArrayBlockingQueue<>(100);
    private volatile List<TextMessage> messages = Collections.emptyList();
    private volatile List<GroupInfo> groups = Collections.emptyList();

    private volatile ConnectionState state = ConnectionState.DISCONNECTED;
    private volatile String status = "status.disconnected";
    private volatile long statusUntil;
    private volatile NRLUDPClient udp;
    private volatile AudioCapture capture;
    private volatile AudioPlayer player;
    private volatile boolean muted;
    private volatile String serverName = "";
    private volatile ConnectionProfile active;
    private volatile GroupInfo group = new GroupInfo(0, "");
    private volatile int pendingGroup = -1;
    private volatile String speaker = "";
    private volatile long lastVoiceTime;
    private long lastGroupRefresh;
    private long switchTime;
    private long lastSsidChange;
    private long session, inputRequest, outputRequest;
    private volatile boolean pttRequested;

    NRLRadioManager(Supplier<AudioPlayer> playerFactory, Function<Consumer<byte[]>, AudioCapture> captureFactory) {
        this.playerFactory = playerFactory;
        this.captureFactory = captureFactory;
    }

    public static NRLRadioManager getInstance() { return INSTANCE; }

    public CompletableFuture<Void> connect() {
        return connect(ConnectionProfile.current(), "");
    }

    /** 在发起连接时冻结整套配置，后续编辑不会改变已经建立的会话。 */
    public synchronized CompletableFuture<Void> connect(ConnectionProfile profile, String name) {
        if (profile.error() != null) {
            status = profile.error();
            return CompletableFuture.completedFuture(null);
        }
        if (state != ConnectionState.DISCONNECTED) disconnect();
        long attempt = ++session;
        active = profile;
        serverName = name.isEmpty() ? profile.host : name;
        state = ConnectionState.CONNECTING;
        statusUntil = 0;
        status = "status.connecting";
        muted = NRLConfig.AUDIO_MUTED_ON_START.get();
        return CompletableFuture.runAsync(() -> {
            try {
                NRLUDPClient client = new NRLUDPClient(profile.host, Integer.parseInt(profile.port),
                        profile.callSign, Integer.parseInt(profile.ssid), Integer.parseInt(profile.dmrId), profile.password);
                synchronized (this) {
                    if (attempt != session) return;
                    udp = client;
                    client.setPacketReceiver(packet -> receive(client, packet));
                    if (!client.connect()) {
                        disconnect();
                        status = "error.connect";
                        return;
                    }
                    state = ConnectionState.CONNECTED;
                    status = "status.connected";
                    int initial = NRLConfig.DEFAULT_GROUP_ID.get();
                    if (initial > 0 && client.switchGroup(initial)) {
                        pendingGroup = initial;
                        switchTime = System.currentTimeMillis();
                    }
                    refreshGroupList();
                    directory.refresh();
                    reloadOutput();
                }
            } catch (RuntimeException failure) {
                synchronized (this) {
                    if (attempt != session) return;
                    disconnect();
                    status = "error.connect";
                    NRLMod.LOGGER.log(Level.WARNING, "[NRL] 连接失败", failure);
                }
            }
        });
    }

    public synchronized void disconnect() {
        session++;
        outputRequest++;
        stopPTT();
        if (udp != null) udp.disconnect();
        udp = null;
        if (player != null) player.close();
        player = null;
        muted = false;
        state = ConnectionState.DISCONNECTED;
        statusUntil = 0;
        status = "status.disconnected";
        active = null;
        serverName = "";
        group = new GroupInfo(0, "");
        pendingGroup = -1;
        speaker = "";
        lastVoiceTime = lastGroupRefresh = lastSsidChange = 0;
        messages = Collections.emptyList();
        groups = Collections.emptyList();
        devices.clear();
        chat.clear();
    }

    /** 切换设备时，过期的打开请求不能替换当前设备。 */
    public synchronized void reloadOutput() {
        if (!isConnected()) return;
        long request = ++outputRequest;
        if (player != null) player.close();
        player = null;
        CompletableFuture.runAsync(() -> {
            AudioPlayer candidate = playerFactory.get();
            boolean installed = false;
            try {
                boolean ready = candidate.open();
                synchronized (this) {
                    if (request != outputRequest || !ready) return;
                    candidate.setMuted(muted);
                    candidate.startPlayback();
                    player = candidate;
                    installed = true;
                }
            } catch (RuntimeException failure) {
                NRLMod.LOGGER.log(Level.WARNING, "[NRL] 音频输出不可用", failure);
            } finally {
                if (!installed) candidate.close();
            }
        });
    }

    /** 仅按下 PTT 才申请麦克风。释放、失焦或断开时取消尚未完成的打开请求。 */
    public synchronized void startPTT() {
        if (!isOnline() || pendingGroup >= 0 || pttRequested) return;
        pttRequested = true;
        long request = ++inputRequest;
        CompletableFuture.runAsync(() -> {
            AudioCapture candidate = captureFactory.apply(frame -> transmit(request, frame));
            boolean installed = false;
            try {
                synchronized (this) {
                    if (request != inputRequest) return;
                }
                boolean ready = candidate.open();
                synchronized (this) {
                    if (request != inputRequest) return;
                    if (!ready) {
                        announce("error.microphone");
                        return;
                    }
                    candidate.setPTT(true);
                    capture = candidate;
                    installed = true;
                }
            } catch (RuntimeException failure) {
                synchronized (this) {
                    if (request == inputRequest) announce("error.microphone");
                }
                NRLMod.LOGGER.log(Level.WARNING, "[NRL] 麦克风不可用", failure);
            } finally {
                if (!installed) candidate.close();
            }
        });
    }

    private synchronized void transmit(long request, byte[] frame) {
        if (inputRequest == request && isPTTActive() && udp != null) udp.sendVoiceG711(frame, true);
    }

    public synchronized void stopPTT() {
        pttRequested = false;
        inputRequest++;
        if (capture == null) return;
        AudioCapture old = capture;
        capture = null;
        old.close();
        if (udp != null) udp.sendVoiceG711(new byte[0], false);
        status = "status.connected";
    }

    public synchronized void toggleMute() {
        if (!isConnected()) return;
        muted = !muted;
        if (player != null) player.setMuted(muted);
        announce(muted ? "status.muted" : "status.listening");
    }

    public boolean fetchServerList() { return directory.refresh(); }
    public boolean isFetchingServers() { return directory.isFetching(); }
    public boolean serverListFailed() { return directory.hasFailed(); }
    public List<ServerInfo> getServerList() { return directory.entries(); }

    public boolean isCurrentServer(String host, String port) {
        ConnectionProfile profile = active;
        return isOnline() && profile != null && profile.host.equalsIgnoreCase(host)
                && ConnectionProfile.inRange(port, 1, 65535) && Integer.parseInt(profile.port) == Integer.parseInt(port);
    }

    public synchronized boolean refreshGroupList() {
        long now = System.currentTimeMillis();
        if (!isConnected() || now - lastGroupRefresh < 5000) return false;
        lastGroupRefresh = now;
        udp.requestGroupList();
        return true;
    }

    public synchronized void switchGroup(int id) {
        if (!isOnline() || id < 0 || pendingGroup >= 0) return;
        stopPTT();
        if (!udp.switchGroup(id)) return;
        pendingGroup = id;
        switchTime = System.currentTimeMillis();
    }

    /** 客户端线程定期清理过期状态。 */
    public synchronized void tick() {
        long now = System.currentTimeMillis();
        if (pendingGroup >= 0 && now - switchTime >= NRLProtocol.ONLINE_TIMEOUT_MS) {
            pendingGroup = -1;
            announce("error.switch");
        }
        if (pttRequested && !isOnline()) stopPTT();
        devices.values().removeIf(device -> !device.isOnline());
    }

    /** 发送失败时返回 false，界面保留输入草稿。 */
    public synchronized boolean sendTextMessage(String text) {
        if (text.trim().isEmpty() || pendingGroup >= 0 || !isOnline() || !udp.sendTextMessage(text)) return false;
        append(new TextMessage(active.callSign, text, TextMessage.SELF));
        return true;
    }

    private synchronized void receive(NRLUDPClient source, NRLPacket packet) {
        if (udp != source || !isConnected()) return;
        byte[] data = packet.getData();
        switch (packet.getType() & 255) {
            case NRLProtocol.TYPE_VOICE_G711:
            case NRLProtocol.TYPE_SERVER_VOICE:
                String who = packet.getCallSignStr() + "-" + packet.getSsid();
                if (data.length == 0) {
                    if (who.equals(speaker)) speaker = "";
                    break;
                }
                if (!who.equals(speaker) && player != null) player.clearQueue();
                speaker = who;
                lastVoiceTime = System.currentTimeMillis();
                if (player != null && !muted) player.offerFrame(data);
                break;
            case NRLProtocol.TYPE_TEXT_MESSAGE:
                receiveText(packet);
                break;
            case NRLProtocol.TYPE_HEARTBEAT:
                heartbeat(source, packet);
                break;
            case NRLProtocol.TYPE_DEVICE_OP:
                if (data.length > 0 && data[0] == NRLProtocol.OP_GET_GROUP_LIST) {
                    groups = parseGroups(new String(data, 1, data.length - 1, StandardCharsets.UTF_8));
                    for (GroupInfo item : groups) {
                        if (item.id == group.id) group = item;
                    }
                }
                break;
            default:
                break;
        }
    }

    private void receiveText(NRLPacket packet) {
        String raw = new String(packet.getData(), StandardCharsets.UTF_8);
        String content = NRLPacket.parseTextMessage(packet.getData());
        String sender = packet.getCallSignStr();
        // [text]123,hello 是普通聊天。只让服务器的频道回执更新当前频道。
        boolean server = packet.getDevModel() == NRLProtocol.DEVMODEL_SERVER;
        boolean control = (server || pendingGroup >= 0) && raw.equals(content)
                || server && raw.startsWith(NRLProtocol.MSG_PREFIX_TEXT);
        int comma = content.indexOf(',');
        if (control && comma > 0 && comma + 1 < content.length()
                && ConnectionProfile.inRange(content.substring(0, comma), 0, Integer.MAX_VALUE)) {
            int id = Integer.parseInt(content.substring(0, comma));
            if (id == pendingGroup || (server && pendingGroup < 0)) {
                group = new GroupInfo(id, content.substring(comma + 1).trim());
                pendingGroup = -1;
                announce("status.switched");
                append(new TextMessage("", id + " " + group.name, TextMessage.SYSTEM));
                return;
            }
        }
        boolean self = sender.equalsIgnoreCase(active.callSign) && packet.getSsid() == udp.getSsid();
        if (self && !messages.isEmpty()) {
            TextMessage last = messages.get(messages.size() - 1);
            if (last.isSelf() && last.content.equals(content) && System.currentTimeMillis() - last.timestamp < 3000) return;
        }
        append(new TextMessage(sender, content, self ? TextMessage.SELF : TextMessage.NORMAL));
    }

    private void append(TextMessage message) {
        int start = Math.max(0, messages.size() - 99);
        List<TextMessage> snapshot = new ArrayList<>(messages.subList(start, messages.size()));
        snapshot.add(message);
        messages = Collections.unmodifiableList(snapshot);
        if (!message.isSystem()) chat.offer(message);
    }

    /** 聊天通知只由游戏线程消费。 */
    public synchronized TextMessage pollChat() { return chat.poll(); }

    static List<GroupInfo> parseGroups(String csv) {
        Map<Integer, GroupInfo> result = new LinkedHashMap<>();
        for (String line : csv.split("\n")) {
            String[] parts = line.split(",", 2);
            if (parts.length != 2 || !ConnectionProfile.inRange(parts[0].trim(), 0, Integer.MAX_VALUE)) continue;
            int id = Integer.parseInt(parts[0].trim());
            String name = parts[1].trim();
            if (!name.isEmpty()) result.put(id, new GroupInfo(id, name));
        }
        return Collections.unmodifiableList(new ArrayList<>(result.values()));
    }

    private void heartbeat(NRLUDPClient source, NRLPacket packet) {
        String call = packet.getCallSignStr();
        if (call.isEmpty()) return;
        devices.put(call + "-" + packet.getSsid(), new OnlineDevice(System.currentTimeMillis()));
        if (!NRLConfig.DEVICE_SSID_AUTO_SUFFIX.get() || !call.equalsIgnoreCase(active.callSign)
                || source.getSsid() != packet.getSsid()) return;
        int id = Integer.parseInt(active.dmrId);
        // 回显自身心跳不是冲突。不同设备型号或不同 DMR ID 才是可确认的冲突。
        if (packet.getDevModel() == NRLProtocol.DEVMODEL_MC_CLIENT && packet.getDmrid() == id) return;
        long now = System.currentTimeMillis();
        if (now - lastSsidChange < 3000) return;
        int next = source.getSsid();
        for (int i = 0; i < 255; i++) {
            next = next % 255 + 1;
            if (!devices.containsKey(call + "-" + next)) {
                source.updateDeviceInfo(active.callSign, next, id, active.password);
                source.sendHeartbeat();
                lastSsidChange = now;
                announce("status.ssid");
                break;
            }
        }
    }

    public ConnectionState getState() { return state; }
    private void announce(String key) {
        statusUntil = System.currentTimeMillis() + 4000;
        status = key;
    }

    public String getStatusKey() {
        if (isPTTActive()) return "status.transmit";
        if (pendingGroup >= 0) return "status.switching";
        if (isConnected() && System.currentTimeMillis() >= statusUntil) return "status.connected";
        return status;
    }

    public boolean isConnected() { return state == ConnectionState.CONNECTED; }
    public boolean isMuted() { return muted; }
    public boolean isPTTRequested() { return pttRequested; }
    public boolean hasOutput() { return player != null; }
    public String getCurrentServerName() { return serverName; }
    public String getCurrentSpeaker() { return System.currentTimeMillis() - lastVoiceTime < 500 ? speaker : ""; }
    public List<TextMessage> getMessages() { return messages; }
    public List<GroupInfo> getGroups() { return groups; }
    public GroupInfo getGroup() { return group; }
    public int getPendingGroup() { return pendingGroup; }
    public int getOnlineCount() { return devices.size(); }

    public String getIdentity() {
        ConnectionProfile profile = active;
        NRLUDPClient client = udp;
        if (profile == null) return "";
        return profile.callSign + "-" + (client == null ? profile.ssid : client.getSsid());
    }

    public boolean isOnline() {
        NRLUDPClient client = udp;
        return client != null && client.isOnline();
    }

    public boolean isPTTActive() {
        AudioCapture current = capture;
        return current != null && current.isPTTActive();
    }

    public long getPacketsSent() {
        NRLUDPClient client = udp;
        return client == null ? 0 : client.getPacketsSent();
    }

    public long getPacketsReceived() {
        NRLUDPClient client = udp;
        return client == null ? 0 : client.getPacketsReceived();
    }

    public static final class TextMessage {
        static final int NORMAL = 0, SELF = 1, SYSTEM = 2;
        public final String sender, content;
        public final long timestamp = System.currentTimeMillis();
        private final int type;

        TextMessage(String sender, String content, int type) {
            this.sender = sender;
            this.content = content;
            this.type = type;
        }

        public boolean isSelf() { return type == SELF; }
        public boolean isSystem() { return type == SYSTEM; }
    }

    private static final class OnlineDevice {
        private final long lastSeen;

        OnlineDevice(long lastSeen) { this.lastSeen = lastSeen; }
        boolean isOnline() { return System.currentTimeMillis() - lastSeen < NRLProtocol.ONLINE_TIMEOUT_MS; }
    }

    public static final class GroupInfo {
        public final int id;
        public final String name;

        public GroupInfo(int id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    public static final class ServerInfo {
        public final String name, host, port;
        public final int onlineCount, totalCount;

        public ServerInfo(String name, String host, String port, int onlineCount, int totalCount) {
            this.name = name;
            this.host = host;
            this.port = port;
            this.onlineCount = onlineCount;
            this.totalCount = totalCount;
        }
    }
}
