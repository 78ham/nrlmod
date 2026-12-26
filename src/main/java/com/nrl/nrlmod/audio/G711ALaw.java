package com.nrl.nrlmod.audio;

/**
 * G.711 A-law 语音编解码器。
 * <p>
 * 将 16-bit PCM 线性音频与 8-bit A-law 非线性编码互相转换。
 * 采样率 8kHz, 每帧 20ms = 160 样本 = 160 字节 A-law。
 */
public final class G711ALaw {

    private G711ALaw() {}

    // A-law 解码查找表 (256 个条目)
    private static final short[] DECODE_TABLE = new short[256];
    // A-law 编码查找表 (65536 个条目, 空间换时间)
    private static final byte[] ENCODE_TABLE = new byte[65536];

    static {
        buildDecodeTable();
        buildEncodeTable();
    }

    /** A-law 首段步长为 16，零附近的两个重建值为 +8 和 -8。 */
    private static void buildDecodeTable() {
        for (int i = 0; i < DECODE_TABLE.length; i++) {
            int code = i ^ 0x55;
            int segment = (code >> 4) & 7;
            int sample = ((code & 15) << 4) + 8;
            if (segment != 0) sample = (sample + 256) << (segment - 1);
            DECODE_TABLE[i] = (short) ((code & 0x80) != 0 ? sample : -sample);
        }
    }

    /** 使用负值的反码确定量化区间，包含 -32768 边界。 */
    private static void buildEncodeTable() {
        for (int i = 0; i < ENCODE_TABLE.length; i++) {
            int pcm = (short) i;
            int magnitude = pcm < 0 ? ~pcm : pcm;
            int segment = Math.max(0, 24 - Integer.numberOfLeadingZeros(magnitude));
            int mantissa = (magnitude >> Math.max(4, segment + 3)) & 15;
            ENCODE_TABLE[i] = (byte) (((segment << 4) | mantissa) ^ (pcm < 0 ? 0x55 : 0xD5));
        }
    }

    /**
     * 将 16-bit PCM 数组编码为 A-law 字节数组。
     *
     * @param pcm    16-bit 线性 PCM 数据 (little-endian, 大端序在Java中需注意)
     * @param offset 起始偏移
     * @param length 样本数 (非字节数)
     * @return A-law 编码字节数组
     */
    public static byte[] encode(short[] pcm, int offset, int length) {
        byte[] alaw = new byte[length];
        for (int i = 0; i < length; i++) {
            int idx = pcm[offset + i] & 0xFFFF;
            alaw[i] = ENCODE_TABLE[idx];
        }
        return alaw;
    }

    /**
     * 将 A-law 字节数组解码为 16-bit PCM 数组。
     *
     * @param alaw A-law 编码字节数组
     * @return 16-bit 线性 PCM 数据
     */
    public static short[] decode(byte[] alaw) {
        short[] pcm = new short[alaw.length];
        for (int i = 0; i < alaw.length; i++) {
            pcm[i] = DECODE_TABLE[alaw[i] & 0xFF];
        }
        return pcm;
    }

    /**
     * 将 A-law 字节数组解码为 little-endian 字节格式的 PCM (用于 javax.sound)。
     *
     * @param alaw A-law 编码字节数组
     * @return little-endian 16-bit PCM 字节数组
     */
    public static byte[] decodeToBytes(byte[] alaw) {
        byte[] pcm = new byte[alaw.length * 2];
        for (int i = 0; i < alaw.length; i++) {
            short sample = DECODE_TABLE[alaw[i] & 0xFF];
            pcm[i * 2] = (byte) (sample & 0xFF);         // low byte
            pcm[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF); // high byte
        }
        return pcm;
    }

    /**
     * 将 little-endian 16-bit PCM 字节数组编码为 A-law。
     *
     * @param pcmBytes little-endian PCM 字节数组
     * @return A-law 编码字节数组
     */
    public static byte[] encodeFromBytes(byte[] pcmBytes) {
        int samples = pcmBytes.length / 2;
        byte[] alaw = new byte[samples];
        for (int i = 0; i < samples; i++) {
            int lo = pcmBytes[i * 2] & 0xFF;
            int hi = pcmBytes[i * 2 + 1] & 0xFF;
            int idx = (hi << 8) | lo;
            alaw[i] = ENCODE_TABLE[idx];
        }
        return alaw;
    }

    /**
     * 将 little-endian 16-bit PCM 字节数组编码为 A-law (指定范围)。
     *
     * @param pcmBytes little-endian PCM 字节数组
     * @param offset   起始字节偏移
     * @param length   要编码的字节数 (必须为偶数)
     * @return A-law 编码字节数组
     */
    public static byte[] encodeFromBytes(byte[] pcmBytes, int offset, int length) {
        int samples = length / 2;
        byte[] alaw = new byte[samples];
        for (int i = 0; i < samples; i++) {
            int lo = pcmBytes[offset + i * 2] & 0xFF;
            int hi = pcmBytes[offset + i * 2 + 1] & 0xFF;
            int idx = (hi << 8) | lo;
            alaw[i] = ENCODE_TABLE[idx];
        }
        return alaw;
    }
}
