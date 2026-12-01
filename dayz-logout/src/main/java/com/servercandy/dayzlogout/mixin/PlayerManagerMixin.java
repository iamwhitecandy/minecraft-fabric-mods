package com.servercandy.dayzlogout.mixin;

import com.servercandy.dayzlogout.server.CombatDummyManager;
import com.servercandy.dayzlogout.server.SafeExitManager;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerManager.class)
public class PlayerManagerMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void dayzlogout$onPlayerRemove(ServerPlayerEntity player, CallbackInfo ci) {
        if (player != null) {
            if (!SafeExitManager.getInstance().isCleanLogout(player.getUuid())) {
                CombatDummyManager.getInstance().spawnDummy(player);
            }
            SafeExitManager.getInstance().cancelSafeExit(player, null);
        }
    }
}
