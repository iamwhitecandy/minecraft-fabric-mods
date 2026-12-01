package com.dayz.zombies.mixin;

import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.WorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {

    // Suppress natural zombie spawning in the wilderness, caves, forests, and mountains
    @Inject(method = "canSpawn(Lnet/minecraft/world/WorldAccess;Lnet/minecraft/entity/SpawnReason;)Z", at = @At("HEAD"), cancellable = true)
    private void onCanSpawn(WorldAccess world, SpawnReason spawnReason, CallbackInfoReturnable<Boolean> cir) {
        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        if (config.enabled && config.disableNaturalWildernessZombies) {
            if ((Object) this instanceof ZombieEntity) {
                if (spawnReason == SpawnReason.NATURAL || spawnReason == SpawnReason.CHUNK_GENERATION || spawnReason == SpawnReason.SPAWNER) {
                    cir.setReturnValue(false);
                }
            }
        }
    }
}
