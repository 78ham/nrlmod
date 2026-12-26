package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.Bindings;
import com.nrl.nrlmod.client.NRLClient;
import org.lwjgl.glfw.GLFW;

abstract class InputScreen extends GameScreen {
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!panel.editing() && KeyMatch.test(key, scanCode)) {
            NRLClient.panelPTT(true);
            return true;
        }
        if (panel.key(GlfwKeys.translate(key), (modifiers & GLFW.GLFW_MOD_SHIFT) != 0)) {
            syncFocus();
            return true;
        }
        return editing != null ? editing.keyPressed(key, scanCode, modifiers) : super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (!KeyMatch.test(key, scanCode)) return super.keyReleased(key, scanCode, modifiers);
        NRLClient.panelPTT(false);
        return true;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return editing != null && editing.charTyped(character, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (panel.editing() || !Bindings.PTT.matchesMouse(button)) return false;
            NRLClient.panelPTT(true);
            return true;
        }
        boolean handled = panel.click(x, y);
        syncFocus();
        if (editing != null && editing.isMouseOver(x, y)) editing.mouseClicked(x, y, button);
        return handled;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (Bindings.PTT.matchesMouse(button)) NRLClient.panelPTT(false);
        return editing != null && editing.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return editing != null && editing.mouseDragged(x, y, button, dx, dy);
    }

    // 1.20.2 为滚轮增加了水平参数；仅匹配当前游戏签名的方法会被重映射。
    public boolean mouseScrolled(double x, double y, double vertical) {
        return panel.wheel(x, y, vertical);
    }

    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return panel.wheel(x, y, vertical);
    }
}
