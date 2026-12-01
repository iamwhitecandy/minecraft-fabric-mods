package com.customspawn.mixin;

import com.customspawn.config.ConfigManager;
import com.customspawn.config.ModConfig;
import com.customspawn.logic.SpawnManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.TeleportTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {

    @Inject(method = "getRespawnTarget", at = @At("HEAD"), cancellable = true)
    private void onGetRespawnTargetHead(boolean alive, TeleportTarget.PostDimensionTransition postDimensionTransition, CallbackInfoReturnable<TeleportTarget> cir) {
        if (alive) {
            return;
        }

        ModConfig config = ConfigManager.getConfig();
        if (!config.enabled || !config.respawnEnabled) {
            return;
        }

        if (config.overrideBedSpawn) {
            TeleportTarget customTarget = SpawnManager.getCustomRespawnTarget((ServerPlayerEntity) (Object) this, postDimensionTransition);
            if (customTarget != null) {
                cir.setReturnValue(customTarget);
            }
        }
    }

    @Inject(method = "getRespawnTarget", at = @At("RETURN"), cancellable = true)
    private void onGetRespawnTargetReturn(boolean alive, TeleportTarget.PostDimensionTransition postDimensionTransition, CallbackInfoReturnable<TeleportTarget> cir) {
        if (alive) {
            return;
        }

        ModConfig config = ConfigManager.getConfig();
        if (!config.enabled || !config.respawnEnabled) {
            return;
        }

        if (!config.overrideBedSpawn) {
            TeleportTarget original = cir.getReturnValue();
            if (original == null || original.missingRespawnBlock()) {
                TeleportTarget customTarget = SpawnManager.getCustomRespawnTarget((ServerPlayerEntity) (Object) this, postDimensionTransition);
                if (customTarget != null) {
                    cir.setReturnValue(customTarget);
                }
            }
        }
    }
}
