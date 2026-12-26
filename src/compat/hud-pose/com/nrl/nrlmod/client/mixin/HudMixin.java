package com.nrl.nrlmod.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class HudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void nrlmod$hud(PoseStack pose, float delta, CallbackInfo ci) {
        NRLSettingsScreen.hud(pose);
    }
}
