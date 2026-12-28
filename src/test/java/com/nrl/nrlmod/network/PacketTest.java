package com.nrl.nrlmod.network;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class PacketTest {
    @Test
    void fieldsAndUTF8RoundTrip() {
        NRLPacket packet = NRLPacket.createTextMessage("n0call", 255, 0xffffff, "", 200, "测试, hello");
        byte[] wire = packet.encode();
        NRLPacket decoded = NRLPacket.decode(wire);
        assertNotNull(decoded);
        assertEquals("N0CALL", decoded.getCallSignStr());
        assertEquals(0xffffff, decoded.getDmrid());
        assertEquals(255, decoded.getSsid());
        assertEquals(200, decoded.getDevModel());
        assertEquals("测试, hello", NRLPacket.parseTextMessage(decoded.getData()));
        assertNull(NRLPacket.decode(Arrays.copyOf(wire, wire.length - 1)));
        assertNull(NRLPacket.decode(Arrays.copyOf(wire, 47)));
        wire[0] = 0;
        assertNull(NRLPacket.decode(wire));
    }

    @Test
    void groupIdUsesAllFourBytes() {
        assertArrayEquals(new byte[]{1, 1, 2, 3, 4},
                NRLPacket.createSwitchGroup("TEST", 1, 0, "", 107, 0x01020304).getData());
    }
}
