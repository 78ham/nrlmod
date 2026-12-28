package com.nrl.nrlmod.client.gui;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;

public final class NRLSettingsScreen extends InputScreen {
    private static GameCanvas canvas(PoseStack pose) {
        return new GameCanvas((x, y, r, b, color) -> GuiComponent.fill(pose, x, y, r, b, color),
                (font, text, x, y, color) -> font.draw(pose, text, x, y, color));
    }

    @Override
    public void render(PoseStack pose, int mx, int my, float delta) {
        draw(canvas(pose), mx, my, box -> box.render(pose, mx, my, delta));
    }

    public static void hud(PoseStack pose) {
        Window window = Minecraft.getInstance().getWindow();
        canvas(pose).hud(window.getGuiScaledWidth(), window.getGuiScaledHeight());
    }
}
