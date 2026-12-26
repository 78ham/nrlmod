package com.nrl.nrlmod.client;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;

final class Events {
    static void register() {
        KeyBindingHelper.registerKeyBinding(Bindings.PTT);
        KeyBindingHelper.registerKeyBinding(Bindings.PANEL);
        KeyBindingHelper.registerKeyBinding(Bindings.MUTE);
        ClientTickEvents.END_CLIENT_TICK.register(Bindings::tick);
        HudRenderCallback.EVENT.register((graphics, delta) -> NRLSettingsScreen.hud(graphics));
    }

    static void chat(Minecraft mc, String text) {
        mc.gui.getChat().addMessage(GameText.of(text));
    }
}
