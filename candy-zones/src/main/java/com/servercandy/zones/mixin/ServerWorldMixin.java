package com.servercandy.zones.mixin;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.ZoneFlags;
import com.servercandy.zones.rule.DamageRuleHandler;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin into net.minecraft.server.world.ServerWorld to suppress zombie spawning
 * in zones where zombie_spawn is false. Cleanly blocks spawns from both vanilla
 * natural spawning and dayz-zombie-spawner.
 */
@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {

    @Inject(method = "spawnEntity", at = @At("HEAD"), cancellable = true)
    private void candyzones$preventZombieSpawn(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity == null) {
            return;
        }

        if (DamageRuleHandler.isZombieOrHostile(entity)) {
            ServerWorld world = (ServerWorld) (Object) this;
            if (ZoneManager.getInstance().isFlagFalse(world, entity.getPos(), ZoneFlags.ZOMBIE_SPAWN)) {
                cir.setReturnValue(false);
            }
        }
    }
}
