package com.servercandy.car.mixin;

import com.servercandy.car.entity.DayzCarEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityImmovableMixin {
    @Inject(method = "takeKnockback", at = @At("HEAD"), cancellable = true)
    private void candycar$cancelNpcKnockback(double strength, double x, double z, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (DayzCarEntity.isImmovableNpc(self)) {
            ci.cancel();
        }
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void candycar$preventNpcPushable(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (DayzCarEntity.isImmovableNpc(self)) {
            cir.setReturnValue(false);
        }
    }
}