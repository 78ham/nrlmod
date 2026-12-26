package com.nrl.nrlmod.audio;

import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLProtocol;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.TargetDataLine;
import java.util.List;
import java.util.function.Consumer;

/** 按住 PTT 时采集单声道 PCM。每 20 ms 转换为一个 160 字节的 A-law 帧。 */
public class AudioCapture {
    private final Consumer<byte[]> frameCallback;
    private final String deviceName;
    private volatile TargetDataLine micLine;
    private volatile Thread captureThread;
    private volatile boolean pttActive;

    public AudioCapture(Consumer<byte[]> frameCallback) {
        this(frameCallback, null);
    }

    public AudioCapture(Consumer<byte[]> frameCallback, String deviceName) {
        this.frameCallback = frameCallback;
        this.deviceName = deviceName;
    }

    public static List<String> listInputDevices() {
        return PcmAudio.devices(TargetDataLine.class);
    }

    public boolean open() {
        micLine = PcmAudio.open(TargetDataLine.class, deviceName);
        return micLine != null;
    }

    public synchronized void startCapture() {
        TargetDataLine line = micLine;
        if (captureThread != null || line == null) return;
        line.flush();
        line.start();
        captureThread = new Thread(() -> captureLoop(line), "NRL-AudioCapture");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    private void captureLoop(TargetDataLine line) {
        int samples = Math.round(line.getFormat().getSampleRate() * NRLProtocol.FRAME_INTERVAL_MS / 1000);
        byte[] frame = new byte[samples * 2];
        int pos = 0;
        while (captureThread == Thread.currentThread() && line.isOpen()) {
            int read = line.read(frame, pos, frame.length - pos);
            if (read <= 0) continue;
            pos += read;
            if (pos < frame.length) continue;
            if (pttActive && captureThread == Thread.currentThread()) {
                byte[] pcm = PcmAudio.convert(frame, NRLProtocol.G711_FRAME_SAMPLES, NRLConfig.AUDIO_INPUT_GAIN.get());
                frameCallback.accept(G711ALaw.encodeFromBytes(pcm));
            }
            pos = 0;
        }
    }

    public synchronized void setPTT(boolean active) {
        if (!active) {
            stopCapture();
        } else if (micLine != null) {
            startCapture();
            pttActive = captureThread != null;
        }
    }

    public synchronized void stopCapture() {
        pttActive = false;
        Thread old = captureThread;
        captureThread = null;
        if (old != null) {
            old.interrupt();
            micLine.stop();
            micLine.flush();
        }
    }

    public synchronized void close() {
        stopCapture();
        if (micLine != null) {
            micLine.close();
            micLine = null;
        }
    }

    public boolean isPTTActive() { return pttActive; }
    public boolean isCapturing() { return captureThread != null; }

    public AudioFormat getFormat() {
        TargetDataLine line = micLine;
        return line != null ? line.getFormat() : PcmAudio.format(NRLProtocol.G711_SAMPLE_RATE);
    }
}
