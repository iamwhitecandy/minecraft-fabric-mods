package com.servercandy.firstperson.mixin;

import net.minecraft.class_315;
import net.minecraft.class_5498;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(class_315.class)
public class GameOptionsMixin {

    /**
     * Blocks setting any third-person perspective (THIRD_PERSON_BACK or THIRD_PERSON_FRONT).
     */
    @Inject(method = "method_31043", at = @At("HEAD"), cancellable = true)
    private void onSetPerspective(class_5498 perspective, CallbackInfo ci) {
        if (!perspective.method_31034()) {
            ci.cancel();
        }
    }

    /**
     * Guarantees that getPerspective() always returns FIRST_PERSON.
     */
    @Inject(method = "method_31044", at = @At("HEAD"), cancellable = true)
    private void onGetPerspective(CallbackInfoReturnable<class_5498> cir) {
        cir.setReturnValue(class_5498.field_26664);
    }
}
