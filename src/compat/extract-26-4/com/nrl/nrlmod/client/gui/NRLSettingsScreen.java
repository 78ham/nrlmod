package com.nrl.nrlmod.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class NRLSettingsScreen extends TextInputScreen {
    private static GameCanvas canvas(GuiGraphicsExtractor graphics) {
        return new GameCanvas(graphics::fill,
                (font, text, x, y, color) -> graphics.text(font, text, x, y, color, false));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        draw(canvas(graphics), graphics.mouseX(), graphics.mouseY(), box -> box.extractRenderState(graphics));
    }

    public static void hud(GuiGraphicsExtractor graphics) {
        canvas(graphics).hud(graphics.guiWidth(), graphics.guiHeight());
    }
}
