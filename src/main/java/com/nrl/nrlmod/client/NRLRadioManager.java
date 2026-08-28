package com.nrl.nrlmod.client;

import com.nrl.nrlmod.audio.AudioCapture;
import com.nrl.nrlmod.audio.AudioPlayer;
import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLHttpClient;
import com.nrl.nrlmod.network.NRLPacket;
import com.nrl.nrlmod.network.NRLProtocol;
import com.nrl.nrlmod.network.NRLUDPClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * NRL 无线电管理器 (客户端核心)。
 * <p>
 * 统一管理 UDP 客户端和音频采集/播放,
 * 提供 PTT 发射、收听、群组切换等功能。
 * <p>
 * 服务器列表通过中心平台 HTTP 接口拉取 (公开, 无需登录),
 * 语音/频道/消息等功能全部走 UDP, 不依赖 Web 端口。
 */
public class NRLRadioManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("NRL-RadioManager");
    private static NRLRadioManager instance;

    private NRLUDPClient udpClient;
    private AudioCapture audioCapture;
    private AudioPlayer audioPlayer;

    // 当前说话者信息 (用于显示)
    private volatile String currentSpeaker = "";
    private volatile int currentSpeakerSsid = 0;
    private volatile long lastVoiceTime = 0;

    // 消息记录
    private final List<TextMessage> messages = new CopyOnWriteArrayList<>();
    // 在线设备列表 (从心跳包收集)
    private final Map<String, OnlineDevice> onlineDevices = new ConcurrentHashMap<>();
    // 群组列表 (从 UDP Type=7 响应获取)
    private final List<GroupInfo> groups = new CopyOnWriteArrayList<>();
    // 服务器列表 (从中心平台 /platform/list 拉取)
    private final List<ServerInfo> serverList = new CopyOnWriteArrayList<>();
    // 当前群组
    private volatile int currentGroupId = 0;
    private volatile String currentGroupName = "公共大厅";
    // 实际使用的 SSID (可能被自动后缀递增)
    private volatile int effectiveSsid = 1;
    // 当前连接的服务器名 (用于 HUD 和 UI 高亮)
    private volatile String currentServerName = "";
    private volatile String currentServerHost = "";

    // 服务器列表拉取限流: 最少间隔 30 秒
    private static final long SERVER_LIST_MIN_INTERVAL_MS = 30000;
    private volatile long lastFetchServerListTime = 0;
    private volatile boolean serverListFetching = false;
    // 群组列表刷新限流: 最少间隔 5 秒
    private static final long GROUP_LIST_MIN_INTERVAL_MS = 5000;
    private volatile long lastRefreshGroupListTime = 0;

    // 连接状态
    public enum ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }
    private volatile ConnectionState state = ConnectionState.DISCONNECTED;
    private volatile String statusMessage = "未连接";

    private NRLRadioManager() {}

    public static NRLRadioManager getInstance() {
        if (instance == null) {
            instance = new NRLRadioManager();
        }
        return instance;
    }

    // ========== 连接管理 ==========

    /**
     * 连接到 NRLLink 服务器 (纯 UDP)。
     * 流程:
     * 1. 创建 UDP 客户端
     * 2. 连接 UDP 发送心跳
     * 3. SSID 自动后缀: 检测冲突并递增
     * 4. 拉取服务器列表 (中心平台, 不依赖本服务器)
     * 5. 拉取群组列表 (UDP Type=7)
     */
    public CompletableFuture<Void> connect() {
        if (state != ConnectionState.DISCONNECTED) {
            return CompletableFuture.completedFuture(null);
        }

        state = ConnectionState.CONNECTING;
        statusMessage = "正在连接...";

        String host = NRLConfig.SERVER_HOST.get();
        int udpPort = NRLConfig.SERVER_UDP_PORT.get();
        String callSign = NRLConfig.DEVICE_CALLSIGN.get();
        int ssid = NRLConfig.DEVICE_SSID.get();
        String dmrid = NRLConfig.DEVICE_DMRID.get();
        String password = NRLConfig.DEVICE_PASSWORD.get();

        return CompletableFuture.runAsync(() -> {
            try {
                currentServerHost = host;
                if (currentServerName.isEmpty()) {
                    currentServerName = host;
                }

                // 创建 UDP 客户端
                int dmridInt;
                try {
                    dmridInt = Integer.parseInt(dmrid);
                } catch (NumberFormatException e) {
                    dmridInt = 0;
                }

                effectiveSsid = ssid;

                udpClient = new NRLUDPClient(host, udpPort, callSign, effectiveSsid, dmridInt, password);
                udpClient.setPacketReceiver(this::handleReceivedPacket);

                if (!udpClient.connect()) {
                    state = ConnectionState.DISCONNECTED;
                    statusMessage = "连接失败: UDP 连接错误";
                    return;
                }

                state = ConnectionState.CONNECTED;
                statusMessage = "已连接 (UDP)";
                currentGroupId = NRLConfig.DEFAULT_GROUP_ID.get();

                // 初始化音频
                initAudio();

                // SSID 自动后缀: 等待几秒收集心跳后检查冲突
                if (NRLConfig.DEVICE_SSID_AUTO_SUFFIX.get()) {
                    scheduleSsidAutoSuffixCheck(callSign, ssid);
                }

                // 异步拉取服务器列表 (中心平台公开接口, 不依赖本服务器)
                fetchServerList();

                // 异步拉取群组列表 (UDP)
                refreshGroupList();

            } catch (Exception e) {
                state = ConnectionState.DISCONNECTED;
                statusMessage = "连接异常: " + e.getMessage();
                LOGGER.error("[NRL] 连接失败", e);
            }
        });
    }

    /**
     * SSID 自动后缀递增检查。
     * 连接后等待 3 秒收集心跳包, 如果发现相同呼号-SSID 的其他设备已在线,
     * 则自动递增 SSID 并重新连接。
     */
    private void scheduleSsidAutoSuffixCheck(String callSign, int originalSsid) {
        Thread checker = new Thread(() -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                return;
            }

            int conflictCount = 0;
            for (OnlineDevice d : onlineDevices.values()) {
                if (d.callSign.equalsIgnoreCase(callSign) && d.ssid == effectiveSsid) {
                    conflictCount++;
                }
            }

            if (conflictCount > 1) {
                int newSsid = effectiveSsid + 1;
                if (newSsid > 255) newSsid = 1;
                LOGGER.info("[NRL] SSID 冲突! {}-{} 已被占用, 自动递增为 {}",
                        callSign, effectiveSsid, newSsid);
                effectiveSsid = newSsid;

                if (udpClient != null) {
                    udpClient.updateDeviceInfo(callSign, effectiveSsid,
                            Integer.parseInt(NRLConfig.DEVICE_DMRID.get()),
                            NRLConfig.DEVICE_PASSWORD.get());
                    udpClient.sendHeartbeat();
                }

                statusMessage = "已连接 SSID:" + effectiveSsid + " (自动后缀)";
            }
        }, "NRL-SSID-Check");
        checker.setDaemon(true);
        checker.start();
    }

    /**
     * 从中心平台拉取服务器列表 (公开接口, 无需登录)。
     * <p>
     * 限流: 最少间隔 30 秒, 避免频繁请求。
     * 该接口访问 https://nrlptt.com/platform/list, 与本服务器无关。
     */
    public void fetchServerList() {
        long now = System.currentTimeMillis();
        if (serverListFetching || (now - lastFetchServerListTime) < SERVER_LIST_MIN_INTERVAL_MS) {
            return;
        }
        serverListFetching = true;
        lastFetchServerListTime = now;

        // 中心平台公开接口, 使用 HTTPS, 不依赖本服务器 Web 端口
        NRLHttpClient platClient = new NRLHttpClient(NRLConfig.PLATFORM_HOST.get(), 443, true);

        platClient.getPlatformServerList(NRLConfig.PLATFORM_HOST.get()).thenAccept(json -> {
            if (json != null && json.has("code")
                    && json.get("code").getAsInt() == NRLProtocol.API_CODE_SUCCESS
                    && json.has("data") && json.get("data").isJsonObject()) {
                serverList.clear();
                var data = json.getAsJsonObject("data");
                var items = data.has("items") && data.get("items").isJsonArray()
                        ? data.getAsJsonArray("items") : new com.google.gson.JsonArray();
                for (var e : items) {
                    var obj = e.getAsJsonObject();
                    String name = obj.has("name") ? obj.get("name").getAsString() : "";
                    String shost = obj.has("host") ? obj.get("host").getAsString() : "";
                    String sport = obj.has("port") ? obj.get("port").getAsString() : "60050";
                    int online = obj.has("online") ? obj.get("online").getAsInt() : 0;
                    int total = obj.has("total") ? obj.get("total").getAsInt() : 0;
                    serverList.add(new ServerInfo(name, shost, sport, online, total));
                }
                LOGGER.info("[NRL] 服务器列表拉取成功: {} 个服务器", serverList.size());
                statusMessage = "服务器列表已刷新: " + serverList.size() + " 个";
                return;
            }
            throw new IllegalStateException("服务器列表响应无效");
        }).exceptionally(ex -> {
            LOGGER.warn("[NRL] 服务器列表拉取失败: {}", ex.getMessage());

            // 兜底: 用当前配置的服务器地址作为唯一条目
            if (serverList.isEmpty()) {
                String h = NRLConfig.SERVER_HOST.get();
                String p = String.valueOf(NRLConfig.SERVER_UDP_PORT.get());
                serverList.add(new ServerInfo("当前配置服务器", h, p, 0, 0));
                statusMessage = "服务器列表拉取失败, 使用当前配置: " + h;
            }
            return null;
        }).whenComplete((v, ex) -> {
            serverListFetching = false;
        });
    }

    /**
     * 选择一个服务器并重新连接。
     */
    public void selectServer(String host, String port) {
        selectServer(host, port, "");
    }

    /**
     * 选择一个服务器并重新连接, 同时记录服务器名用于 UI 显示。
     */
    public void selectServer(String host, String port, String name) {
        NRLConfig.SERVER_HOST.set(host);
        try {
            NRLConfig.SERVER_UDP_PORT.set(Integer.parseInt(port));
        } catch (NumberFormatException ignored) {}
        currentServerName = name.isEmpty() ? host : name;
        currentServerHost = host;

        // 清空旧服务器的数据, 避免跨服务器显示脏数据
        messages.clear();
        onlineDevices.clear();
        groups.clear();

        disconnect();
        connect();
    }

    /**
     * 断开连接。
     */
    public void disconnect() {
        if (audioCapture != null) {
            audioCapture.close();
            audioCapture = null;
        }
        if (audioPlayer != null) {
            audioPlayer.close();
            audioPlayer = null;
        }
        if (udpClient != null) {
            udpClient.disconnect();
            udpClient = null;
        }
        state = ConnectionState.DISCONNECTED;
        statusMessage = "已断开";
        onlineDevices.clear();
        groups.clear();
        messages.clear();
        currentServerName = "";
        currentServerHost = "";
    }

    // ========== 音频初始化 ==========

    private void initAudio() {
        String inputDevice = NRLConfig.AUDIO_INPUT_DEVICE.get();
        String outputDevice = NRLConfig.AUDIO_OUTPUT_DEVICE.get();

        audioPlayer = new AudioPlayer(outputDevice.isEmpty() ? null : outputDevice);
        if (audioPlayer.open()) {
            audioPlayer.setMuted(NRLConfig.AUDIO_MUTED_ON_START.get());
            audioPlayer.startPlayback();
        }

        audioCapture = new AudioCapture(this::handleAudioFrame, inputDevice.isEmpty() ? null : inputDevice);
        audioCapture.open();
    }

    /**
     * 麦克风采集到的 G.711 帧回调 → 通过 UDP 发送。
     */
    private void handleAudioFrame(byte[] g711Frame) {
        if (udpClient != null && udpClient.isConnected()) {
            udpClient.sendVoiceG711(g711Frame, true);
        }
    }

    // ========== 接收处理 ==========

    /**
     * 处理接收到的 NRL 报文。
     */
    private void handleReceivedPacket(NRLPacket pkt) {
        int type = pkt.getType() & 0xFF;
        switch (type) {
            case NRLProtocol.TYPE_VOICE_G711:
            case NRLProtocol.TYPE_SERVER_VOICE:
                handleVoicePacket(pkt);
                break;
            case NRLProtocol.TYPE_TEXT_MESSAGE:
                handleTextMessage(pkt);
                break;
            case NRLProtocol.TYPE_HEARTBEAT:
                handleHeartbeat(pkt);
                break;
            case NRLProtocol.TYPE_DEVICE_OP:
                handleDeviceOp(pkt);
                break;
            default:
                break;
        }
    }

    /**
     * 处理语音包 → 播放。
     */
    private void handleVoicePacket(NRLPacket pkt) {
        byte[] voiceData = pkt.getData();
        if (voiceData == null || voiceData.length == 0) return;

        String speaker = pkt.getCallSignStr();
        int ssid = pkt.getSsid();
        long now = System.currentTimeMillis();

        if (!speaker.equals(currentSpeaker) || ssid != currentSpeakerSsid) {
            currentSpeaker = speaker;
            currentSpeakerSsid = ssid;
            if (audioPlayer != null) {
                audioPlayer.clearQueue();
            }
        }
        lastVoiceTime = now;

        if (audioPlayer != null && audioPlayer.isPlaying() && !audioPlayer.isMuted()) {
            audioPlayer.offerFrame(voiceData);
        }
    }

    /**
     * 处理文本消息。
     */
    private void handleTextMessage(NRLPacket pkt) {
        String sender = pkt.getCallSignStr();
        String content = NRLPacket.parseTextMessage(pkt.getData());

        // 检查是否为群组切换响应 (格式: "groupId,groupName")
        if (content.contains(",")) {
            String[] parts = content.split(",", 2);
            try {
                int groupId = Integer.parseInt(parts[0]);
                String groupName = parts[1];
                currentGroupId = groupId;
                currentGroupName = groupName;
                statusMessage = "群组: " + groupName;
                addSystemMessage("已切换到频道: " + groupName + " (ID:" + groupId + ")");
            } catch (NumberFormatException e) {
                addTextMessage(sender, content);
            }
        } else {
            addTextMessage(sender, content);
        }
    }

    private void addTextMessage(String sender, String content) {
        boolean isSelf = sender.equalsIgnoreCase(NRLConfig.DEVICE_CALLSIGN.get());
        messages.add(new TextMessage(sender, content, System.currentTimeMillis(),
                isSelf ? TextMessage.TYPE_SELF : TextMessage.TYPE_NORMAL));
        while (messages.size() > 100) {
            messages.remove(0);
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(
                    Component.literal("[NRL] " + sender + ": " + content));
        }
    }

    private void addSystemMessage(String content) {
        messages.add(new TextMessage("", content, System.currentTimeMillis(), TextMessage.TYPE_SYSTEM));
        while (messages.size() > 100) {
            messages.remove(0);
        }
    }

    /**
     * 处理心跳 → 更新在线设备列表。
     */
    private void handleHeartbeat(NRLPacket pkt) {
        String callSign = pkt.getCallSignStr();
        int ssid = pkt.getSsid();
        String key = callSign + "-" + ssid;

        OnlineDevice dev = onlineDevices.get(key);
        if (dev == null) {
            dev = new OnlineDevice(callSign, ssid, pkt.getDevModel(), System.currentTimeMillis());
            onlineDevices.put(key, dev);
        } else {
            dev.lastSeen = System.currentTimeMillis();
        }
    }

    /**
     * 处理设备操作响应 (群组列表等)。
     */
    private void handleDeviceOp(NRLPacket pkt) {
        if (pkt.getData() == null || pkt.getData().length == 0) return;
        byte subtype = pkt.getData()[0];
        if (subtype == NRLProtocol.OP_GET_GROUP_LIST && pkt.getData().length > 1) {
            String csv = new String(pkt.getData(), 1, pkt.getData().length - 1);
            parseGroupListCsv(csv);
        }
    }

    private void parseGroupListCsv(String csv) {
        groups.clear();
        for (String line : csv.split("\n")) {
            line = line.trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split(",", 2);
            if (parts.length == 2) {
                try {
                    int id = Integer.parseInt(parts[0].trim());
                    groups.add(new GroupInfo(id, parts[1].trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    // ========== PTT (按键发射) ==========

    /**
     * 开始 PTT 发射。
     */
    public void startPTT() {
        if (!isConnected()) return;
        if (audioCapture != null) {
            audioCapture.setPTT(true);
            statusMessage = "发射中...";
        }
    }

    /**
     * 停止 PTT 发射。
     * 发送一个 status=0 (PTT=0) 的空语音包, 通知服务器发射结束。
     */
    public void stopPTT() {
        if (audioCapture != null) {
            audioCapture.setPTT(false);
            statusMessage = isOnline() ? "在线" : "连接中";
        }
        // 发送 PTT 结束信号: 一个 status=0 的空语音包
        if (udpClient != null && udpClient.isConnected()) {
            udpClient.sendVoiceG711(new byte[0], false);
        }
    }

    /**
     * 切换静音 (收听)。
     */
    public void toggleMute() {
        if (audioPlayer != null) {
            boolean muted = !audioPlayer.isMuted();
            audioPlayer.setMuted(muted);
            statusMessage = muted ? "已静音" : "收听中";
        }
    }

    // ========== 群组管理 ==========

    public void switchGroup(int groupId) {
        currentGroupId = groupId;
        for (var g : groups) {
            if (g.id == groupId) {
                currentGroupName = g.name;
                break;
            }
        }
        if (udpClient != null) {
            udpClient.switchGroup(groupId);
        }
        statusMessage = "频道: " + currentGroupName + " (ID:" + groupId + ")";
    }

    /**
     * 刷新群组列表 (通过 UDP Type=7 请求)。
     * 限流: 最少间隔 5 秒。
     */
    public void refreshGroupList() {
        if (udpClient == null) {
            statusMessage = "请先连接服务器";
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastRefreshGroupListTime < GROUP_LIST_MIN_INTERVAL_MS) {
            return;
        }
        lastRefreshGroupListTime = now;
        udpClient.requestGroupList();
    }

    // ========== 发送文本消息 ==========

    public void sendTextMessage(String text) {
        if (udpClient != null && udpClient.isConnected()) {
            udpClient.sendTextMessage(text);
            addTextMessage(NRLConfig.DEVICE_CALLSIGN.get(), text);
        }
    }

    // ========== 状态查询 ==========

    public boolean isConnected() {
        return state == ConnectionState.CONNECTED;
    }

    public boolean isOnline() {
        return udpClient != null && udpClient.isOnline();
    }

    public boolean isPTTActive() {
        return audioCapture != null && audioCapture.isPTTActive();
    }

    public boolean isMuted() {
        return audioPlayer != null && audioPlayer.isMuted();
    }

    public ConnectionState getState() {
        return state;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public String getCurrentSpeaker() {
        long elapsed = System.currentTimeMillis() - lastVoiceTime;
        if (elapsed > 500) return "";
        return currentSpeaker;
    }

    public int getCurrentSpeakerSsid() {
        return currentSpeakerSsid;
    }

    public List<TextMessage> getMessages() {
        return messages;
    }

    public Map<String, OnlineDevice> getOnlineDevices() {
        return onlineDevices;
    }

    public List<GroupInfo> getGroups() {
        return groups;
    }

    public List<ServerInfo> getServerList() {
        return serverList;
    }

    public int getEffectiveSsid() {
        return effectiveSsid;
    }

    public int getCurrentGroupId() {
        return currentGroupId;
    }

    public String getCurrentGroupName() {
        return currentGroupName;
    }

    public String getCurrentServerName() {
        return currentServerName;
    }

    public String getCurrentServerHost() {
        return currentServerHost;
    }

    /**
     * 判断给定的服务器是否是当前正在连接的服务器。
     */
    public boolean isCurrentServer(String host, String port) {
        if (host == null || host.isEmpty()) return false;
        boolean hostMatch = host.equalsIgnoreCase(currentServerHost)
                || host.equalsIgnoreCase(NRLConfig.SERVER_HOST.get());
        if (!port.isEmpty()) {
            try {
                return hostMatch && Integer.parseInt(port) == NRLConfig.SERVER_UDP_PORT.get();
            } catch (NumberFormatException ignored) {}
        }
        return hostMatch;
    }

    /**
     * 根据服务器列表查找名称, 若找不到返回 host 作为名称。
     */
    public String findServerName(String host, String port) {
        for (var s : serverList) {
            if (s.host.equalsIgnoreCase(host)) {
                return s.name;
            }
        }
        return host;
    }

    public long getPacketsSent() {
        return udpClient != null ? udpClient.getPacketsSent() : 0;
    }

    public long getPacketsReceived() {
        return udpClient != null ? udpClient.getPacketsReceived() : 0;
    }

    // ========== 内部数据类 ==========

    public static class TextMessage {
        public static final int TYPE_NORMAL = 0;
        public static final int TYPE_SELF = 1;
        public static final int TYPE_SYSTEM = 2;

        public final String sender;
        public final String content;
        public final long timestamp;
        public final int type;

        public TextMessage(String sender, String content, long timestamp) {
            this(sender, content, timestamp, TYPE_NORMAL);
        }

        public TextMessage(String sender, String content, long timestamp, int type) {
            this.sender = sender;
            this.content = content;
            this.timestamp = timestamp;
            this.type = type;
        }

        public boolean isSelf() { return type == TYPE_SELF; }
        public boolean isSystem() { return type == TYPE_SYSTEM; }
    }

    public static class OnlineDevice {
        public final String callSign;
        public final int ssid;
        public final int devModel;
        public volatile long lastSeen;

        public OnlineDevice(String callSign, int ssid, int devModel, long lastSeen) {
            this.callSign = callSign;
            this.ssid = ssid;
            this.devModel = devModel;
            this.lastSeen = lastSeen;
        }

        public boolean isOnline() {
            return System.currentTimeMillis() - lastSeen < NRLProtocol.ONLINE_TIMEOUT_MS;
        }

        public String getKey() {
            return callSign + "-" + ssid;
        }

        public String getLastSeenText() {
            long elapsed = (System.currentTimeMillis() - lastSeen) / 1000;
            if (elapsed < 5) return "刚刚";
            if (elapsed < 60) return elapsed + "秒前";
            if (elapsed < 3600) return (elapsed / 60) + "分钟前";
            return (elapsed / 3600) + "小时前";
        }
    }

    public static class GroupInfo {
        public final int id;
        public final String name;

        public GroupInfo(int id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    public static class ServerInfo {
        public final String name;
        public final String host;
        public final String port;
        public final int onlineCount;
        public final int totalCount;

        public ServerInfo(String name, String host, String port, int onlineCount, int totalCount) {
            this.name = name;
            this.host = host;
            this.port = port;
            this.onlineCount = onlineCount;
            this.totalCount = totalCount;
        }

        public String getDisplayText() {
            return name + " | " + host + ":" + port + " | 在线 " + onlineCount + "/" + totalCount;
        }

        public String getShortDisplay() {
            return name + " (" + onlineCount + "/" + totalCount + ")";
        }
    }
}
