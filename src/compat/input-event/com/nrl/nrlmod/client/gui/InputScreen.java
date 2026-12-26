package com.nrl.nrlmod.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.nrl.nrlmod.client.Bindings;
import com.nrl.nrlmod.client.NRLClient;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** 1.21.9 起使用事件对象。键值来自当前游戏，兼容 GLFW 和 SDL。 */
abstract class InputScreen extends GameScreen {
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!panel.editing() && Bindings.PTT.matches(event)) {
            NRLClient.panelPTT(true);
            return true;
        }
        RadioPanel.Key key;
        switch (event.key()) {
            case InputConstants.KEY_ESCAPE: key = RadioPanel.Key.ESCAPE; break;
            case InputConstants.KEY_TAB: key = RadioPanel.Key.TAB; break;
            case InputConstants.KEY_UP: key = RadioPanel.Key.UP; break;
            case InputConstants.KEY_DOWN: key = RadioPanel.Key.DOWN; break;
            case InputConstants.KEY_RETURN:
            case InputConstants.KEY_NUMPADENTER: key = RadioPanel.Key.ENTER; break;
            case InputConstants.KEY_SPACE: key = RadioPanel.Key.SPACE; break;
            case InputConstants.KEY_PAGEUP: key = RadioPanel.Key.PREVIOUS; break;
            case InputConstants.KEY_PAGEDOWN: key = RadioPanel.Key.NEXT; break;
            default: key = RadioPanel.Key.OTHER;
        }
        if (panel.key(key, event.hasShiftDown())) {
            syncFocus();
            return true;
        }
        return editing != null ? editing.keyPressed(event) : super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!Bindings.PTT.matches(event)) return super.keyReleased(event);
        NRLClient.panelPTT(false);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return editing != null && editing.charTyped(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            if (panel.editing() || !Bindings.PTT.matchesMouse(event)) return false;
            NRLClient.panelPTT(true);
            return true;
        }
        boolean handled = panel.click(event.x(), event.y());
        syncFocus();
        if (editing != null && editing.isMouseOver(event.x(), event.y())) editing.mouseClicked(event, doubleClick);
        return handled;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (Bindings.PTT.matchesMouse(event)) NRLClient.panelPTT(false);
        return editing != null && editing.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return editing != null && editing.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return panel.wheel(x, y, vertical);
    }
}
