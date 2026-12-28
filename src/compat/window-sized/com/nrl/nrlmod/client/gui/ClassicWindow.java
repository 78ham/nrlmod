package com.nrl.nrlmod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Window;

final class ClassicWindow {
    static Window scaled(Minecraft mc) { return new Window(mc, mc.width, mc.height); }
}
