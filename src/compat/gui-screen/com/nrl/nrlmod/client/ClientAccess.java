package com.nrl.nrlmod.client;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

final class ClientAccess {
    static Screen screen(Minecraft mc) { return mc.gui.screen(); }
    static boolean hidden(Minecraft mc) { return mc.gui.hud.isHidden(); }
    static void open(Minecraft mc) { mc.gui.setScreen(new NRLSettingsScreen()); }

    static void overlay(Minecraft mc, String message) {
        mc.player.sendOverlayMessage(GameText.of(message));
    }
}
