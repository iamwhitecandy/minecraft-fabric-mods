package com.servercandy.stamina.mixin;

import com.servercandy.stamina.config.StaminaConfig;
import com.servercandy.stamina.data.PlayerStaminaAccess;
import com.servercandy.stamina.network.StaminaSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin {
    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void candyStamina$onCopyFrom(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci) {
        ServerPlayerEntity newPlayer = (ServerPlayerEntity) (Object) this;
        if (newPlayer instanceof PlayerStaminaAccess newAccess && oldPlayer instanceof PlayerStaminaAccess oldAccess) {
            float staminaToSet = alive ? oldAccess.candyStamina$getStamina() : StaminaConfig.get().maxStamina;
            newAccess.candyStamina$setStamina(staminaToSet);
            newAccess.candyStamina$setExhausted(!alive ? false : oldAccess.candyStamina$isExhausted());

            ServerPlayNetworking.send(newPlayer, new StaminaSyncPayload(
                    staminaToSet,
                    StaminaConfig.get().maxStamina,
                    newAccess.candyStamina$isExhausted()
            ));
        }
    }
}
