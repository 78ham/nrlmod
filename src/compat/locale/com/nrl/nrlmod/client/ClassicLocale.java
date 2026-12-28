package com.nrl.nrlmod.client;

import net.minecraft.client.Minecraft;

final class ClassicLocale {
    static String language(Minecraft mc) { return mc.options.language == null ? "en_us" : mc.options.language; }
}
