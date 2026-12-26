package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLRadioManager;
import com.nrl.nrlmod.client.NRLRadioManager.ConnectionState;
import com.nrl.nrlmod.client.NRLRadioManager.GroupInfo;

/** 潮汐配色及面板、HUD 共用的状态显示。 */
final class RadioStyle {
    static final int SURFACE = 0xF5101622;
    static final int HEADER = 0xFF151D2A;
    static final int FIELD = 0xFF1B2433;
    static final int BUTTON = 0xFF304260;
    static final int HOVER = 0xFF40597D;
    static final int LINE = 0xFF3A485E;
    static final int OUTLINE = 0xFF667993;
    static final int INK = 0xFF061C20;
    static final int TEXT = 0xFFF1F5FD;
    static final int SUBTLE = 0xFFB4C2D5;
    static final int DISABLED = 0xFF8F9EB4;
    static final int ACCENT = 0xFF3DECD6;
    static final int SELECTED = 0xFF134143;
    static final int GREEN = 0xFF71EB96;
    static final int GOLD = 0xFFFFD180;
    static final int RED = 0xFFFF8A87;

    private RadioStyle() {}

    static String connection(NRLRadioManager radio) {
        if (radio.getState() == ConnectionState.DISCONNECTED) return "status.disconnected";
        if (radio.getState() == ConnectionState.CONNECTING) return "status.connecting";
        return radio.isOnline() ? "status.online" : "status.waiting";
    }

    static String mode(NRLRadioManager radio) {
        if (radio.isPTTActive()) return "status.transmit";
        if (!radio.isOnline()) return "status.standby";
        if (radio.isMuted()) return "status.muted";
        if (!radio.hasOutput()) return "status.no_output";
        return "status.listening";
    }

    static int modeColor(NRLRadioManager radio) {
        if (radio.isPTTActive()) return RED;
        if (!radio.isOnline()) return SUBTLE;
        return radio.isMuted() || !radio.hasOutput() ? GOLD : ACCENT;
    }

    static String channel(RadioCanvas c, GroupInfo group) {
        return group.id + " " + (group.id == 0 && group.name.isEmpty() ? c.translate("channel.lobby") : group.name);
    }

    static void chip(RadioCanvas c, String text, int right, int y, int color) {
        int w = c.measure(text) + 10;
        c.box(right - w, y, w, 14, color);
        c.text(text, right - w + 5, y + 3, INK);
    }
}
