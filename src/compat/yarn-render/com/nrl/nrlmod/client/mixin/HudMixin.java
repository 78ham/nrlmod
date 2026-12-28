package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
abstract class HudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void nrlmod$hud(CallbackInfo ci) {
        NRLSettingsScreen.hud();
    }
}
