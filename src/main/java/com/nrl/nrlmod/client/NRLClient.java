package com.nrl.nrlmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.nrl.nrlmod.NRLMod;
import com.nrl.nrlmod.client.gui.NRLHUDOverlay;
import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import com.nrl.nrlmod.config.NRLConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class NRLClient implements ClientModInitializer {

    public static final KeyMapping.Category KEY_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(NRLMod.MOD_ID, "radio"));

    public static final KeyMapping KEY_PTT = new KeyMapping(
            "key.nrlmod.ptt",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_ALT,
            KEY_CATEGORY);

    public static final KeyMapping KEY_OPEN_SETTINGS = new KeyMapping(
            "key.nrlmod.open_settings",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            KEY_CATEGORY);

    public static final KeyMapping KEY_TOGGLE_MUTE = new KeyMapping(
            "key.nrlmod.toggle_mute",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            KEY_CATEGORY);

    @Override
    public void onInitializeClient() {
        NRLConfig.load();

        KeyMappingHelper.registerKeyMapping(KEY_PTT);
        KeyMappingHelper.registerKeyMapping(KEY_OPEN_SETTINGS);
        KeyMappingHelper.registerKeyMapping(KEY_TOGGLE_MUTE);

        ClientTickEvents.END_CLIENT_TICK.register(NRLClient::onClientTick);

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(NRLMod.MOD_ID, "hud_overlay"),
                (extractor, deltaTracker) -> {
                    if (NRLConfig.HUD_ENABLED.get()) {
                        NRLHUDOverlay.render(extractor);
                    }
                });

        if (NRLConfig.AUDIO_AUTO_CONNECT.get()) {
            NRLRadioManager.getInstance().connect()
                    .thenRun(() -> NRLMod.LOGGER.info("[NRL] Auto-connect completed"));
        }

        NRLMod.LOGGER.info("[NRL] Client initialized (developed by 78han Team / 78han团队研发), key bindings registered: PTT={}, Settings={}, Mute={}",
                KEY_PTT.saveString(), KEY_OPEN_SETTINGS.saveString(), KEY_TOGGLE_MUTE.saveString());
    }

    private static void onClientTick(Minecraft mc) {
        if (mc.player == null) return;

        NRLRadioManager radio = NRLRadioManager.getInstance();

        boolean pttDown = KEY_PTT.isDown();
        if (pttDown) {
            if (!radio.isPTTActive()) {
                radio.startPTT();
            }
        } else if (radio.isPTTActive()) {
            radio.stopPTT();
        }

        if (KEY_OPEN_SETTINGS.consumeClick()) {
            mc.gui.setScreen(new NRLSettingsScreen());
        }

        if (KEY_TOGGLE_MUTE.consumeClick()) {
            radio.toggleMute();
            mc.player.sendOverlayMessage(Component.literal(
                    radio.isMuted() ? "[NRL] Muting ON" : "[NRL] Muting OFF"));
        }
    }
}