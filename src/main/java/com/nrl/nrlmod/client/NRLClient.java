package com.nrl.nrlmod.client;

import com.nrl.nrlmod.NRLMod;
import com.nrl.nrlmod.client.NRLRadioManager.TextMessage;
import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import com.nrl.nrlmod.config.NRLConfig;
import net.fabricmc.api.ClientModInitializer;

/** 统一处理快捷键、世界退出和游戏线程通知。 */
public final class NRLClient implements ClientModInitializer {
    private static final NRLRadioManager RADIO = NRLRadioManager.getInstance();
    private static boolean panelPTT;
    private static boolean previouslyHeld;
    private static int ticks;

    @Override
    public void onInitializeClient() {
        NRLConfig.load();
        Bindings.register();
        if (NRLConfig.AUDIO_AUTO_CONNECT.get()) RADIO.connect();
        NRLMod.LOGGER.info("[NRL] Client initialized (78han Team)");
    }

    public static void panelPTT(boolean held) {
        panelPTT = held;
        if (!held && RADIO.isPTTRequested()) RADIO.stopPTT();
    }

    public static void tick(boolean inWorld, boolean focused, Object screen, boolean ptt, boolean open, boolean mute) {
        if (++ticks >= 20) {
            ticks = 0;
            RADIO.tick();
        }
        if (!inWorld || !focused || !(screen instanceof NRLSettingsScreen)
                || ((NRLSettingsScreen) screen).editing()) panelPTT = false;
        boolean held = inWorld && focused && (screen == null ? ptt : panelPTT);
        if (held && !previouslyHeld) RADIO.startPTT();
        if (!held && RADIO.isPTTRequested()) RADIO.stopPTT();
        previouslyHeld = held;

        if (!inWorld) return;
        TextMessage message;
        while ((message = RADIO.pollChat()) != null) {
            Bindings.chat("[NRL] " + message.sender + ": " + message.content);
        }
        if (!focused || screen != null) return;
        if (open) Bindings.open();
        if (mute && RADIO.isConnected()) {
            RADIO.toggleMute();
            Bindings.overlay(RADIO.isMuted() ? "status.muted" : "status.listening");
        }
    }
}
