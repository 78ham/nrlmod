package com.nrl.nrlmod.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;

public final class GameText {
    public static Component of(String text) { return new TextComponent(text); }
}
