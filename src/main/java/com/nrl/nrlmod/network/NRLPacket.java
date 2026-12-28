package com.nrl.nrlmod.network;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/**
 * NRL21 二进制报文编解码器。
 * <p>
 * 报文结构: 48字节固定头部 + 可变数据载荷。
 * 所有多字节字段使用大端序 (Big-Endian)。
 */
public class NRLPacket {

    private byte[] version;         // 4 bytes, "NRL2"
    private short length;           // 2 bytes, 报文总长度 (含头部+数据)
    private byte[] dmrid;           // 3 bytes, 设备DMR ID
    private byte[] password;        // 11 bytes, 设备密码
    byte type;              // 1 byte, 数据包类型
    private byte status;            // 1 byte, 状态标志
    private short count;            // 2 bytes, 计数器 (循环)
    private byte[] callSign;        // 6 bytes, 呼号 (ASCII, \0结尾)
    byte ssid;              // 1 byte, 设备SSID
    byte devModel;          // 1 byte, 设备型号
    private byte[] origCallSign;    // 6 bytes, 原始呼号
    private byte origSsid;          // 1 byte, 原始SSID
    private byte[] origIp;           // 4 bytes, 原始IP地址
    private byte[] reserved;        // 5 bytes, 保留
    byte[] data;            // 可变长度数据载荷

    // ========== 构造方法 ==========

    public NRLPacket() {
        this.version = NRLProtocol.VERSION.clone();
        this.dmrid = new byte[3];
        this.password = new byte[11];
        this.callSign = new byte[6];
        this.origCallSign = new byte[6];
        this.origIp = new byte[4];
        this.reserved = new byte[5];
        this.data = new byte[0];
    }

    // ========== 编码 ==========

    /**
     * 将报文编码为字节数组, 可直接通过 UDP 发送。
     */
    public byte[] encode() {
        int totalLength = NRLProtocol.HEADER_SIZE + (data != null ? data.length : 0);
        this.length = (short) totalLength;

        ByteBuffer buf = ByteBuffer.allocate(totalLength);
        buf.order(ByteOrder.BIG_ENDIAN);

        // Version (4 bytes)
        buf.put(version, 0, 4);
        // Length (2 bytes, big-endian)
        buf.putShort(length);
        // DMRID (3 bytes)
        buf.put(dmrid, 0, 3);
        // Password (11 bytes)
        buf.put(password, 0, 11);
        // Type (1 byte)
        buf.put(type);
        // Status (1 byte)
        buf.put(status);
        // Count (2 bytes, big-endian)
        buf.putShort(count);
        // CallSign (6 bytes)
        buf.put(callSign, 0, 6);
        // SSID (1 byte)
        buf.put(ssid);
        // DevModel (1 byte)
        buf.put(devModel);
        // OrigCallSign (6 bytes)
        buf.put(origCallSign, 0, 6);
        // OrigSSID (1 byte)
        buf.put(origSsid);
        // OrigIP (4 bytes)
        buf.put(origIp, 0, 4);
        // Reserved (5 bytes)
        buf.put(reserved, 0, 5);
        // Data (variable)
        if (data != null && data.length > 0) {
            buf.put(data);
        }

        return buf.array();
    }

    // ========== 解码 ==========

    /**
     * 从接收到的字节数组解码 NRL 报文。
     */
    public static NRLPacket decode(byte[] raw) {
        if (raw == null || raw.length < NRLProtocol.HEADER_SIZE) {
            return null;
        }

        NRLPacket pkt = new NRLPacket();
        ByteBuffer buf = ByteBuffer.wrap(raw);
        buf.order(ByteOrder.BIG_ENDIAN);

        // Version
        pkt.version = new byte[4];
        buf.get(pkt.version, 0, 4);

        // Length
        pkt.length = buf.getShort();
        if (!Arrays.equals(pkt.version, NRLProtocol.VERSION)
                || Short.toUnsignedInt(pkt.length) != raw.length) return null;

        // DMRID
        pkt.dmrid = new byte[3];
        buf.get(pkt.dmrid, 0, 3);

        // Password
        pkt.password = new byte[11];
        buf.get(pkt.password, 0, 11);

        // Type
        pkt.type = buf.get();

        // Status
        pkt.status = buf.get();

        // Count
        pkt.count = buf.getShort();

        // CallSign
        pkt.callSign = new byte[6];
        buf.get(pkt.callSign, 0, 6);

        // SSID
        pkt.ssid = buf.get();

        // DevModel
        pkt.devModel = buf.get();

        // OrigCallSign
        pkt.origCallSign = new byte[6];
        buf.get(pkt.origCallSign, 0, 6);

        // OrigSSID
        pkt.origSsid = buf.get();

        // OrigIP
        pkt.origIp = new byte[4];
        buf.get(pkt.origIp, 0, 4);

        // Reserved
        pkt.reserved = new byte[5];
        buf.get(pkt.reserved, 0, 5);

        // Data (剩余部分)
        int dataLen = raw.length - NRLProtocol.HEADER_SIZE;
        if (dataLen > 0) {
            pkt.data = new byte[dataLen];
            buf.get(pkt.data, 0, dataLen);
        } else {
            pkt.data = new byte[0];
        }

        return pkt;
    }

    // ========== 工厂方法: 心跳包 ==========

    public static NRLPacket createHeartbeat(String callSign, int ssid, int dmrid, String password, int devModel) {
        NRLPacket pkt = new NRLPacket();
        pkt.type = NRLProtocol.TYPE_HEARTBEAT;
        pkt.status = 0;
        pkt.setCallSign(callSign);
        pkt.ssid = (byte) ssid;
        pkt.setDmrid(dmrid);
        pkt.setPassword(password);
        pkt.devModel = (byte) devModel;
        return pkt;
    }

    // ========== 工厂方法: G.711语音包 ==========

    public static NRLPacket createVoiceG711(String callSign, int ssid, int dmrid, String password,
                                            int devModel, byte[] g711Data, boolean pttActive) {
        NRLPacket pkt = new NRLPacket();
        pkt.type = NRLProtocol.TYPE_VOICE_G711;
        pkt.status = pttActive ? NRLProtocol.STATUS_DCD_PTT : (byte) 0;
        pkt.setCallSign(callSign);
        pkt.ssid = (byte) ssid;
        pkt.setDmrid(dmrid);
        pkt.setPassword(password);
        pkt.devModel = (byte) devModel;
        pkt.data = g711Data;
        return pkt;
    }

    // ========== 工厂方法: 文本消息 ==========

    public static NRLPacket createTextMessage(String callSign, int ssid, int dmrid, String password,
                                              int devModel, String text) {
        NRLPacket pkt = new NRLPacket();
        pkt.type = NRLProtocol.TYPE_TEXT_MESSAGE;
        pkt.setCallSign(callSign);
        pkt.ssid = (byte) ssid;
        pkt.setDmrid(dmrid);
        pkt.setPassword(password);
        pkt.devModel = (byte) devModel;
        // 消息格式: [text]文本内容
        String prefixed = NRLProtocol.MSG_PREFIX_TEXT + text;
        pkt.data = prefixed.getBytes(StandardCharsets.UTF_8);
        return pkt;
    }

    // ========== 工厂方法: 位置消息 ==========

    public static NRLPacket createLocationMessage(String callSign, int ssid, int dmrid, String password,
                                                  int devModel, double lat, double lng) {
        NRLPacket pkt = new NRLPacket();
        pkt.type = NRLProtocol.TYPE_TEXT_MESSAGE;
        pkt.setCallSign(callSign);
        pkt.ssid = (byte) ssid;
        pkt.setDmrid(dmrid);
        pkt.setPassword(password);
        pkt.devModel = (byte) devModel;
        String locStr = NRLProtocol.MSG_PREFIX_LOC + lat + "," + lng;
        pkt.data = locStr.getBytes(StandardCharsets.UTF_8);
        return pkt;
    }

    // ========== 工厂方法: 切换群组 ==========

    public static NRLPacket createSwitchGroup(String callSign, int ssid, int dmrid, String password,
                                              int devModel, int groupId) {
        NRLPacket pkt = new NRLPacket();
        pkt.type = NRLProtocol.TYPE_DEVICE_OP;
        pkt.setCallSign(callSign);
        pkt.ssid = (byte) ssid;
        pkt.setDmrid(dmrid);
        pkt.setPassword(password);
        pkt.devModel = (byte) devModel;
        // Data[0] = 0x01 (切换群组), Data[1:5] = group_id (大端 uint32)
        pkt.data = new byte[5];
        pkt.data[0] = NRLProtocol.OP_SWITCH_GROUP;
        pkt.data[1] = (byte) ((groupId >> 24) & 0xFF);
        pkt.data[2] = (byte) ((groupId >> 16) & 0xFF);
        pkt.data[3] = (byte) ((groupId >> 8) & 0xFF);
        pkt.data[4] = (byte) (groupId & 0xFF);
        return pkt;
    }

    // ========== 工厂方法: 获取群组列表 ==========

    public static NRLPacket createGetGroupList(String callSign, int ssid, int dmrid, String password,
                                               int devModel) {
        NRLPacket pkt = new NRLPacket();
        pkt.type = NRLProtocol.TYPE_DEVICE_OP;
        pkt.setCallSign(callSign);
        pkt.ssid = (byte) ssid;
        pkt.setDmrid(dmrid);
        pkt.setPassword(password);
        pkt.devModel = (byte) devModel;
        pkt.data = new byte[]{NRLProtocol.OP_GET_GROUP_LIST};
        return pkt;
    }

    // ========== Getter / Setter ==========

    public byte getType() {
        return type;
    }

    public byte getStatus() {
        return status;
    }

    public byte[] getData() {
        return data;
    }

    public String getCallSignStr() {
        return NRLPacket.bytesToAscii(callSign);
    }

    public int getDmrid() {
        return ((dmrid[0] & 255) << 16) | ((dmrid[1] & 255) << 8) | (dmrid[2] & 255);
    }

    public int getSsid() {
        return ssid & 0xFF;
    }

    public int getDevModel() {
        return devModel & 0xFF;
    }

    public short getLength() {
        return length;
    }

    public short getCount() {
        return count;
    }

    public void setCount(short count) {
        this.count = count;
    }

    public byte[] getOrigCallSign() {
        return origCallSign;
    }

    public byte[] getOrigIp() {
        return origIp;
    }

    public String getOrigIpStr() {
        if (origIp == null || origIp.length < 4) return "";
        return String.format("%d.%d.%d.%d",
                origIp[0] & 0xFF, origIp[1] & 0xFF, origIp[2] & 0xFF, origIp[3] & 0xFF);
    }

    public void setCallSign(String callSign) {
        if (callSign == null) callSign = "N0CALL";
        byte[] bytes = callSign.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII);
        Arrays.fill(this.callSign, (byte) 0);
        int len = Math.min(bytes.length, 6);
        System.arraycopy(bytes, 0, this.callSign, 0, len);
    }

    public void setSsid(int ssid) {
        this.ssid = (byte) ssid;
    }

    public void setDevModel(int devModel) {
        this.devModel = (byte) devModel;
    }

    public void setDmrid(int dmrid) {
        this.dmrid[0] = (byte) ((dmrid >> 16) & 0xFF);
        this.dmrid[1] = (byte) ((dmrid >> 8) & 0xFF);
        this.dmrid[2] = (byte) (dmrid & 0xFF);
    }

    public void setDmrid(String dmridStr) {
        try {
            setDmrid(Integer.parseInt(dmridStr));
        } catch (NumberFormatException e) {
            Arrays.fill(this.dmrid, (byte) 0);
        }
    }

    public void setPassword(String password) {
        Arrays.fill(this.password, (byte) 0);
        if (password == null) return;
        byte[] bytes = password.getBytes(StandardCharsets.US_ASCII);
        int len = Math.min(bytes.length, 11);
        System.arraycopy(bytes, 0, this.password, 0, len);
    }

    public void setType(int type) {
        this.type = (byte) type;
    }

    public void setStatus(int status) {
        this.status = (byte) status;
    }

    public void setData(byte[] data) {
        this.data = data;
    }

    // ========== 工具方法 ==========

    /**
     * 将字节数组转为 ASCII 字符串 (截断到第一个 \0)。
     */
    public static String bytesToAscii(byte[] bytes) {
        if (bytes == null) return "";
        int len = 0;
        for (byte b : bytes) {
            if (b == 0) break;
            len++;
        }
        return new String(bytes, 0, len, StandardCharsets.US_ASCII);
    }

    /**
     * 从数据载荷中解析文本消息内容 (去除前缀)。
     */
    public static String parseTextMessage(byte[] data) {
        if (data == null || data.length == 0) return "";
        String msg = new String(data, StandardCharsets.UTF_8);
        for (String prefix : new String[]{
                NRLProtocol.MSG_PREFIX_TEXT, NRLProtocol.MSG_PREFIX_LOC,
                NRLProtocol.MSG_PREFIX_JSON, NRLProtocol.MSG_PREFIX_XML,
                NRLProtocol.MSG_PREFIX_HTML, NRLProtocol.MSG_PREFIX_BIN,
                NRLProtocol.MSG_PREFIX_IMG, NRLProtocol.MSG_PREFIX_VIDEO,
                NRLProtocol.MSG_PREFIX_AUDIO}) {
            if (msg.startsWith(prefix)) {
                return msg.substring(prefix.length());
            }
        }
        return msg;
    }

    @Override
    public String toString() {
        return String.format("NRLPacket{type=%d, callsign=%s, ssid=%d, model=%d, status=%d, dataLen=%d}",
                type & 0xFF, getCallSignStr(), ssid & 0xFF, devModel & 0xFF, status & 0xFF,
                data != null ? data.length : 0);
    }
}
