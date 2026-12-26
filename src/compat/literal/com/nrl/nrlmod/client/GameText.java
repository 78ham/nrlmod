package com.nrl.nrlmod.client;

import net.minecraft.network.chat.Component;

public final class GameText {
    public static Component of(String text) { return Component.literal(text); }
}
