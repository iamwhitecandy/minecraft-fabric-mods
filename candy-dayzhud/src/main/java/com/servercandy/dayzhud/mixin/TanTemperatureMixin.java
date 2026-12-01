package com.servercandy.dayzhud.mixin;

import glitchcore.event.client.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "toughasnails.temperature.TemperatureOverlayRenderer", remap = false)
public class TanTemperatureMixin {
    @Inject(method = "onBeginRenderFood", at = @At("HEAD"), cancellable = true, remap = false)
    private static void candyDayzHud$cancelTanTemperatureGauge(RenderGuiEvent.Pre event, CallbackInfo ci) {
        ci.cancel();
    }
}
