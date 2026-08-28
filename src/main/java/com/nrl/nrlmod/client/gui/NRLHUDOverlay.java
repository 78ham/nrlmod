package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLRadioManager;
import com.nrl.nrlmod.config.NRLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * NRL HUD 覆盖层。
 * <p>
 * 在游戏画面上显示连接状态、PTT 状态、说话者、群组等信息。
 */
public class NRLHUDOverlay {

    private static final Minecraft MC = Minecraft.getInstance();

    public static void render(GuiGraphicsExtractor gg) {
        if (MC.player == null) return;

        NRLRadioManager radio = NRLRadioManager.getInstance();

        // 未连接时不显示任何 HUD 内容
        if (radio.getState() == NRLRadioManager.ConnectionState.DISCONNECTED) {
            return;
        }

        int x = NRLConfig.HUD_X.get();
        int y = NRLConfig.HUD_Y.get();
        Font font = MC.font;

        // 计算面板高度
        int lines = 6; // 基础行数 (增加服务器行)
        int lineHeight = font.lineHeight + 2;
        int panelWidth = 200;
        int panelHeight = lines * lineHeight + 8;

        // 绘制半透明背景
        gg.fill(x, y, x + panelWidth, y + panelHeight, 0x80000000);

        // 第1行: 连接状态 + 服务器名
        String statusIcon = radio.isOnline() ? "\u25CF" : "\u25CB"; // 绿圆/灰圆
        int statusColor = radio.isOnline() ? 0xFF00FF00 : 0xFFFF6600;
        String serverName = radio.getCurrentServerName().isEmpty() ? NRLConfig.SERVER_HOST.get() : radio.getCurrentServerName();
        String statusLine = statusIcon + " " + serverName;
        drawText(gg, font, statusLine, x + 5, y + 4, statusColor);

        // 第2行: 状态消息
        drawText(gg, font, radio.getStatusMessage(), x + 5, y + 4 + lineHeight, 0xFFCCCCCC);

        // 第3行: PTT 状态
        String pttLine;
        int pttColor;
        if (radio.isPTTActive()) {
            pttLine = "[ 发射中 ] PTT ACTIVE";
            pttColor = 0xFFFF0000;
        } else if (radio.isMuted()) {
            pttLine = "[ 静音 ] 收听已关闭";
            pttColor = 0xFF666666;
        } else {
            pttLine = "[ 收听中 ]";
            pttColor = 0xFF00AA00;
        }
        drawText(gg, font, pttLine, x + 5, y + 4 + lineHeight * 2, pttColor);

        // 第4行: 当前说话者
        String speaker = radio.getCurrentSpeaker();
        String speakerLine;
        int speakerColor;
        if (!speaker.isEmpty()) {
            speakerLine = "\u266B " + speaker + "-" + radio.getCurrentSpeakerSsid();
            speakerColor = 0xFFFFFF00;
        } else {
            speakerLine = "  无通话";
            speakerColor = 0xFF888888;
        }
        drawText(gg, font, speakerLine, x + 5, y + 4 + lineHeight * 3, speakerColor);

        // 第5行: 群组
        String groupLine = "频道: " + radio.getCurrentGroupName() + " (ID:" + radio.getCurrentGroupId() + ")";
        drawText(gg, font, groupLine, x + 5, y + 4 + lineHeight * 4, 0xFFAAAAAA);

        // 第6行: 在线设备数
        int onlineCount = (int) radio.getOnlineDevices().values().stream()
                .filter(NRLRadioManager.OnlineDevice::isOnline).count();
        String onlineLine = "在线设备: " + onlineCount + " | 收发: " +
                radio.getPacketsReceived() + "/" + radio.getPacketsSent();
        drawText(gg, font, onlineLine, x + 5, y + 4 + lineHeight * 5, 0xFF888888);
    }

    private static void drawText(GuiGraphicsExtractor gg, Font font, String text, int x, int y, int color) {
        // 阴影效果
        gg.text(font, text, x + 1, y + 1, 0x40000000, false);
        gg.text(font, text, x, y, color, false);
    }
}
