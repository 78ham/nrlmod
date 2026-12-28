package com.nrl.nrlmod.client;

import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.ResourceLocation;

final class RadioKeys {
    static final int ALT = InputConstants.KEY_LALT;
    static final int N = InputConstants.KEY_N;
    static final int M = InputConstants.KEY_M;
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            ResourceLocation.fromNamespaceAndPath("nrlmod", "radio"));

    static KeyMapping create(String name, int key) {
        return new KeyMapping("key.nrlmod." + name, key, CATEGORY);
    }
}
