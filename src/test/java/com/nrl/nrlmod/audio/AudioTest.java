package com.nrl.nrlmod.audio;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.*;

class AudioTest {
    @Test
    void standardAlawVectorsAndAllReconstructionLevels() {
        short[] pcm = {-32768, -1000, -256, -25, -1, 0, 1, 25, 256, 1000, 32767};
        byte[] expected = {0x2a, 0x7a, 0x5a, 0x54, 0x55, (byte) 0xd5, (byte) 0xd5, (byte) 0xd4,
                (byte) 0xc5, (byte) 0xfa, (byte) 0xaa};
        assertArrayEquals(expected, G711ALaw.encode(pcm, 0, pcm.length));
        byte[] codes = new byte[256];
        for (int i = 0; i < codes.length; i++) codes[i] = (byte) i;
        assertArrayEquals(codes, G711ALaw.encodeFromBytes(G711ALaw.decodeToBytes(codes)));
        assertArrayEquals(new short[]{-8, 8, 32256, -32256},
                G711ALaw.decode(new byte[]{0x55, (byte) 0xd5, (byte) 0xaa, 0x2a}));
    }

    @Test
    void deviceFallbackKeepsTwentyMillisecondsAndClipsGain() {
        for (int samples : new int[]{160, 882, 960}) {
            byte[] pcm = new byte[samples * 2];
            ByteBuffer buffer = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < samples; i++) buffer.putShort((short) (i < samples / 2 ? 30000 : -30000));
            byte[] converted = PcmAudio.convert(pcm, 160, 2);
            assertEquals(320, converted.length);
            assertEquals(160, G711ALaw.encodeFromBytes(converted).length);
            ByteBuffer result = ByteBuffer.wrap(converted).order(ByteOrder.LITTLE_ENDIAN);
            assertEquals(Short.MAX_VALUE, result.getShort(0));
            assertEquals(Short.MIN_VALUE, result.getShort(318));
            assertEquals(pcm.length, PcmAudio.convert(converted, samples, 1.0).length);
        }
    }
}
