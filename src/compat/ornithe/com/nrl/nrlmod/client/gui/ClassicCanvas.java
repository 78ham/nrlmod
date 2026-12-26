package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.Bindings;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.render.TextRenderer;

/** 早期的 fill 是 protected 实例方法，后续版本则为静态方法。 */
final class ClassicCanvas implements RadioCanvas {
    private final TextRenderer font;
    private final Rectangles rectangles = new Rectangles();

    private static final class Rectangles extends GuiElement {
        void drawRect(int x, int y, int r, int b, int argb) { fill(x, y, r, b, argb); }
    }

    ClassicCanvas(TextRenderer font) { this.font = font; }
    @Override public int measure(String text) { return ClassicFont.width(font, text); }
    @Override public void text(String text, int x, int y, int argb) { ClassicFont.draw(font, text, x, y, argb); }
    @Override public void fill(int x, int y, int r, int b, int argb) { rectangles.drawRect(x, y, r, b, argb); }
    @Override public String translate(String key) { return Bindings.translate(key); }
}
