package com.nrl.nrlmod.client.gui;

import net.minecraft.client.render.TextRenderer;

final class ClassicFont {
    static int width(TextRenderer font, String value) { return font.getWidth(value); }
    static void draw(TextRenderer font, String value, int x, int y, int color) { font.draw(value, x, y, color); }
}
