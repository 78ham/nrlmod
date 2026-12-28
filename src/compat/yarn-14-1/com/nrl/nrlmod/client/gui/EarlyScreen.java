package com.nrl.nrlmod.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.network.chat.TextComponent;

abstract class EarlyScreen extends Screen {
    EarlyScreen() { super(new TextComponent("NRL Radio")); }

    public static void chat(String text) {
        MinecraftClient.getInstance().inGameHud.getChatHud().addMessage(new TextComponent(text));
    }
}
