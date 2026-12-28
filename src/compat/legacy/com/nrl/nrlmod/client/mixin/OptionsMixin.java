package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.Bindings;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

/** 在读取 options.txt 前注册，保留玩家的自定义键位。 */
@Mixin(Options.class)
abstract class OptionsMixin {
    @Shadow @Final @Mutable public KeyMapping[] keyMappings;

    @Inject(method = "load", at = @At("HEAD"))
    private void nrlmod$register(CallbackInfo ci) {
        if (Arrays.asList(keyMappings).contains(Bindings.PTT)) return;
        int i = keyMappings.length;
        keyMappings = Arrays.copyOf(keyMappings, i + 3);
        keyMappings[i] = Bindings.PTT;
        keyMappings[i + 1] = Bindings.PANEL;
        keyMappings[i + 2] = Bindings.MUTE;
    }
}
