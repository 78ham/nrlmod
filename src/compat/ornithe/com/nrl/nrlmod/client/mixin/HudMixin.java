package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.gui.NRLSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GameGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameGui.class)
abstract class HudMixin {
    @Shadow private Minecraft minecraft;

    @Inject(method = "render", at = @At("TAIL"))
    private void nrlmod$hud(CallbackInfo ci) {
        NRLSettingsScreen.hud(minecraft);
    }
}
