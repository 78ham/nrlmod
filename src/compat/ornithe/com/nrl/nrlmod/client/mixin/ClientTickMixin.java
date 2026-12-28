package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.Bindings;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ClientTickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void nrlmod$tick(CallbackInfo ci) {
        Bindings.tick((Minecraft) (Object) this);
    }
}
