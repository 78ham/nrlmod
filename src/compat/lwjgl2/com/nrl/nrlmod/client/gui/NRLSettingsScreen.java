package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLRadioManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Window;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

public final class NRLSettingsScreen extends ClassicScreen {
    public static void hud(Minecraft mc) {
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        Window window = ClassicWindow.scaled(mc);
        NRLHUDOverlay.render(new ClassicCanvas(mc.textRenderer), window.getWidth(), window.getHeight(),
                NRLRadioManager.getInstance());
    }

    @Override public void init() { Keyboard.enableRepeatEvents(true); }

    @Override public void removed() {
        Keyboard.enableRepeatEvents(false);
        super.removed();
    }

    @Override public void mouseClicked(int x, int y, int button) { click(x, y, button); }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int delta = Mouse.getEventDWheel();
        if (delta != 0) panel.wheel(mx, my, delta);
    }

    @Override
    public void keyPressed(char character, int code) {
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        boolean ctrl = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)
                || Keyboard.isKeyDown(Keyboard.KEY_LMETA) || Keyboard.isKeyDown(Keyboard.KEY_RMETA);
        if (panel.key(key(code), shift)) {
            editor.focus(panel.focused());
            return;
        }
        if (!editing()) return;
        if (ctrl && code == Keyboard.KEY_A) editor.selectAll();
        else if (ctrl && code == Keyboard.KEY_V) editor.insert(getClipboard());
        else if (ctrl && (code == Keyboard.KEY_C || code == Keyboard.KEY_X)) {
            String selection = editor.selection();
            if (!selection.isEmpty()) {
                try {
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(selection), null);
                    if (code == Keyboard.KEY_X) editor.insert("");
                } catch (IllegalStateException | java.awt.HeadlessException | SecurityException ignored) {
                    // 剪贴板暂不可用，保留选区。
                }
            }
        } else if (code == Keyboard.KEY_LEFT) editor.move(-1, shift);
        else if (code == Keyboard.KEY_RIGHT) editor.move(1, shift);
        else if (code == Keyboard.KEY_HOME) editor.move(-2, shift);
        else if (code == Keyboard.KEY_END) editor.move(2, shift);
        else if (code == Keyboard.KEY_BACK) editor.delete(-1);
        else if (code == Keyboard.KEY_DELETE) editor.delete(1);
        else if (!ctrl && character >= 32 && character != 127) editor.insert(String.valueOf(character));
    }

    private static RadioPanel.Key key(int code) {
        switch (code) {
            case Keyboard.KEY_ESCAPE: return RadioPanel.Key.ESCAPE;
            case Keyboard.KEY_TAB: return RadioPanel.Key.TAB;
            case Keyboard.KEY_UP: return RadioPanel.Key.UP;
            case Keyboard.KEY_DOWN: return RadioPanel.Key.DOWN;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER: return RadioPanel.Key.ENTER;
            case Keyboard.KEY_SPACE: return RadioPanel.Key.SPACE;
            case Keyboard.KEY_PRIOR: return RadioPanel.Key.PREVIOUS;
            case Keyboard.KEY_NEXT: return RadioPanel.Key.NEXT;
            default: return RadioPanel.Key.OTHER;
        }
    }
}
