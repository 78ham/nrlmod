package com.nrl.nrlmod.client;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.KeyBinding;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Ornithe / Calamus Gen 2。早期游戏只提供原始键盘事件和语言代码。 */
public final class Bindings {
    public static final KeyBinding PTT = ClassicKeys.create("NRL PTT", ClassicKeys.ALT);
    public static final KeyBinding PANEL = ClassicKeys.create("NRL Radio", ClassicKeys.N);
    public static final KeyBinding MUTE = ClassicKeys.create("NRL Mute", ClassicKeys.M);
    private static final Map<String, String> LABELS = new HashMap<>();
    private static Minecraft instance;
    private static String language = "";

    static void register() { /* 事件在客户端 Mixin 中接入。 */ }

    public static void tick(Minecraft mc) {
        instance = mc;
        String selected = ClassicLocale.language(mc);
        if (!language.equals(selected)) {
            language = selected;
            LABELS.clear();
            LegacyLanguages.append(LABELS, selected.toLowerCase(Locale.ROOT));
        }
        boolean down = ClassicKeys.ptt();
        if (ClassicKeys.POLL_SCREEN && mc.screen instanceof NRLSettingsScreen) {
            NRLClient.panelPTT(down && !((NRLSettingsScreen) mc.screen).editing());
        }
        NRLClient.tick(mc.player != null, ClassicKeys.focused(mc), mc.screen, down, PANEL.consumeClick(), MUTE.consumeClick());
    }

    public static String translate(String key) { return LABELS.getOrDefault("nrlmod." + key, key); }
    static void open() { instance.openScreen(new NRLSettingsScreen()); }
    static void chat(String line) { ClassicChat.show(instance, line); }
    static void overlay(String key) { chat("[NRL] " + translate(key)); }
}
