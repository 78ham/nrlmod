package com.nrl.nrlmod.client;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;

final class Events {
    static void register() {
        KeyMappingHelper.registerKeyMapping(Bindings.PTT);
        KeyMappingHelper.registerKeyMapping(Bindings.PANEL);
        KeyMappingHelper.registerKeyMapping(Bindings.MUTE);
        ClientTickEvents.END_CLIENT_TICK.register(Bindings::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nrlmod", "hud_overlay"),
                NRLSettingsScreen::hud);
    }

    static void chat(Minecraft mc, String text) {
        mc.player.sendSystemMessage(GameText.of(text));
    }
}
