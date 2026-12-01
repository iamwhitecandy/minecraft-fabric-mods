package com.servercandy.stamina.mixin;

import com.servercandy.stamina.data.PlayerStaminaAccess;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {
    @Inject(method = "tickMovement", at = @At("HEAD"))
    private void candyStamina$onTickMovement(CallbackInfo ci) {
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
        if (player instanceof PlayerStaminaAccess access) {
            if (access.candyStamina$isExhausted()) {
                if (player.isSprinting()) {
                    player.setSprinting(false);
                }
                if (!access.candyStamina$canJump() && player.input.jumping) {
                    player.input.jumping = false;
                }
            }
        }
    }
}
