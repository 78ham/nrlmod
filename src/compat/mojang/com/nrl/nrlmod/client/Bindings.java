package com.nrl.nrlmod.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public final class Bindings {
    public static final KeyMapping PTT = RadioKeys.create("ptt", RadioKeys.ALT);
    public static final KeyMapping PANEL = RadioKeys.create("open_settings", RadioKeys.N);
    public static final KeyMapping MUTE = RadioKeys.create("toggle_mute", RadioKeys.M);

    static void register() { Events.register(); }

    public static void tick(Minecraft mc) {
        NRLClient.tick(mc.player != null, mc.isWindowActive(), ClientAccess.screen(mc),
                PTT.isDown(), PANEL.consumeClick(), MUTE.consumeClick());
    }

    public static boolean showHud(Minecraft mc) {
        return mc.player != null && !ClientAccess.hidden(mc) && ClientAccess.screen(mc) == null;
    }

    static void open() { ClientAccess.open(Minecraft.getInstance()); }

    static void chat(String line) { Events.chat(Minecraft.getInstance(), line); }

    static void overlay(String key) {
        ClientAccess.overlay(Minecraft.getInstance(), "[NRL] " + I18n.get("nrlmod." + key));
    }
}
