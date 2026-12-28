package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class HudMixin {
    @Shadow private int screenWidth;
    @Shadow private int screenHeight;

    @Inject(method = "render", at = @At("TAIL"))
    private void nrlmod$hud(CallbackInfo ci) {
        NRLSettingsScreen.hud(screenWidth, screenHeight);
    }
}
