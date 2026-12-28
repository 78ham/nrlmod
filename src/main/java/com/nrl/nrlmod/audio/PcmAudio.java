package com.nrl.nrlmod.audio;

import com.nrl.nrlmod.network.NRLProtocol;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import java.util.ArrayList;
import java.util.List;

/** 单声道 16 位 little-endian PCM。设备和无线电均按 20 ms 帧处理。 */
final class PcmAudio {
    private static final int[] RATES = {NRLProtocol.G711_SAMPLE_RATE, 48000, 44100};

    private PcmAudio() {}

    static AudioFormat format(int rate) {
        return new AudioFormat(rate, 16, 1, true, false);
    }

    static List<String> devices(Class<? extends DataLine> type) {
        List<String> devices = new ArrayList<>();
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            try {
                Mixer mixer = AudioSystem.getMixer(info);
                for (int rate : RATES) {
                    if (mixer.isLineSupported(new DataLine.Info(type, format(rate)))) {
                        devices.add(info.getName());
                        break;
                    }
                }
            } catch (IllegalArgumentException | SecurityException ignored) {
                // 枚举期间设备可能已移除。
            }
        }
        return devices;
    }

    /** 优先使用用户选择的设备，逐个尝试常见采样率。 */
    static <T extends DataLine> T open(Class<T> type, String name) {
        if (name != null && !name.isEmpty()) {
            for (Mixer.Info info : AudioSystem.getMixerInfo()) {
                if (!info.getName().equals(name)) continue;
                T selected = tryOpen(type, info);
                if (selected != null) return selected;
            }
        }
        return tryOpen(type, null);
    }

    private static <T extends DataLine> T tryOpen(Class<T> type, Mixer.Info mixer) {
        for (int rate : RATES) {
            AudioFormat format = format(rate);
            DataLine.Info info = new DataLine.Info(type, format);
            T line = null;
            try {
                line = type.cast(mixer == null ? AudioSystem.getLine(info) : AudioSystem.getMixer(mixer).getLine(info));
                int bufferSize = rate * 2 * NRLProtocol.FRAME_INTERVAL_MS / 1000 * 4;
                if (line instanceof TargetDataLine) {
                    ((TargetDataLine) line).open(format, bufferSize);
                } else {
                    ((SourceDataLine) line).open(format, bufferSize);
                }
                return line;
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException ex) {
                if (line != null) line.close();
            }
        }
        return null;
    }

    /** 降采样按区间求均值，升采样用线性插值；增益后饱和处理，避免音量溢出。 */
    static byte[] convert(byte[] input, int samples, double gain) {
        int length = input.length / 2;
        if (samples == length && gain == 1.0) return input;
        byte[] output = new byte[2 * samples];
        for (int i = 0; i < samples; i++) {
            long position = (long) i * length;
            int start = (int) (position / samples);
            double value;
            if (length > samples) {
                int end = (int) ((position + length) / samples);
                int sum = 0;
                for (int j = start; j < end; j++) sum += sample(input, j);
                value = (double) sum / (end - start);
            } else {
                int a = sample(input, start);
                int b = sample(input, Math.min(length - 1, start + 1));
                value = a + (b - a) * (position % samples) / (double) samples;
            }
            int pcm = (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value * gain)));
            output[2 * i] = (byte) pcm;
            output[2 * i + 1] = (byte) (pcm >> 8);
        }
        return output;
    }

    private static int sample(byte[] pcm, int i) {
        return (pcm[2 * i] & 255) | (pcm[2 * i + 1] << 8);
    }
}
