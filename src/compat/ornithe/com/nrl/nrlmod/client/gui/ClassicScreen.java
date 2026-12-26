package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLClient;
import com.nrl.nrlmod.client.NRLRadioManager;
import net.minecraft.client.gui.screen.Screen;

abstract class ClassicScreen extends Screen {
    protected final RadioPanel panel = new RadioPanel(NRLRadioManager.getInstance(), () -> minecraft.openScreen(null));
    protected final ClassicEditor editor = new ClassicEditor();
    protected int mx, my;

    @Override
    public void render(int x, int y, float delta) {
        mx = x;
        my = y;
        ClassicCanvas canvas = new ClassicCanvas(textRenderer);
        panel.draw(canvas, width, height, x, y, minecraft.player != null);
        editor.focus(panel.focused());
        for (RadioPanel.Control item : panel.controls()) {
            if (item.input != null) editor.draw(canvas, item);
        }
    }

    public boolean editing() { return panel.editing(); }

    protected boolean click(double x, double y, int button) {
        if (button != 0) return false;
        boolean result = panel.click(x, y);
        editor.click(panel.focused(), new ClassicCanvas(textRenderer), (int) x);
        return result;
    }

    @Override public void tick() { panel.tick(); }
    @Override public void removed() {
        NRLClient.panelPTT(false);
        super.removed();
    }

    // 1.3.1 改名，只覆写该游戏版本所用的方法。
    public boolean isPauseScreen() { return false; }
    public boolean shouldPauseGame() { return false; }
}
