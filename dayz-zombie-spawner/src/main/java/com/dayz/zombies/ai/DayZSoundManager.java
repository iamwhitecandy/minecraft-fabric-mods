package com.dayz.zombies.ai;

import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import com.dayz.zombies.config.ZombieProfileConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public class DayZSoundManager {

    /**
     * Called when a loud gunshot or explosion occurs in the world.
     */
    public static void onGunshot(ServerWorld world, Vec3d soundPos, LivingEntity shooter) {
        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        if (!config.enabled) return;

        double maxHearingRadius = ZombieConfigManager.getMaxGunshotRadius();
        Box searchBox = new Box(
                soundPos.x - maxHearingRadius, soundPos.y - 16.0, soundPos.z - maxHearingRadius,
                soundPos.x + maxHearingRadius, soundPos.y + 16.0, soundPos.z + maxHearingRadius
        );

        List<ZombieEntity> zombies = world.getEntitiesByClass(
                ZombieEntity.class,
                searchBox,
                z -> z.isAlive() && z.getCommandTags().contains("DayZZombie")
        );

        BlockPos targetPos = BlockPos.ofFloored(soundPos);

        for (ZombieEntity zombie : zombies) {
            ZombieProfileConfig profile = DayZAIHelper.getProfileForZombie(zombie);
            double zombieHearingRadius = profile.getGunshotNoiseRadius(config);
            double distSq = zombie.squaredDistanceTo(soundPos);
            if (distSq <= zombieHearingRadius * zombieHearingRadius) {
                DayZAIHelper.onHearGunshot(zombie, targetPos, shooter, profile);
            }
        }
    }
}
