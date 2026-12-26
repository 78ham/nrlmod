package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.Bindings;
import com.nrl.nrlmod.client.NRLClient;
import com.nrl.nrlmod.client.NRLRadioManager;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class NRLSettingsScreen extends ClassicScreen {
    public static void hud(Minecraft mc) {
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        NRLHUDOverlay.render(new ClassicCanvas(mc.textRenderer), mc.window.getGuiScaledWidth(),
                mc.window.getGuiScaledHeight(), NRLRadioManager.getInstance());
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0 && !editing() && Bindings.PTT.matchesMouse(button)) {
            NRLClient.panelPTT(true);
            return true;
        }
        return click(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (!Bindings.PTT.matchesMouse(button)) return false;
        NRLClient.panelPTT(false);
        return true;
    }

    @Override public boolean mouseScrolled(double delta) { return panel.wheel(mx, my, delta); }

    @Override
    public boolean keyPressed(int code, int scanCode, int modifiers) {
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        boolean ctrl = (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
        if (!editing() && Bindings.PTT.matches(code, scanCode)) {
            NRLClient.panelPTT(true);
            return true;
        }
        if (panel.key(GlfwKeys.translate(code), shift)) {
            editor.focus(panel.focused());
            return true;
        }
        if (!editing()) return false;
        if (ctrl && code == GLFW.GLFW_KEY_A) editor.selectAll();
        else if (ctrl && code == GLFW.GLFW_KEY_V) editor.insert(GLFW.glfwGetClipboardString(minecraft.window.getWindow()));
        else if (ctrl && (code == GLFW.GLFW_KEY_X || code == GLFW.GLFW_KEY_C)) {
            String selection = editor.selection();
            if (!selection.isEmpty()) {
                GLFW.glfwSetClipboardString(minecraft.window.getWindow(), selection);
                if (code == GLFW.GLFW_KEY_X) editor.insert("");
            }
        } else if (code == GLFW.GLFW_KEY_LEFT) editor.move(-1, shift);
        else if (code == GLFW.GLFW_KEY_RIGHT) editor.move(1, shift);
        else if (code == GLFW.GLFW_KEY_HOME) editor.move(-2, shift);
        else if (code == GLFW.GLFW_KEY_END) editor.move(2, shift);
        else if (code == GLFW.GLFW_KEY_BACKSPACE) editor.delete(-1);
        else if (code == GLFW.GLFW_KEY_DELETE) editor.delete(1);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (!Bindings.PTT.matches(key, scan)) return false;
        NRLClient.panelPTT(false);
        return true;
    }

    @Override
    public boolean charTyped(char ch, int modifiers) {
        if (!editing()) return false;
        editor.insert(String.valueOf(ch));
        return true;
    }
}
