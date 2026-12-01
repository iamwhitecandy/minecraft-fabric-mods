package com.dayz.zombies.ai;

import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import com.dayz.zombies.config.ZombieProfileConfig;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DayZAIHelper {

    public static class ZombieMemory {
        public BlockPos lastKnownPos = null;
        public int lostVisualTicks = 0;
        public BlockPos investigatePos = null;
        public int investigateTicks = 0;
        public BlockPos spawnOrigin = null;
        public Long spawnerPosLong = null;
        public String profileId = null;
        public boolean hasTriggeredExitCooldown = false;
        public boolean returningHome = false;
        public BlockPos searchCenter = null;
        public int searchTicks = 0;

        public void reset() {
            this.lastKnownPos = null;
            this.lostVisualTicks = 0;
            this.investigatePos = null;
            this.investigateTicks = 0;
            this.returningHome = false;
            this.searchCenter = null;
            this.searchTicks = 0;
        }
    }

    private static final Map<UUID, ZombieMemory> MEMORY_MAP = new ConcurrentHashMap<>();

    public static ZombieMemory getMemory(ZombieEntity zombie) {
        return MEMORY_MAP.computeIfAbsent(zombie.getUuid(), k -> new ZombieMemory());
    }

    public static void clearMemory(ZombieEntity zombie) {
        MEMORY_MAP.remove(zombie.getUuid());
    }

    public static BlockPos getSpawnOrigin(ZombieEntity zombie) {
        ZombieMemory mem = getMemory(zombie);
        if (mem.spawnOrigin != null) {
            return mem.spawnOrigin;
        }
        for (String tag : zombie.getCommandTags()) {
            if (tag.startsWith("DayZOrigin:")) {
                try {
                    String[] parts = tag.substring("DayZOrigin:".length()).split(",");
                    mem.spawnOrigin = new BlockPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                    return mem.spawnOrigin;
                } catch (Exception ignored) {}
            }
        }
        mem.spawnOrigin = zombie.getBlockPos();
        zombie.addCommandTag("DayZOrigin:" + mem.spawnOrigin.getX() + "," + mem.spawnOrigin.getY() + "," + mem.spawnOrigin.getZ());
        return mem.spawnOrigin;
    }

    public static void returnToSpawnOrigin(ZombieEntity zombie) {
        BlockPos origin = getSpawnOrigin(zombie);
        if (origin != null) {
            ZombieMemory mem = getMemory(zombie);
            mem.returningHome = true;
            zombie.getNavigation().startMovingTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0.9D);
        }
    }

    public static void startSearchingLostTarget(ZombieEntity zombie, BlockPos lastSpot) {
        ZombieMemory mem = getMemory(zombie);
        mem.searchCenter = lastSpot;
        // 6 to 10 seconds (120 - 200 ticks) of searching/confusion around the spot before returning home
        mem.searchTicks = 120 + zombie.getRandom().nextInt(80);
        mem.returningHome = false;
        zombie.getNavigation().stop();
    }

    /**
     * Resolves the configured ZombieProfileConfig for a given zombie by looking at its command tags.
     * If unconfigured or unknown, returns the _default profile seamlessly.
     */
    public static ZombieProfileConfig getProfileForZombie(ZombieEntity zombie) {
        if (zombie == null) {
            return ZombieConfigManager.getProfile(null);
        }
        for (String tag : zombie.getCommandTags()) {
            if (tag.startsWith("DayZProfile:")) {
                String profileId = tag.substring("DayZProfile:".length());
                return ZombieConfigManager.getProfile(profileId);
            }
        }
        return ZombieConfigManager.getProfile(null);
    }

    public static boolean canZombieSee(ZombieEntity zombie, LivingEntity target, DayZZombiesConfig config) {
        if (zombie.getWorld() != target.getWorld()) return false;
        if (!target.isAlive()) return false;
        if (target instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) return false;

        Vec3d zombieEyes = zombie.getEyePos();
        Vec3d targetEyes = target.getEyePos();
        Vec3d toTarget = targetEyes.subtract(zombieEyes);
        double distSq = toTarget.lengthSquared();

        ZombieProfileConfig profile = getProfileForZombie(zombie);

        boolean isCrawling = target.isCrawling() || (target.getPose() == EntityPose.SWIMMING && !target.isTouchingWater());

        double maxDist = profile.getVisualRange(config);
        if (target.isSprinting()) {
            maxDist = profile.getSprintVisualRange(config);
        } else if (isCrawling) {
            maxDist = profile.getCrawlVisualRange(config);
        } else if (target.isSneaking()) {
            maxDist = profile.getSneakVisualRange(config);
        }

        if (distSq > maxDist * maxDist) {
            return false;
        }

        Vec3d lookVec = Vec3d.fromPolar(zombie.getPitch(), zombie.getHeadYaw()).normalize();
        Vec3d dirToTarget = toTarget.normalize();
        double dot = lookVec.dotProduct(dirToTarget);

        double minDot = Math.cos(Math.toRadians(profile.getFovDegrees(config) / 2.0));
        if (dot < minDot) {
            return false; // Target is outside vision cone
        }

        return hasLineOfSight(zombie, target);
    }

    /**
     * Raycast line of sight check. Checks head and torso.
     */
    public static boolean hasLineOfSight(ZombieEntity zombie, LivingEntity target) {
        if (zombie.getWorld() != target.getWorld()) return false;
        World world = zombie.getWorld();
        Vec3d zombieEyes = zombie.getEyePos();

        BlockHitResult hitHead = world.raycast(new RaycastContext(
                zombieEyes,
                target.getEyePos(),
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                zombie
        ));
        if (hitHead.getType() == HitResult.Type.MISS) {
            return true;
        }

        Vec3d targetTorso = target.getPos().add(0, target.getHeight() * 0.5, 0);
        BlockHitResult hitTorso = world.raycast(new RaycastContext(
                zombieEyes,
                targetTorso,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                zombie
        ));
        return hitTorso.getType() == HitResult.Type.MISS;
    }

    public static boolean canZombieHear(ZombieEntity zombie, PlayerEntity player, DayZZombiesConfig config) {
        if (zombie.getWorld() != player.getWorld()) return false;
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) return false;

        double distSq = zombie.squaredDistanceTo(player);

        Vec3d vel = player.getVelocity();
        boolean isMoving = (vel.x * vel.x + vel.z * vel.z) > 0.0004;

        ZombieProfileConfig profile = getProfileForZombie(zombie);
        boolean isCrawling = player.isCrawling() || (player.getPose() == EntityPose.SWIMMING && !player.isTouchingWater());

        double noiseRadius = 0.0;
        if (player.isSprinting()) {
            noiseRadius = profile.getSprintNoiseRadius(config);
        } else if (isCrawling) {
            if (isMoving) {
                noiseRadius = profile.getCrawlNoiseRadius(config);
            } else {
                noiseRadius = 0.0; // Completely silent when crawling still
            }
        } else if (player.isSneaking()) {
            if (isMoving) {
                noiseRadius = profile.getSneakNoiseRadius(config);
            } else {
                noiseRadius = 0.0; // Completely silent when crouching still
            }
        } else if (isMoving) {
            noiseRadius = profile.getWalkNoiseRadius(config);
        }

        if (player.handSwinging) {
            noiseRadius = Math.max(noiseRadius, 6.0); // Punching/swinging makes noise
        }

        if (noiseRadius <= 0.0) {
            return false;
        }

        return distSq <= noiseRadius * noiseRadius;
    }

    /**
     * Alerts nearby pack members when a zombie is attacked.
     * Uses per-tier packAlertRadius.
     */
    public static void alertPack(ZombieEntity victim, LivingEntity attacker) {
        if (victim.getWorld().isClient() || !(victim.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        ZombieProfileConfig victimProfile = getProfileForZombie(victim);
        double alertRadius = victimProfile.getPackAlertRadius(config);

        String victimSpawnerTag = null;
        for (String tag : victim.getCommandTags()) {
            if (tag.startsWith("DayZSpawner:")) {
                victimSpawnerTag = tag;
                break;
            }
        }

        Box searchBox = victim.getBoundingBox().expand(alertRadius);
        List<ZombieEntity> nearbyZombies = serverWorld.getEntitiesByClass(
                ZombieEntity.class,
                searchBox,
                z -> z.isAlive() && z != victim && z.getCommandTags().contains("DayZZombie")
        );

        for (ZombieEntity nearby : nearbyZombies) {
            if (nearby.getTarget() != null && nearby.getTarget().isAlive()) {
                continue; // Already has an active target
            }

            boolean shouldAlert = false;
            if (victimSpawnerTag != null && nearby.getCommandTags().contains(victimSpawnerTag)) {
                shouldAlert = true;
            }
            else {
                double dist = nearby.distanceTo(victim);
                if (dist <= 5.0 || (dist <= alertRadius && hasLineOfSight(nearby, victim))) {
                    shouldAlert = true;
                }
            }

            if (shouldAlert) {
                nearby.setTarget(attacker);
                onTargetAcquired(nearby, attacker);
            }
        }
    }

    public static void onTargetAcquired(ZombieEntity zombie, LivingEntity target) {
        ZombieMemory mem = getMemory(zombie);
        mem.lastKnownPos = target.getBlockPos();
        mem.lostVisualTicks = 0;
        mem.investigatePos = null;
        mem.investigateTicks = 0;
        mem.searchCenter = null;
        mem.searchTicks = 0;
        mem.returningHome = false;
    }

    public static void onHearGunshot(ZombieEntity zombie, BlockPos soundPos, LivingEntity shooter, ZombieProfileConfig profile) {
        if (zombie.getTarget() != null && zombie.getTarget().isAlive()) {
            if (hasLineOfSight(zombie, zombie.getTarget())) {
                return; // Don't interrupt active melee battle
            }
        }

        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        if (profile == null) {
            profile = getProfileForZombie(zombie);
        }

        double distSq = zombie.squaredDistanceTo(Vec3d.ofCenter(soundPos));
        double dist = Math.sqrt(distSq);

        double guaranteedRadius = profile.getGunshotGuaranteedRadius(config);
        double maxRadius = profile.getGunshotNoiseRadius(config);

        if (dist <= guaranteedRadius) {
            setInvestigate(zombie, soundPos, 140);
            return;
        }

        double baseChance = profile.getGunshotReactionChance(config);
        double effectiveChance = baseChance;

        // Distance falloff: the farther away the zombie is, the lower the probability of reacting
        if (profile.isGunshotDistanceFalloff(config) && maxRadius > guaranteedRadius) {
            double progress = (dist - guaranteedRadius) / (maxRadius - guaranteedRadius);
            progress = Math.min(1.0, Math.max(0.0, progress));
            effectiveChance = baseChance * (1.0 - progress);

            // Direct line-of-sight bonus (+20% chance if clear unobstructed view of shooter)
            if (shooter != null && hasLineOfSight(zombie, shooter)) {
                effectiveChance = Math.min(1.0, effectiveChance + 0.20);
            }
        }

        if (zombie.getRandom().nextDouble() < effectiveChance) {
            setInvestigate(zombie, soundPos, 140);
        } else {
            // Did not trigger movement; just look toward the direction of the sound
            zombie.getLookControl().lookAt(soundPos.getX() + 0.5, soundPos.getY() + 1.0, soundPos.getZ() + 0.5);
        }
    }

    public static void onHearGunshot(ZombieEntity zombie, BlockPos soundPos, LivingEntity shooter) {
        onHearGunshot(zombie, soundPos, shooter, null);
    }

    public static void setInvestigate(ZombieEntity zombie, BlockPos pos, int ticks) {
        ZombieMemory mem = getMemory(zombie);
        mem.investigatePos = pos;
        mem.investigateTicks = ticks;
        zombie.getNavigation().startMovingTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.15);
    }

    /**
     * Ticked every tick for DayZZombie entities.
     */
    public static void tickZombie(ZombieEntity zombie) {
        if (!zombie.isAlive() || zombie.isRemoved()) {
            clearMemory(zombie);
            return;
        }

        ZombieMemory mem = getMemory(zombie);
        LivingEntity target = zombie.getTarget();

        if (target != null) {
            if (!target.isAlive() || (target instanceof PlayerEntity p && (p.isCreative() || p.isSpectator()))) {
                zombie.setTarget(null);
                mem.reset();
            }
        }

        // Leash / Radius exit check: if zombie leaves spawner territory, put spawner on cooldown!
        if (!mem.hasTriggeredExitCooldown && (zombie.age + zombie.getId()) % 20 == 0) {
            if (mem.spawnerPosLong == null) {
                for (String tag : zombie.getCommandTags()) {
                    if (tag.startsWith("DayZSpawner:")) {
                        try {
                            mem.spawnerPosLong = Long.parseLong(tag.substring("DayZSpawner:".length()));
                        } catch (Exception ignored) {}
                    } else if (tag.startsWith("DayZProfile:")) {
                        mem.profileId = tag.substring("DayZProfile:".length());
                    }
                }
            }

            if (mem.spawnerPosLong != null) {
                BlockPos spawnerPos = BlockPos.fromLong(mem.spawnerPosLong);
                DayZZombiesConfig config = ZombieConfigManager.getConfig();
                double effectiveLeashRadius = Math.max(config.spawnerLeashRadius, config.maxSpawnRadius + 6.0);
                if (zombie.squaredDistanceTo(Vec3d.ofCenter(spawnerPos)) > effectiveLeashRadius * effectiveLeashRadius) {
                    mem.hasTriggeredExitCooldown = true;
                    com.dayz.zombies.spawner.ZombieSpawnManager.onZombieKilled(mem.spawnerPosLong, mem.profileId, zombie.getWorld().getTime());
                }
            }
        }
    }
}
