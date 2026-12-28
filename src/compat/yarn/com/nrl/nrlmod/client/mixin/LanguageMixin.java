package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.LegacyLanguages;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.resource.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(TranslationStorage.class)
abstract class LanguageMixin {
    @Shadow @Final protected Map<String, String> translations;

    @Inject(method = "load(Lnet/minecraft/resource/ResourceManager;Ljava/util/List;)V", at = @At("TAIL"))
    private void nrlmod$language(ResourceManager manager, List<String> languages, CallbackInfo ci) {
        LegacyLanguages.append(translations, languages.isEmpty() ? "en_us" : languages.get(languages.size() - 1));
    }
}
