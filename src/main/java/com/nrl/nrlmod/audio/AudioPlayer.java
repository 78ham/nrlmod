package com.nrl.nrlmod.audio;

import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLProtocol;

import javax.sound.sampled.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * 音频播放器。
 * <p>
 * 接收 G.711 A-law 编码的语音帧 (20ms, 160字节),
 * 解码为 16-bit PCM 后播放。
 * <p>
 * 支持指定音频输出设备, 并在播放前对 PCM 样本应用输出音量。
 */
public class AudioPlayer {

    private SourceDataLine speakerLine;
    private Thread playThread;
    private volatile boolean playing = false;
    private volatile boolean muted = false;

    private final LinkedBlockingQueue<byte[]> audioQueue;
    private final String deviceName;
    private final AudioFormat format;

    // 抖动缓冲 (帧数), 1帧 = 20ms 延迟
    private static final int JITTER_BUFFER_FRAMES = 1;

    public AudioPlayer() {
        this(null);
    }

    /**
     * @param deviceName 指定的音频设备名 (null 或空 = 系统默认)
     */
    public AudioPlayer(String deviceName) {
        this.audioQueue = new LinkedBlockingQueue<>(500);
        this.deviceName = deviceName;
        this.format = new AudioFormat(
                NRLProtocol.G711_SAMPLE_RATE, // 8000 Hz
                16,                             // 16-bit
                1,                              // 单声道
                true,                           // 有符号
                false                           // little-endian
        );
    }

    /**
     * 列出所有支持播放的音频设备名。
     */
    public static List<String> listOutputDevices() {
        List<String> devices = new ArrayList<>();
        AudioFormat fmt = new AudioFormat(NRLProtocol.G711_SAMPLE_RATE, 16, 1, true, false);
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            Mixer mixer = AudioSystem.getMixer(info);
            try {
                if (mixer.isLineSupported(new DataLine.Info(SourceDataLine.class, fmt))) {
                    devices.add(info.getName());
                }
            } catch (Exception ignored) {}
        }
        return devices;
    }

    /**
     * 打开音频输出设备。
     */
    public boolean open() {
        try {
            speakerLine = openSourceDataLine(deviceName, format,
                    NRLProtocol.G711_FRAME_BYTES * 2 * 4); // 缓冲 = 4帧 (减小延迟)
            return speakerLine != null;
        } catch (LineUnavailableException e) {
            return false;
        }
    }

    /**
     * 通过指定 Mixer 打开 SourceDataLine, 失败则尝试系统默认。
     */
    private SourceDataLine openSourceDataLine(String devName, AudioFormat fmt, int bufSize)
            throws LineUnavailableException {
        if (devName != null && !devName.isEmpty()) {
            for (Mixer.Info info : AudioSystem.getMixerInfo()) {
                if (info.getName().equals(devName)) {
                    Mixer mixer = AudioSystem.getMixer(info);
                    DataLine.Info lineInfo = new DataLine.Info(SourceDataLine.class, fmt);
                    if (mixer.isLineSupported(lineInfo)) {
                        SourceDataLine line = (SourceDataLine) mixer.getLine(lineInfo);
                        line.open(fmt, bufSize);
                        return line;
                    }
                    break;
                }
            }
        }
        // 系统默认
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
        if (!AudioSystem.isLineSupported(info)) return null;
        SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
        line.open(fmt, bufSize);
        return line;
    }

    /**
     * 开始播放线程。
     */
    public void startPlayback() {
        if (playing || speakerLine == null) return;
        playing = true;
        speakerLine.start();
        playThread = new Thread(this::playbackLoop, "NRL-AudioPlayer");
        playThread.setDaemon(true);
        playThread.start();
    }

    private void playbackLoop() {
        int preBufferCount = 0;
        final int preBufferTarget = JITTER_BUFFER_FRAMES;

        while (playing && speakerLine != null) {
            try {
                byte[] g711Frame = audioQueue.poll(50, TimeUnit.MILLISECONDS);
                if (g711Frame == null) continue;
                if (muted) continue;

                // 解码 G.711 A-law → 16-bit PCM
                byte[] pcm = G711ALaw.decodeToBytes(g711Frame);

                // 应用输出音量
                applyVolume(pcm);

                if (preBufferCount < preBufferTarget) {
                    preBufferCount++;
                    continue;
                }

                speakerLine.write(pcm, 0, pcm.length);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /**
     * 对 16-bit little-endian PCM 数据应用输出音量。
     * 音量值来自 NRLConfig.AUDIO_OUTPUT_VOLUME, 1.0 = 不变。
     */
    private void applyVolume(byte[] pcm) {
        double volume = NRLConfig.AUDIO_OUTPUT_VOLUME.get();
        if (volume == 1.0 || volume <= 0) return;

        int samples = pcm.length / 2;
        for (int i = 0; i < samples; i++) {
            int lo = pcm[i * 2] & 0xFF;
            int hi = pcm[i * 2 + 1];
            short sample = (short) ((hi << 8) | lo);

            double scaled = sample * volume;
            if (scaled > 32767) scaled = 32767;
            else if (scaled < -32768) scaled = -32768;

            short result = (short) scaled;
            pcm[i * 2] = (byte) (result & 0xFF);
            pcm[i * 2 + 1] = (byte) ((result >> 8) & 0xFF);
        }
    }

    /**
     * 将接收到的 G.711 A-law 语音帧加入播放队列。
     */
    public void offerFrame(byte[] g711Data) {
        if (!playing) return;
        audioQueue.offer(g711Data);
    }

    /**
     * 清空播放队列 (用于切换说话者时减少延迟)。
     */
    public void clearQueue() {
        audioQueue.clear();
    }

    public void setMuted(boolean muted) { this.muted = muted; }
    public boolean isMuted() { return muted; }

    /**
     * 停止播放。
     */
    public void stopPlayback() {
        playing = false;
        if (speakerLine != null) {
            speakerLine.stop();
            speakerLine.flush();
        }
        audioQueue.clear();
        if (playThread != null) {
            playThread.interrupt();
            playThread = null;
        }
    }

    /**
     * 关闭并释放音频设备。
     */
    public void close() {
        stopPlayback();
        if (speakerLine != null) {
            speakerLine.close();
            speakerLine = null;
        }
    }

    public boolean isPlaying() { return playing; }
    public int getQueueSize() { return audioQueue.size(); }
}
