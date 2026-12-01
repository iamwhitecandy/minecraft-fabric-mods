package com.servercandy.stamina.mixin.walljump;

import com.servercandy.stamina.config.StaminaConfig;
import com.servercandy.stamina.data.PlayerStaminaAccess;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = com.jahirtrap.walljump.logic.DoubleJumpLogic.class, remap = false)
public abstract class DoubleJumpLogicMixin {
    @Shadow
    private static int jumpCount;

    private static int candyStamina$previousCount = 0;

    @Inject(method = "doDoubleJump", at = @At("HEAD"))
    private static void candyStamina$beforeDoubleJump(ClientPlayerEntity pl, CallbackInfo ci) {
        if (pl instanceof PlayerStaminaAccess access) {
            if (access.candyStamina$isExhausted() || access.candyStamina$getStamina() < StaminaConfig.get().doubleJumpCost) {
                jumpCount = 0;
            }
        }
        candyStamina$previousCount = jumpCount;
    }

    @Inject(method = "doDoubleJump", at = @At("TAIL"))
    private static void candyStamina$afterDoubleJump(ClientPlayerEntity pl, CallbackInfo ci) {
        if (jumpCount < candyStamina$previousCount && pl instanceof PlayerStaminaAccess access) {
            access.candyStamina$consumeStamina(StaminaConfig.get().doubleJumpCost);
        }
    }
}
