package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLRadioManager;
import com.nrl.nrlmod.config.NRLConfig;

import static com.nrl.nrlmod.client.gui.RadioStyle.*;

/** 按真实窗口边界限制四角 HUD，收发标识和频道名各自保留空间。 */
public final class NRLHUDOverlay {
    private NRLHUDOverlay() {}

    public static void render(RadioCanvas c, int width, int height, NRLRadioManager radio) {
        if (!NRLConfig.HUD_ENABLED.get() || radio.getState() == NRLRadioManager.ConnectionState.DISCONNECTED
                || width < 120 || height < 56) return;
        int w = Math.min(width, 176), h = 54;
        int corner = Math.max(0, Math.min(3, NRLConfig.HUD_CORNER.get()));
        int dx = Math.max(0, Math.min(width - w, NRLConfig.HUD_X.get()));
        int dy = Math.max(0, Math.min(height - h, NRLConfig.HUD_Y.get()));
        int x = (corner & 1) == 0 ? dx : width - w - dx;
        int y = (corner & 2) == 0 ? dy : height - h - dy;
        if (y < 34 && x + w > width - 160 && height >= h + 34) {
            if (corner == 0 && width - 164 - x >= 120) w = width - 164 - x;
            else y = 34;
        }

        // 为快捷栏、生命值、饥饿值和副手物品留出空间。宽屏的两侧仍可贴底显示。
        int center = width / 2;
        if (height >= h + 34 + 64 && x < center + 122 && x + w > center - 122) {
            y = Math.min(y, height - 64 - h);
        }

        // 小窗中上下空间都可能不足。只在即将遮挡准星时，收窄面板并贴向所选一侧。
        int midY = height / 2;
        if (width >= 256 && x < center + 8 && x + w > center - 8 && y < midY + 8 && y + h > midY - 8) {
            int margin = Math.min(dx, center - 8 - 120);
            w = Math.min(w, center - 8 - margin);
            x = (corner & 1) == 0 ? margin : width - w - margin;
            if (height >= h + 34 + 64) y = Math.max(34, Math.min(y, height - 64 - h));
        }

        c.box(x, y, w, h, 0xE6101622);
        c.box(x, y, 2, h, modeColor(radio));
        String state = c.translate(connection(radio));
        String mode = c.translate(mode(radio));
        int chipWidth = c.measure(mode) + 10;
        c.label(state + "  " + radio.getCurrentServerName(), x + 7, y + 5,
                w - chipWidth - 16, radio.isOnline() ? GREEN : GOLD);
        chip(c, mode, x + w - 4, y + 2, modeColor(radio));
        c.label(channel(c, radio.getGroup()), x + 7, y + 18, w - 12, TEXT);
        String speaker = radio.getCurrentSpeaker();
        String key = radio.getStatusKey();
        String line = radio.getIdentity();
        int color = SUBTLE;
        if (!radio.isPTTActive() && !speaker.isEmpty()) {
            line = c.translate("hud.speaker") + " " + speaker;
            color = GOLD;
        } else if (key.startsWith("error.") || radio.getPendingGroup() >= 0) {
            line = c.translate(key);
            color = key.startsWith("error.") ? RED : GOLD;
        }
        c.label(line, x + 7, y + 30, w - 12, color);
        String stats = c.translate("stats.devices") + " " + radio.getOnlineCount() + "   RX "
                + radio.getPacketsReceived() + "   TX " + radio.getPacketsSent();
        c.label(stats, x + 7, y + 42, w - 12, SUBTLE);
    }
}
