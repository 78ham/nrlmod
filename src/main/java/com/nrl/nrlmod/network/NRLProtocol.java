package com.nrl.nrlmod.network;

/**
 * NRL21 二进制通信协议常量定义。
 * 参照 NRLLink v2.0.0 接口文档第2节。
 */
public final class NRLProtocol {

    private NRLProtocol() {}

    // ====== 报文头格式 ======
    /** 报文头固定长度 (48字节) */
    public static final int HEADER_SIZE = 48;

    /** 版本标识 "NRL2" */
    public static final byte[] VERSION = {'N', 'R', 'L', '2'};

    /** 默认 UDP 端口 */
    public static final int DEFAULT_UDP_PORT = 60050;

    // ====== 头部字段偏移 ======
    public static final int OFFSET_VERSION       = 0;
    public static final int OFFSET_LENGTH        = 4;
    public static final int OFFSET_DMRID         = 6;
    public static final int OFFSET_PASSWORD      = 9;
    public static final int OFFSET_TYPE          = 20;
    public static final int OFFSET_STATUS        = 21;
    public static final int OFFSET_COUNT         = 22;
    public static final int OFFSET_CALLSIGN      = 24;
    public static final int OFFSET_SSID          = 30;
    public static final int OFFSET_DEV_MODEL     = 31;
    public static final int OFFSET_ORIG_CALLSIGN = 32;
    public static final int OFFSET_ORIG_SSID     = 38;
    public static final int OFFSET_ORIG_IP       = 39;
    public static final int OFFSET_RESERVED      = 43;
    public static final int OFFSET_DATA          = 48;

    // ====== 数据包类型 (Type) ======
    public static final int TYPE_CONTROL         = 0;
    public static final int TYPE_VOICE_G711      = 1;
    public static final int TYPE_HEARTBEAT       = 2;
    public static final int TYPE_DEVICE_CONFIG   = 3;
    public static final int TYPE_TEXT_MESSAGE    = 5;
    public static final int TYPE_CONTROL_CHANNEL = 6;
    public static final int TYPE_DEVICE_OP       = 7;
    public static final int TYPE_VOICE_OPUS      = 8;
    public static final int TYPE_SERVER_VOICE    = 9;
    public static final int TYPE_AT_COMMAND      = 11;
    public static final int TYPE_COM_PASSTHROUGH = 12;

    // ====== AT 命令子类型 ======
    public static final int AT_QUERY    = 0;
    public static final int AT_WRITE    = 1;
    public static final int AT_RESPONSE = 2;

    // ====== 设备型号 (DevModel) ======
    public static final int DEVMODEL_HARDWARE    = 0;
    public static final int DEVMODEL_WECHAT_MP   = 100;
    public static final int DEVMODEL_ANDROID     = 101;
    public static final int DEVMODEL_IOS         = 102;
    public static final int DEVMODEL_WINDOWS     = 103;
    public static final int DEVMODEL_BROWSER     = 105;
    public static final int DEVMODEL_RESCUE      = 106;
    public static final int DEVMODEL_SERVER      = 200;
    public static final int DEVMODEL_BM_GATEWAY  = 201;
    public static final int DEVMODEL_NANNY       = 250;
    public static final int DEVMODEL_FULLNET     = 255;

    /** Minecraft 客户端使用的设备型号 (避免与DEVMODEL_WINDOWS=103冲突) */
    public static final int DEVMODEL_MC_CLIENT   = 107;

    // ====== 状态标志 (Status bit) ======
    public static final int STATUS_DCD_PTT       = 0x01;  // bit0 = DCD/PTT

    // ====== Type=5 文本消息子类型前缀 ======
    public static final String MSG_PREFIX_TEXT  = "[text]";
    public static final String MSG_PREFIX_LOC   = "[loc]";
    public static final String MSG_PREFIX_JSON  = "[json]";
    public static final String MSG_PREFIX_XML   = "[xml]";
    public static final String MSG_PREFIX_HTML  = "[html]";
    public static final String MSG_PREFIX_BIN   = "[bin]";
    public static final String MSG_PREFIX_IMG   = "[img]";
    public static final String MSG_PREFIX_VIDEO = "[video]";
    public static final String MSG_PREFIX_AUDIO = "[audio]";

    // ====== Type=7 设备操作子类型 ======
    public static final int OP_SWITCH_GROUP    = 0x01;
    public static final int OP_GET_GROUP_LIST  = 0x02;

    // ====== 语音参数 ======
    /** G.711 A-law 采样率 */
    public static final int G711_SAMPLE_RATE = 8000;
    /** G.711 每帧样本数 (20ms) */
    public static final int G711_FRAME_SAMPLES = 160;
    /** G.711 每帧字节数 (20ms, 8-bit) */
    public static final int G711_FRAME_BYTES = 160;
    /** 帧间隔 (毫秒) */
    public static final int FRAME_INTERVAL_MS = 20;

    // ====== 心跳参数 ======
    /** 心跳发送间隔 (毫秒) - NRLLink文档规定设备每1秒发送一次 */
    public static final int HEARTBEAT_INTERVAL_MS = 1000;
    /** 在线超时 (毫秒, 6秒未收到心跳则离线) */
    public static final int ONLINE_TIMEOUT_MS = 6000;

    // ====== HTTP API 错误码 ======
    public static final int API_CODE_SUCCESS       = 20000;
    public static final int API_CODE_BUSINESS_ERR  = 20001;
    public static final int API_CODE_LOGIN_FAILED  = 60204;
    public static final int API_CODE_TOKEN_ERROR   = 50008;

    /** WebSocket 语音监听端点路径 */
    public static final String WS_CALLS_PATH = "/ws/calls";
    /** WebSocket 通用端点路径 */
    public static final String WS_GENERAL_PATH = "/ws";

    /** Room Key 前缀 */
    public static final String ROOM_PUBLIC_PREFIX  = "public:";
    public static final String ROOM_PRIVATE_PREFIX = "private:";
}
