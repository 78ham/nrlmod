package com.nrl.nrlmod.network;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * NRLLink UDP 通信客户端。
 * <p>
 * 负责与 NRLLink Server 建立 UDP 连接, 发送/接收 NRL21 报文。
 * 主要功能:
 * - 发送心跳包 (Type=2) 保持设备在线
 * - 发送 G.711 语音帧 (Type=1)
 * - 发送文本消息 (Type=5)
 * - 接收并分发来自服务器的报文
 */
public class NRLUDPClient {

    private volatile DatagramSocket socket;
    private final InetAddress serverAddress;
    private final int serverPort;
    private Thread receiveThread;
    private Thread heartbeatThread;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private static final Logger LOGGER = Logger.getLogger("NRL-UDP-Client");

    private String callSign;
    private volatile int ssid;
    private int dmrid;
    private String password;
    private final int devModel = NRLProtocol.DEVMODEL_MC_CLIENT;
    private int groupId;
    private final AtomicLong packetsSent = new AtomicLong();
    private final AtomicLong packetsReceived = new AtomicLong();
    private final AtomicInteger packetCount = new AtomicInteger(0);
    private volatile long lastHeartbeatTime;
    private volatile long lastReplyTime;
    private volatile Consumer<NRLPacket> packetReceiver;

    // 只有目标服务器返回合法的 NRL21 报文，才说明双向链路可用。
    private void receiveLoop(DatagramSocket source) {
        byte[] buffer = new byte[65535];
        while (running.get() && !source.isClosed()) {
            try {
                DatagramPacket dp = new DatagramPacket(buffer, buffer.length);
                source.receive(dp);
                if (!serverAddress.equals(dp.getAddress()) || dp.getPort() != serverPort) continue;
                NRLPacket pkt = NRLPacket.decode(Arrays.copyOf(buffer, dp.getLength()));
                if (pkt == null) continue;
                lastReplyTime = System.currentTimeMillis();
                packetsReceived.incrementAndGet();
                Consumer<NRLPacket> receiver = packetReceiver;
                if (receiver != null) receiver.accept(pkt);
            } catch (SocketTimeoutException ignored) {
                // 定期退出阻塞，检查连接状态。
            } catch (Exception e) {
                if (!source.isClosed()) LOGGER.log(Level.WARNING, "[NRL-UDP] 接收失败", e);
            }
        }
    }

    /**
     * 创建 UDP 客户端。
     *
     * @param host      服务器主机名或IP
     * @param port      服务器UDP端口 (默认60050)
     * @param callSign  设备呼号
     * @param ssid      设备SSID
     * @param dmrid     设备DMR ID
     * @param password  设备密码
     */
    public NRLUDPClient(String host, int port, String callSign, int ssid, int dmrid, String password) {
        this.serverPort = port;
        this.callSign = callSign;
        this.ssid = ssid;
        this.dmrid = dmrid;
        this.password = password;
        try {
            this.serverAddress = InetAddress.getByName(host);
        } catch (Exception e) {
            throw new RuntimeException("无法解析服务器地址: " + host, e);
        }
    }

    /**
     * 连接服务器并启动心跳和接收线程。
     */
    public synchronized boolean connect() {
        if (isConnected()) return true;
        lastReplyTime = 0;
        try {
            socket = new DatagramSocket();
            socket.setSoTimeout(100); // 接收超时 100ms

            running.set(true);

            // 启动接收线程
            DatagramSocket source = socket;
            receiveThread = new Thread(() -> receiveLoop(source), "NRL-UDP-Recv");
            receiveThread.setDaemon(true);
            receiveThread.start();

            // 启动心跳线程
            heartbeatThread = new Thread(this::heartbeatLoop, "NRL-Heartbeat");
            heartbeatThread.setDaemon(true);
            heartbeatThread.start();

            // 立即发送一次心跳
            if (!sendHeartbeat()) {
                disconnect();
                return false;
            }
            return true;
        } catch (Exception e) {
            disconnect();
            return false;
        }
    }

    /**
     * 断开连接。
     */
    public synchronized void disconnect() {
        running.set(false);
        if (receiveThread != null) {
            receiveThread.interrupt();
        }
        if (heartbeatThread != null) {
            heartbeatThread.interrupt();
        }
        if (socket != null) {
            socket.close();
            socket = null;
        }
    }

    // ========== 心跳循环 ==========

    private void heartbeatLoop() {
        while (running.get()) {
            try {
                Thread.sleep(NRLProtocol.HEARTBEAT_INTERVAL_MS);
                sendHeartbeat();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /**
     * 发送心跳包。
     */
    public boolean sendHeartbeat() {
        NRLPacket heartbeat = NRLPacket.createHeartbeat(callSign, ssid, dmrid, password, devModel);
        if (!sendPacket(heartbeat)) return false;
        lastHeartbeatTime = System.currentTimeMillis();
        return true;
    }

    // ========== 发送方法 ==========

    /**
     * 发送 NRL 报文 (原始字节)。
     */
    public boolean sendRaw(byte[] data) {
        DatagramSocket target = socket;
        if (target == null || target.isClosed() || !running.get()) return false;
        try {
            DatagramPacket dp = new DatagramPacket(data, data.length, serverAddress, serverPort);
            target.send(dp);
            packetsSent.incrementAndGet();
            return true;
        } catch (java.io.IOException e) {
            return false;
        }
    }

    /**
     * 发送 NRL 报文对象。
     */
    public boolean sendPacket(NRLPacket pkt) {
        pkt.setCount((short) packetCount.getAndIncrement());
        return sendRaw(pkt.encode());
    }

    /**
     * 发送 G.711 语音帧。
     */
    public void sendVoiceG711(byte[] g711Data, boolean pttActive) {
        NRLPacket pkt = NRLPacket.createVoiceG711(callSign, ssid, dmrid, password, devModel, g711Data, pttActive);
        sendPacket(pkt);
    }

    /**
     * 发送文本消息。
     */
    public boolean sendTextMessage(String text) {
        NRLPacket pkt = NRLPacket.createTextMessage(callSign, ssid, dmrid, password, devModel, text);
        return sendPacket(pkt);
    }

    /**
     * 发送位置消息。
     */
    public void sendLocation(double lat, double lng) {
        NRLPacket pkt = NRLPacket.createLocationMessage(callSign, ssid, dmrid, password, devModel, lat, lng);
        sendPacket(pkt);
    }

    /**
     * 切换群组。
     */
    public boolean switchGroup(int groupId) {
        NRLPacket pkt = NRLPacket.createSwitchGroup(callSign, ssid, dmrid, password, devModel, groupId);
        if (!sendPacket(pkt)) return false;
        this.groupId = groupId;
        return true;
    }

    /**
     * 获取群组列表。
     */
    public void requestGroupList() {
        NRLPacket pkt = NRLPacket.createGetGroupList(callSign, ssid, dmrid, password, devModel);
        sendPacket(pkt);
    }

    // ========== 状态 ==========

    public boolean isConnected() {
        DatagramSocket current = socket;
        return running.get() && current != null && !current.isClosed();
    }

    public boolean isOnline() {
        long elapsed = System.currentTimeMillis() - lastReplyTime;
        return isConnected() && elapsed < NRLProtocol.ONLINE_TIMEOUT_MS;
    }

    public long getPacketsSent() {
        return packetsSent.get();
    }

    public long getPacketsReceived() {
        return packetsReceived.get();
    }

    public int getGroupId() {
        return groupId;
    }

    public String getCallSign() {
        return callSign;
    }

    public int getSsid() {
        return ssid;
    }

    public void setPacketReceiver(Consumer<NRLPacket> receiver) {
        this.packetReceiver = receiver;
    }

    public void updateDeviceInfo(String callSign, int ssid, int dmrid, String password) {
        this.callSign = callSign;
        this.ssid = ssid;
        this.dmrid = dmrid;
        this.password = password;
    }

    public long getLastHeartbeatTime() {
        return lastHeartbeatTime;
    }
}
