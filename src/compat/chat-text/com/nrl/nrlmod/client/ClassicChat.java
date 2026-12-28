package com.nrl.nrlmod.client;

import net.minecraft.client.Minecraft;

final class ClassicChat {
    static void show(Minecraft mc, String line) { mc.gui.getChat().addMessage(new net.minecraft.text.LiteralText(line)); }
}
