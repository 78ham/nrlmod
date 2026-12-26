package com.nrl.nrlmod.client.gui;

import net.minecraft.client.gui.GuiComponent;

public final class NRLSettingsScreen extends InputScreen {
    private static final GameCanvas CANVAS = new GameCanvas(GuiComponent::fill,
            (font, text, x, y, color) -> font.draw(text, x, y, color));

    @Override
    public void render(int mx, int my, float delta) {
        draw(CANVAS, mx, my, box -> box.render(mx, my, delta));
    }

    public static void hud(int w, int h) { CANVAS.hud(w, h); }
}
