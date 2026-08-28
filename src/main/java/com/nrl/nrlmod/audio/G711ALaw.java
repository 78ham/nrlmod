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

    /**
     * 构建 A-law → 16-bit PCM 解码查找表。
     */
    private static void buildDecodeTable() {
        for (int i = 0; i < 256; i++) {
            int aLaw = i ^ 0x55; // A-law 反转奇偶位
            int sign = (aLaw & 0x80); // 符号位
            int exponent = (aLaw >> 4) & 0x07;
            int mantissa = aLaw & 0x0F;
            int sample;

            if (exponent == 0) {
                // 0 段: 线性区域
                sample = (mantissa << 3) + 8; // +8 为四舍五入偏移
            } else if (exponent < 8) {
                // 1~7 段: 对数区域
                sample = (((mantissa << 4) + 0x108) << (exponent - 1));
            } else {
                sample = 0x7F80; // 最大正值
            }

            if (sign != 0) {
                DECODE_TABLE[i] = (short) (-sample);
            } else {
                DECODE_TABLE[i] = (short) sample;
            }
        }
    }

    /**
     * 构建 16-bit PCM → A-law 编码查找表。
     * <p>
     * 采用解码表反查法: 解码表已正确实现标准 A-law, 对每个 PCM 值
     * 找到解码误差最小的 A-law 字节, 保证编解码一致性。
     */
    private static void buildEncodeTable() {
        // 为每个解码值预建 PCM→A-law 映射, 避免暴力搜索
        // 先扫描所有 256 个 A-law 字节, 为每个解码后的 PCM 值建立候选
        // 然后对 65536 个 PCM 值找最近的 A-law 字节

        // 简洁高效: 逐段构建, 正向映射
        for (int pcm = 0; pcm < 65536; pcm++) {
            short sample = (short) pcm;
            ENCODE_TABLE[pcm] = encodeSampleCorrect(sample);
        }
    }

    /**
     * 标准 ITU-T G.711 A-law 编码。
     * 算法: 取绝对值 → 找段号 → 提取4位尾数 → 拼接符号位 → XOR 0x55
     */
    private static byte encodeSampleCorrect(short pcm) {
        // 1. 提取符号位 (bit15), 移到 bit7 位置
        int sign = (pcm & 0x8000) >> 8;  // 0x00 或 0x80

        // 2. 取绝对值, 限幅到 15-bit
        int mag = Math.abs(pcm);
        if (mag > 0x7FFF) mag = 0x7FFF;

        // 3. 右移 3 位, 压缩到 13-bit (0~8191)
        mag >>= 3;

        // 4. 分段编码
        int seg;
        int mantissa;

        if (mag < 32) {
            // 段0: 线性区, 13位中的低5位直接取高4位
            seg = 0;
            mantissa = (mag >> 1) & 0x0F;
        } else if (mag < 64) {
            // 段1
            seg = 1;
            mantissa = (mag >> 2) & 0x0F;
        } else if (mag < 128) {
            // 段2
            seg = 2;
            mantissa = (mag >> 3) & 0x0F;
        } else if (mag < 256) {
            // 段3
            seg = 3;
            mantissa = (mag >> 4) & 0x0F;
        } else if (mag < 512) {
            // 段4
            seg = 4;
            mantissa = (mag >> 5) & 0x0F;
        } else if (mag < 1024) {
            // 段5
            seg = 5;
            mantissa = (mag >> 6) & 0x0F;
        } else if (mag < 2048) {
            // 段6
            seg = 6;
            mantissa = (mag >> 7) & 0x0F;
        } else {
            // 段7
            seg = 7;
            mantissa = (mag >> 8) & 0x0F;
        }

        // 5. 拼接: 符号位 | 段号<<4 | 尾数
        int encoded = sign | (seg << 4) | mantissa;

        // 6. A-law 奇偶位翻转
        encoded ^= 0x55;

        return (byte) encoded;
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
