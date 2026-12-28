package com.nrl.nrlmod.client.mixin;

import com.nrl.nrlmod.client.Bindings;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.options.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

@Mixin(GameOptions.class)
abstract class OptionsMixin {
    @Shadow public KeyBinding[] keyBindings;

    @Inject(method = "load", at = @At("HEAD"))
    private void nrlmod$register(CallbackInfo ci) {
        if (Arrays.asList(keyBindings).contains(Bindings.PTT)) return;
        int i = keyBindings.length;
        keyBindings = Arrays.copyOf(keyBindings, i + 3);
        keyBindings[i] = Bindings.PTT;
        keyBindings[i + 1] = Bindings.PANEL;
        keyBindings[i + 2] = Bindings.MUTE;
    }
}
