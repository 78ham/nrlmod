package com.nrl.nrlmod.client;

import net.minecraft.client.Minecraft;

final class Events {
    static void register() {
        // 1.14–1.16 的事件由三个客户端 Mixin 接入。
    }

    static void chat(Minecraft mc, String text) {
        mc.gui.getChat().addMessage(GameText.of(text));
    }
}
