package com.servercandy.flashlight.mixin;

import com.servercandy.flashlight.slot.TacticalPlayerAccess;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void candyFlashlight$copyOnRespawn(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci) {
        if (alive || oldPlayer.getWorld().getGameRules().getBoolean(net.minecraft.world.GameRules.KEEP_INVENTORY)) {
            SimpleInventory oldInv = ((TacticalPlayerAccess) oldPlayer).candyFlashlight$getTacticalInventory();
            SimpleInventory newInv = ((TacticalPlayerAccess) this).candyFlashlight$getTacticalInventory();
            newInv.setStack(0, oldInv.getStack(0).copy());
            ((TacticalPlayerAccess) this).candyFlashlight$setTacticalActive(((TacticalPlayerAccess) oldPlayer).candyFlashlight$isTacticalActive());
        }
    }
}
