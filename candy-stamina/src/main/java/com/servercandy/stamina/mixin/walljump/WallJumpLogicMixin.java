package com.servercandy.stamina.mixin.walljump;

import com.servercandy.stamina.config.StaminaConfig;
import com.servercandy.stamina.data.PlayerStaminaAccess;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = com.jahirtrap.walljump.logic.WallJumpLogic.class, remap = false)
public abstract class WallJumpLogicMixin {
    @Shadow
    public static int ticksWallClinged;

    @Shadow
    public static boolean stopSlid;

    @Inject(method = "canWallJump", at = @At("HEAD"), cancellable = true)
    private static void candyStamina$checkCanWallJump(ClientPlayerEntity pl, CallbackInfoReturnable<Boolean> cir) {
        if (pl instanceof PlayerStaminaAccess access) {
            if (access.candyStamina$isExhausted() || access.candyStamina$getStamina() < StaminaConfig.get().wallJumpCost) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "canWallCling", at = @At("HEAD"), cancellable = true)
    private static void candyStamina$checkCanWallCling(ClientPlayerEntity pl, CallbackInfoReturnable<Boolean> cir) {
        if (pl instanceof PlayerStaminaAccess access) {
            if (access.candyStamina$isExhausted() || access.candyStamina$getStamina() <= 5.0f) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "wallJump", at = @At("HEAD"))
    private static void candyStamina$onWallJump(ClientPlayerEntity pl, float f, CallbackInfo ci) {
        if (pl instanceof PlayerStaminaAccess access) {
            access.candyStamina$consumeStamina(StaminaConfig.get().wallJumpCost);
        }
    }

    @Inject(method = "doWallJump", at = @At("TAIL"))
    private static void candyStamina$onDoWallJump(ClientPlayerEntity pl, CallbackInfo ci) {
        if (ticksWallClinged > 0 && pl instanceof PlayerStaminaAccess access) {
            float clingDrain = StaminaConfig.get().wallClingDrainPerSecond / 20.0f;
            access.candyStamina$consumeStamina(clingDrain);
            if (access.candyStamina$getStamina() <= 0.0f) {
                ticksWallClinged = 0;
                stopSlid = true;
            }
        }
    }
}
