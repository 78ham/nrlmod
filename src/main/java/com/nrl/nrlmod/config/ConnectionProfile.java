package com.nrl.nrlmod.config;

import java.util.Locale;

/** 一次连接所用的不可变参数。表单中的非法值只用于提示，不回写配置。 */
public final class ConnectionProfile {
    public final String host, port, callSign, ssid, dmrId, password;

    public ConnectionProfile(String host, String port, String callSign, String ssid, String dmrId, String password) {
        this.host = host.trim();
        this.port = port.trim();
        this.callSign = callSign.trim().toUpperCase(Locale.ROOT);
        this.ssid = ssid.trim();
        this.dmrId = dmrId.trim();
        this.password = password;
    }

    public static ConnectionProfile current() {
        synchronized (NRLConfig.class) {
            return new ConnectionProfile(NRLConfig.SERVER_HOST.get(), NRLConfig.SERVER_UDP_PORT.get().toString(),
                    NRLConfig.DEVICE_CALLSIGN.get(), NRLConfig.DEVICE_SSID.get().toString(),
                    NRLConfig.DEVICE_DMRID.get(), NRLConfig.DEVICE_PASSWORD.get());
        }
    }

    /** 按 NRL21 的字段字节数和无符号整数范围校验，返回本地化键。 */
    public String error() {
        if (host.isEmpty() || host.length() > 253 || host.matches(".*[\\s/?#@].*")) return "error.host";
        if (!inRange(port, 1, 65535)) return "error.port";
        if (!callSign.matches("[A-Z0-9/]{1,6}")) return "error.callsign";
        if (!inRange(ssid, 0, 255)) return "error.ssid";
        if (!inRange(dmrId, 0, 0xFFFFFF)) return "error.dmr";
        if (!password.matches("[ -~]{0,11}")) return "error.password";
        return null;
    }

    public static boolean inRange(String value, int min, int max) {
        if (value == null || !value.matches("[0-9]{1,10}")) return false;
        long n = Long.parseLong(value);
        return n >= min && n <= max;
    }
}
