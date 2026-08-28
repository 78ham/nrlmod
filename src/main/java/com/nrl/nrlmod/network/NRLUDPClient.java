package com.nrl.nrlmod.network;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    private DatagramSocket socket;
    private InetAddress serverAddress;
    private int serverPort;
    private Thread receiveThread;
    private Thread heartbeatThread;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final Logger LOGGER = LoggerFactory.getLogger("NRL-UDP-Client");

    private String callSign;
    private int ssid;
    private int dmrid;
    private String password;
    private int devModel = NRLProtocol.DEVMODEL_MC_CLIENT;
    private int groupId;
    private long packetsSent;
    private long packetsReceived;
    private final AtomicInteger packetCount = new AtomicInteger(0);
    private long lastHeartbeatTime;
    private Consumer<NRLPacket> packetReceiver;
    private final ConcurrentLinkedQueue<byte[]> sendQueue = new ConcurrentLinkedQueue<>();

    // ========== 接收循环 ==========
    private void receiveLoop() {
        byte[] recvBuffer = new byte[4096];
        while (running.get() && socket != null && !socket.isClosed()) {
            try {
                DatagramPacket dp = new DatagramPacket(recvBuffer, recvBuffer.length);
                socket.receive(dp);
                packetsReceived++;

                byte[] data = new byte[dp.getLength()];
                System.arraycopy(dp.getData(), dp.getOffset(), data, 0, dp.getLength());

                // 验证报文版本
                if (data.length < NRLProtocol.HEADER_SIZE) {
                    LOGGER.warn("[NRL-UDP] 接收到的数据长度不足48字节，丢弃");
                    continue;
                }
                // 检查版本字段
                String version = new String(Arrays.copyOfRange(data, 0, 4), StandardCharsets.US_ASCII);
                if (!version.equals("NRL2")) {
                    LOGGER.warn("[NRL-UDP] 收到非NRL2版本报文: {}, 长度={}", version, data.length);
                    continue;
                }

                NRLPacket pkt = NRLPacket.decode(data);
                if (pkt != null && packetReceiver != null) {
                    packetReceiver.accept(pkt);
                }
            } catch (SocketTimeoutException e) {
                // 正常超时, 继续循环
            } catch (Exception e) {
                if (running.get()) {
                    LOGGER.error("[NRL-UDP] 接收循环异常: {}", e.toString(), e);
                }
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
    public boolean connect() {
        try {
            socket = new DatagramSocket();
            socket.setSoTimeout(100); // 接收超时 100ms

            running.set(true);

            // 启动接收线程
            receiveThread = new Thread(this::receiveLoop, "NRL-UDP-Recv");
            receiveThread.setDaemon(true);
            receiveThread.start();

            // 启动心跳线程
            heartbeatThread = new Thread(this::heartbeatLoop, "NRL-Heartbeat");
            heartbeatThread.setDaemon(true);
            heartbeatThread.start();

            // 立即发送一次心跳
            sendHeartbeat();

            return true;
        } catch (Exception e) {
            running.set(false);
            return false;
        }
    }

    /**
     * 断开连接。
     */
    public void disconnect() {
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
        sendQueue.clear();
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
    public void sendHeartbeat() {
        NRLPacket heartbeat = NRLPacket.createHeartbeat(callSign, ssid, dmrid, password, devModel);
        heartbeat.setCount((short) packetCount.getAndIncrement());
        sendPacket(heartbeat);
        lastHeartbeatTime = System.currentTimeMillis();
    }

    // ========== 发送方法 ==========

    /**
     * 发送 NRL 报文 (原始字节)。
     */
    public void sendRaw(byte[] data) {
        if (socket == null || socket.isClosed() || !running.get()) return;
        try {
            DatagramPacket dp = new DatagramPacket(data, data.length, serverAddress, serverPort);
            socket.send(dp);
            packetsSent++;
        } catch (Exception e) {
            // 发送失败, 忽略
        }
    }

    /**
     * 发送 NRL 报文对象。
     */
    public void sendPacket(NRLPacket pkt) {
        pkt.setCount((short) packetCount.getAndIncrement());
        sendRaw(pkt.encode());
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
    public void sendTextMessage(String text) {
        NRLPacket pkt = NRLPacket.createTextMessage(callSign, ssid, dmrid, password, devModel, text);
        sendPacket(pkt);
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
    public void switchGroup(int groupId) {
        this.groupId = groupId;
        NRLPacket pkt = NRLPacket.createSwitchGroup(callSign, ssid, dmrid, password, devModel, groupId);
        sendPacket(pkt);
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
        return running.get() && socket != null && !socket.isClosed();
    }

    public boolean isOnline() {
        long elapsed = System.currentTimeMillis() - lastHeartbeatTime;
        return isConnected() && elapsed < NRLProtocol.ONLINE_TIMEOUT_MS;
    }

    public long getPacketsSent() {
        return packetsSent;
    }

    public long getPacketsReceived() {
        return packetsReceived;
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
