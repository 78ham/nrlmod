package com.nrl.nrlmod.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class NRLSettingsScreen extends TextInputScreen {
    private static GameCanvas canvas(GuiGraphicsExtractor graphics) {
        return new GameCanvas(graphics::fill,
                (font, text, x, y, color) -> graphics.text(font, text, x, y, color, false));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        draw(canvas(graphics), mx, my, box -> box.extractRenderState(graphics, mx, my, delta));
    }

    public static void hud(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        canvas(graphics).hud(graphics.guiWidth(), graphics.guiHeight());
    }
}
