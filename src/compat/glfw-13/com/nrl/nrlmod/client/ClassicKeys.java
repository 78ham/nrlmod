package com.nrl.nrlmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.options.KeyBinding;
import org.lwjgl.glfw.GLFW;

final class ClassicKeys {
    static final boolean POLL_SCREEN = false;
    static final int ALT = GLFW.GLFW_KEY_LEFT_ALT;
    static final int N = GLFW.GLFW_KEY_N;
    static final int M = GLFW.GLFW_KEY_M;
    static KeyBinding create(String name, int code) { return new KeyBinding(name, code, "key.categories.misc"); }
    static boolean focused(Minecraft mc) { return GLFW.glfwGetWindowAttrib(mc.window.getWindow(), GLFW.GLFW_FOCUSED) != 0; }
    static boolean ptt() { return Bindings.PTT.isPressed(); }
}
