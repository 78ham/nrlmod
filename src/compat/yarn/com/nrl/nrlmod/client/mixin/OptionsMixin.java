package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.Bindings;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.options.GameOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

/** 在读取 options.txt 前注册，保留玩家的自定义键位。 */
@Mixin(GameOptions.class)
abstract class OptionsMixin {
    @Shadow @Final @Mutable public KeyBinding[] keysAll;

    @Inject(method = "load", at = @At("HEAD"))
    private void nrlmod$register(CallbackInfo ci) {
        if (Arrays.asList(keysAll).contains(Bindings.PTT)) return;
        int i = keysAll.length;
        keysAll = Arrays.copyOf(keysAll, i + 3);
        keysAll[i] = Bindings.PTT;
        keysAll[i + 1] = Bindings.PANEL;
        keysAll[i + 2] = Bindings.MUTE;
    }
}
