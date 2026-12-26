package com.nrl.nrlmod.client;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

final class RadioKeys {
    static final int ALT = GLFW.GLFW_KEY_LEFT_ALT;
    static final int N = GLFW.GLFW_KEY_N;
    static final int M = GLFW.GLFW_KEY_M;
    private static final String CATEGORY = "key.categories.nrlmod.radio";

    static KeyMapping create(String name, int key) {
        return new KeyMapping("key.nrlmod." + name, key, CATEGORY);
    }
}
