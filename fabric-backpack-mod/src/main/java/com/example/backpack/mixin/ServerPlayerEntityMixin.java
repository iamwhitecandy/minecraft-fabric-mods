package com.example.backpack.mixin;

import com.example.backpack.player.BackpackPlayerAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEntityMixin {

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void copyBackpackOnRespawn(ServerPlayer oldPlayer, boolean keepEverything, CallbackInfo ci) {
        if (keepEverything) {
            SimpleContainer oldInv = ((BackpackPlayerAccess) oldPlayer).backpack_getSlotInventory();
            SimpleContainer newInv = ((BackpackPlayerAccess) this).backpack_getSlotInventory();
            newInv.setItem(0, oldInv.getItem(0).copy());
        }
    }
}
