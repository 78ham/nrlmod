package com.nrl.nrlmod.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionProfileTest {
    @Test
    void validateBeforeSavingAndRecoverFromInvalidTypes(@TempDir Path temp) throws Exception {
        Path file = temp.resolve("nrlmod.json");
        Files.writeString(file, "{\"audio.auto_connect\":\"false\",\"device.password\":23,"
                + "\"server.udp_port\":3.5,\"audio.input_gain\":100}");
        NRLConfig.load(file);
        assertFalse(NRLConfig.AUDIO_AUTO_CONNECT.get());
        assertEquals("", NRLConfig.DEVICE_PASSWORD.get());
        assertEquals(60050, NRLConfig.SERVER_UDP_PORT.get());
        assertEquals(5.0, NRLConfig.AUDIO_INPUT_GAIN.get());

        String before = Files.readString(file);
        ConnectionProfile bad = new ConnectionProfile("bad host", "1", "CALL", "0", "0", "");
        assertThrows(IllegalArgumentException.class, () -> NRLConfig.saveConnection(bad));
        assertEquals(before, Files.readString(file));
        ConnectionProfile valid = new ConnectionProfile(" ::1 ", "65535", "n0call", "255", "16777215", "with space");
        assertTrue(NRLConfig.saveConnection(valid));
        NRLConfig.load(file);
        assertEquals("N0CALL", ConnectionProfile.current().callSign);
        assertEquals("::1", ConnectionProfile.current().host);
        assertEquals("with space", ConnectionProfile.current().password);
        NRLConfig.load(null);
        assertFalse(NRLConfig.saveConnection(valid));
        NRLConfig.load(null);
    }

    @Test
    void allWireFieldBounds() {
        assertEquals("error.port", new ConnectionProfile("h", "0", "X", "1", "0", "").error());
        assertEquals("error.port", new ConnectionProfile("h", "65536", "X", "1", "0", "").error());
        assertEquals("error.callsign", new ConnectionProfile("h", "1", "abcdefg", "1", "0", "").error());
        assertEquals("error.ssid", new ConnectionProfile("h", "1", "X", "256", "0", "").error());
        assertEquals("error.dmr", new ConnectionProfile("h", "1", "X", "1", "16777216", "").error());
        assertEquals("error.password", new ConnectionProfile("h", "1", "X", "1", "1", "123456789012").error());
        assertEquals("error.password", new ConnectionProfile("h", "1", "X", "1", "1", "密码").error());
    }
}
