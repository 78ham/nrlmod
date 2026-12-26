package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.LegacyLanguages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Map;

@Mixin(ClientLanguage.class)
abstract class LanguageMixin {
    @ModifyArg(method = "loadFrom", index = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/google/common/collect/ImmutableMap;copyOf(Ljava/util/Map;)Lcom/google/common/collect/ImmutableMap;"))
    private static Map<String, String> nrlmod$language(Map<String, String> translations) {
        Minecraft mc = Minecraft.getInstance();
        LegacyLanguages.append(translations, mc != null && mc.options != null ? mc.options.languageCode : "en_us");
        return translations;
    }
}
