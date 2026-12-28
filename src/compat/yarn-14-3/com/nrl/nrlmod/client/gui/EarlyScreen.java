package com.nrl.nrlmod.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.LiteralText;

abstract class EarlyScreen extends Screen {
    EarlyScreen() { super(new LiteralText("NRL Radio")); }

    public static void chat(String text) {
        MinecraftClient.getInstance().inGameHud.getChatHud().addMessage(new LiteralText(text));
    }
}
