package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.LegacyLanguages;
import net.minecraft.client.resources.language.Locale;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(Locale.class)
abstract class LanguageMixin {
    @Shadow @Final protected Map<String, String> storage;

    @Inject(method = "loadFrom", at = @At("TAIL"))
    private void nrlmod$language(ResourceManager manager, List<String> languages, CallbackInfo ci) {
        LegacyLanguages.append(storage, languages.isEmpty() ? "en_us" : languages.get(languages.size() - 1));
    }
}
