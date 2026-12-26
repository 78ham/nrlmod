package com.nrl.nrlmod.client;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.resource.language.I18n;
import org.lwjgl.glfw.GLFW;

public final class Bindings {
    public static final KeyBinding PTT = create("ptt", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyBinding PANEL = create("open_settings", GLFW.GLFW_KEY_N);
    public static final KeyBinding MUTE = create("toggle_mute", GLFW.GLFW_KEY_M);

    private static KeyBinding create(String key, int code) {
        return new KeyBinding("key.nrlmod." + key, code, "key.categories.nrlmod.radio");
    }

    static void register() { /* 通过客户端 Mixin 注册。 */ }

    public static void tick(MinecraftClient mc) {
        NRLClient.tick(mc.player != null, mc.isWindowFocused(), mc.currentScreen,
                PTT.isPressed(), PANEL.wasPressed(), MUTE.wasPressed());
    }

    static void open() { MinecraftClient.getInstance().openScreen(new NRLSettingsScreen()); }
    static void chat(String text) { NRLSettingsScreen.chat(text); }

    static void overlay(String key) {
        MinecraftClient.getInstance().inGameHud.setOverlayMessage("[NRL] " + I18n.translate("nrlmod." + key), false);
    }
}
