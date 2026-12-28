package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.Bindings;
import com.nrl.nrlmod.client.NRLRadioManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;

/** 将按版本变化的两个绘图调用适配为同一套 GUI 坐标。 */
final class GameCanvas implements RadioCanvas {
    interface Fill { void draw(int x, int y, int right, int bottom, int color); }
    interface Text { void draw(Font font, String value, int x, int y, int color); }
    private final Font font = Minecraft.getInstance().font;
    private final Fill fill;
    private final Text text;

    GameCanvas(Fill fill, Text text) {
        this.fill = fill;
        this.text = text;
    }

    @Override public int measure(String value) { return font.width(value); }
    @Override public void text(String value, int x, int y, int color) { text.draw(font, value, x, y, color); }
    @Override public void fill(int x, int y, int right, int bottom, int color) { fill.draw(x, y, right, bottom, color); }
    @Override public String translate(String key) { return I18n.get("nrlmod." + key); }

    void hud(int width, int height) {
        if (Bindings.showHud(Minecraft.getInstance())) {
            NRLHUDOverlay.render(this, width, height, NRLRadioManager.getInstance());
        }
    }
}
