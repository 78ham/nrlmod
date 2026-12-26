package com.nrl.nrlmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.options.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

final class ClassicKeys {
    static final boolean POLL_SCREEN = true;
    static final int ALT = Keyboard.KEY_LMENU;
    static final int N = Keyboard.KEY_N;
    static final int M = Keyboard.KEY_M;

    static KeyBinding create(String name, int code) { return new KeyBinding(name, code, "key.categories.misc"); }
    static boolean focused(Minecraft mc) { return Display.isActive(); }

    static boolean ptt() {
        int code = Bindings.PTT.getKeyCode();
        if (code < 0) return code >= -100 && code + 100 < Mouse.getButtonCount() && Mouse.isButtonDown(code + 100);
        return code > 0 && code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }
}
