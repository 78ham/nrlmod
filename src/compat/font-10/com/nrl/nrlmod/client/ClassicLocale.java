package com.nrl.nrlmod.client;

import com.nrl.nrlmod.client.gui.ClassicFont;
import net.minecraft.client.Minecraft;

import java.util.Locale;

final class ClassicLocale {
    static String language(Minecraft mc) {
        return Locale.getDefault().getLanguage().equals("zh") && ClassicFont.supportsChinese() ? "zh_cn" : "en_us";
    }
}
