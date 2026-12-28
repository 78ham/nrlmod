package com.nrl.nrlmod.client.gui;

import net.minecraft.client.gui.GuiGraphics;

public final class NRLSettingsScreen extends InputScreen {
    private static GameCanvas canvas(GuiGraphics graphics) {
        return new GameCanvas(graphics::fill,
                (font, text, x, y, color) -> graphics.drawString(font, text, x, y, color, false));
    }

    @Override
    public void render(GuiGraphics graphics, int mx, int my, float delta) {
        draw(canvas(graphics), mx, my, box -> box.render(graphics, mx, my, delta));
    }

    public static void hud(GuiGraphics graphics) {
        canvas(graphics).hud(graphics.guiWidth(), graphics.guiHeight());
    }
}
