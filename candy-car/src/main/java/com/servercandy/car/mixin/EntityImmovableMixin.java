package com.servercandy.car.mixin;

import com.servercandy.car.entity.DayzCarEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityImmovableMixin {
    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void candycar$cancelPushForNpc(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (DayzCarEntity.isImmovableNpc(self) || DayzCarEntity.isImmovableNpc(other)) {
            ci.cancel();
        }
    }
}