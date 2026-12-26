package com.nrl.nrlmod.audio;

import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLProtocol;

import javax.sound.sampled.SourceDataLine;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

/** 限制实时播放积压，切发言人和静音时丢弃旧语音。 */
public class AudioPlayer {
    private final LinkedBlockingQueue<byte[]> audioQueue = new LinkedBlockingQueue<>(12);
    private final String deviceName;
    private volatile SourceDataLine speakerLine;
    private volatile Thread playThread;
    private volatile boolean muted;

    public AudioPlayer() { this(null); }

    public AudioPlayer(String deviceName) {
        this.deviceName = deviceName;
    }

    public static List<String> listOutputDevices() {
        return PcmAudio.devices(SourceDataLine.class);
    }

    public boolean open() {
        speakerLine = PcmAudio.open(SourceDataLine.class, deviceName);
        return speakerLine != null;
    }

    public synchronized void startPlayback() {
        SourceDataLine line = speakerLine;
        if (playThread != null || line == null) return;
        line.start();
        playThread = new Thread(() -> playbackLoop(line), "NRL-AudioPlayer");
        playThread.setDaemon(true);
        playThread.start();
    }

    private void playbackLoop(SourceDataLine line) {
        double ratio = line.getFormat().getSampleRate() / NRLProtocol.G711_SAMPLE_RATE;
        while (playThread == Thread.currentThread() && line.isOpen()) {
            try {
                byte[] frame = audioQueue.take();
                if (muted) continue;
                byte[] pcm = PcmAudio.convert(G711ALaw.decodeToBytes(frame),
                        (int) Math.round(frame.length * ratio), NRLConfig.AUDIO_OUTPUT_VOLUME.get());
                if (!muted && playThread == Thread.currentThread()) line.write(pcm, 0, pcm.length);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public void offerFrame(byte[] frame) {
        if (!isPlaying() || muted || frame.length == 0) return;
        if (!audioQueue.offer(frame)) {
            audioQueue.poll();
            audioQueue.offer(frame);
        }
    }

    public void clearQueue() {
        audioQueue.clear();
        SourceDataLine line = speakerLine;
        if (line != null) line.flush();
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) clearQueue();
    }

    public boolean isMuted() { return muted; }
    public boolean isPlaying() { return playThread != null; }
    public int getQueueSize() { return audioQueue.size(); }

    public synchronized void stopPlayback() {
        Thread old = playThread;
        playThread = null;
        if (old != null) old.interrupt();
        if (speakerLine != null) speakerLine.stop();
        clearQueue();
    }

    public synchronized void close() {
        stopPlayback();
        if (speakerLine != null) {
            speakerLine.close();
            speakerLine = null;
        }
    }
}
