package com.nrl.nrlmod.audio;

import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLProtocol;

import javax.sound.sampled.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 麦克风音频采集器。
 * <p>
 * 使用 javax.sound.sampled 采集 16-bit 单声道 8kHz PCM 音频,
 * 每帧 (20ms = 320 字节 = 160 样本) 经 G.711 A-law 编码后,
 * 通过回调传递给上层 (UDP 发送)。
 * <p>
 * 支持指定音频设备 (Mixer), 并在编码前对 PCM 样本应用输入增益。
 */
public class AudioCapture {

    private TargetDataLine micLine;
    private Thread captureThread;
    private volatile boolean capturing = false;
    private volatile boolean pttActive = false;

    private final Consumer<byte[]> frameCallback;
    private final String deviceName;

    // 音频格式: 8kHz, 16-bit, 单声道, 有符号, little-endian
    private final AudioFormat format;
    private final int frameBytes = NRLProtocol.G711_FRAME_SAMPLES * 2; // 160 * 2 = 320 bytes

    public AudioCapture(Consumer<byte[]> frameCallback) {
        this(frameCallback, null);
    }

    /**
     * @param frameCallback G.711 帧回调
     * @param deviceName    指定的音频设备名 (null 或空 = 系统默认)
     */
    public AudioCapture(Consumer<byte[]> frameCallback, String deviceName) {
        this.frameCallback = frameCallback;
        this.deviceName = deviceName;
        this.format = new AudioFormat(
                NRLProtocol.G711_SAMPLE_RATE,  // 8000 Hz
                16,                              // 16-bit
                1,                               // 单声道
                true,                            // 有符号
                false                            // little-endian
        );
    }

    /**
     * 列出所有支持录音的音频设备名。
     */
    public static List<String> listInputDevices() {
        List<String> devices = new ArrayList<>();
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            Mixer mixer = AudioSystem.getMixer(info);
            try {
                if (mixer.isLineSupported(new DataLine.Info(TargetDataLine.class, getPreferredFormat()))) {
                    devices.add(info.getName());
                }
            } catch (Exception ignored) {}
        }
        return devices;
    }

    private static AudioFormat getPreferredFormat() {
        return new AudioFormat(NRLProtocol.G711_SAMPLE_RATE, 16, 1, true, false);
    }

    /**
     * 打开麦克风 (初始化, 不开始采集)。
     */
    public boolean open() {
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
            micLine = openTargetDataLine(deviceName, format, frameBytes * 8);
            if (micLine == null) {
                // 降级: 尝试系统支持的格式
                return tryFallbackFormat();
            }
            return true;
        } catch (LineUnavailableException e) {
            return tryFallbackFormat();
        }
    }

    /**
     * 通过指定 Mixer 打开 TargetDataLine, 失败则尝试系统默认。
     */
    private TargetDataLine openTargetDataLine(String devName, AudioFormat fmt, int bufSize)
            throws LineUnavailableException {
        if (devName != null && !devName.isEmpty()) {
            for (Mixer.Info info : AudioSystem.getMixerInfo()) {
                if (info.getName().equals(devName)) {
                    Mixer mixer = AudioSystem.getMixer(info);
                    DataLine.Info lineInfo = new DataLine.Info(TargetDataLine.class, fmt);
                    if (mixer.isLineSupported(lineInfo)) {
                        TargetDataLine line = (TargetDataLine) mixer.getLine(lineInfo);
                        line.open(fmt, bufSize);
                        return line;
                    }
                    break;
                }
            }
        }
        // 系统默认
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, fmt);
        if (!AudioSystem.isLineSupported(info)) return null;
        TargetDataLine line = (TargetDataLine) AudioSystem.getLine(info);
        line.open(fmt, bufSize);
        return line;
    }

    /**
     * 降级方案: 尝试系统支持的格式。
     */
    private boolean tryFallbackFormat() {
        try {
            AudioFormat fallback = new AudioFormat(44100, 16, 1, true, false);
            micLine = openTargetDataLine(deviceName, fallback, 4096);
            if (micLine == null) {
                fallback = new AudioFormat(48000, 16, 1, true, false);
                micLine = openTargetDataLine(deviceName, fallback, 4096);
                if (micLine == null) return false;
            }
            return true;
        } catch (LineUnavailableException e2) {
            return false;
        }
    }

    /**
     * 开始采集音频。当 PTT 激活时, 编码后的 G.711 帧通过回调传递。
     */
    public void startCapture() {
        if (capturing || micLine == null) return;
        capturing = true;
        micLine.start();
        captureThread = new Thread(this::captureLoop, "NRL-AudioCapture");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    private void captureLoop() {
        byte[] frameBuffer = new byte[frameBytes];
        int framePos = 0;

        while (capturing && micLine != null) {
            int toRead = frameBytes - framePos;
            byte[] readBuffer = new byte[toRead];
            int bytesRead = micLine.read(readBuffer, 0, toRead);

            if (bytesRead <= 0) continue;

            // 仅在 PTT 激活时编码并发送
            if (pttActive && frameCallback != null) {
                System.arraycopy(readBuffer, 0, frameBuffer, framePos, bytesRead);
                framePos += bytesRead;

                if (framePos >= frameBytes) {
                    // 在 G.711 编码前应用输入增益
                    applyGain(frameBuffer, frameBytes);
                    byte[] g711Frame = G711ALaw.encodeFromBytes(frameBuffer, 0, frameBytes);
                    frameCallback.accept(g711Frame);
                    framePos = 0;
                }
            } else {
                framePos = 0;
            }
        }
    }

    /**
     * 对 16-bit little-endian PCM 数据应用输入增益。
     * 增益值来自 NRLConfig.AUDIO_INPUT_GAIN, 1.0 = 不变, 2.0 = 放大两倍。
     */
    private void applyGain(byte[] pcm, int length) {
        double gain = NRLConfig.AUDIO_INPUT_GAIN.get();
        if (gain == 1.0 || gain <= 0) return;

        int samples = length / 2;
        for (int i = 0; i < samples; i++) {
            int lo = pcm[i * 2] & 0xFF;
            int hi = pcm[i * 2 + 1];
            short sample = (short) ((hi << 8) | lo);

            double scaled = sample * gain;
            if (scaled > 32767) scaled = 32767;
            else if (scaled < -32768) scaled = -32768;

            short result = (short) scaled;
            pcm[i * 2] = (byte) (result & 0xFF);
            pcm[i * 2 + 1] = (byte) ((result >> 8) & 0xFF);
        }
    }

    /**
     * 设置 PTT (Push-To-Talk) 状态。
     */
    public void setPTT(boolean active) {
        this.pttActive = active;
        if (active && !capturing) {
            startCapture();
        }
    }

    /**
     * 停止采集。
     */
    public void stopCapture() {
        capturing = false;
        pttActive = false;
        if (micLine != null) micLine.stop();
        if (captureThread != null) {
            captureThread.interrupt();
            captureThread = null;
        }
    }

    /**
     * 关闭并释放麦克风资源。
     */
    public void close() {
        stopCapture();
        if (micLine != null) {
            micLine.close();
            micLine = null;
        }
    }

    public boolean isPTTActive() { return pttActive; }
    public boolean isCapturing() { return capturing; }
    public AudioFormat getFormat() { return micLine != null ? micLine.getFormat() : format; }
}
