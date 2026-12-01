package com.dayz.zombies.ai;

import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import com.dayz.zombies.config.ZombieProfileConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class DayZAttackGoal extends ZombieAttackGoal {
    private final ZombieEntity zombie;

    public DayZAttackGoal(ZombieEntity zombie, double speed, boolean pauseWhenMobIdle) {
        super(zombie, speed, pauseWhenMobIdle);
        this.zombie = zombie;
    }

    @Override
    public void tick() {
        LivingEntity target = this.zombie.getTarget();
        if (target == null || !target.isAlive()) {
            super.tick();
            return;
        }

        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        boolean hasLos = DayZAIHelper.hasLineOfSight(this.zombie, target);
        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);

        ZombieProfileConfig profile = DayZAIHelper.getProfileForZombie(this.zombie);
        int timeoutTicks = profile.getLostVisualTimeoutTicks(config);

        if (hasLos) {
            // Line of sight is maintained: continuously update last known position
            mem.lastKnownPos = target.getBlockPos();
            mem.lostVisualTicks = 0;
            super.tick(); // Standard pursuit and melee strike
        } else {
            // Visual is lost! Target is behind a corner or wall
            mem.lostVisualTicks++;

            if (mem.lostVisualTicks < timeoutTicks) {
                // Navigate to the last known position (the corner), NOT through walls to the player
                if (mem.lastKnownPos != null) {
                    double distSq = this.zombie.squaredDistanceTo(Vec3d.ofCenter(mem.lastKnownPos));
                    if (distSq > 2.25) {
                        this.zombie.getNavigation().startMovingTo(
                                mem.lastKnownPos.getX() + 0.5,
                                mem.lastKnownPos.getY(),
                                mem.lastKnownPos.getZ() + 0.5,
                                1.15
                        );
                    } else {
                        this.zombie.getLookControl().lookAt(
                                mem.lastKnownPos.getX() + 0.5,
                                mem.lastKnownPos.getY() + 1.0,
                                mem.lastKnownPos.getZ() + 0.5
                        );
                    }
                }
            } else {
                boolean canHear = false;
                if (target instanceof PlayerEntity player) {
                    canHear = DayZAIHelper.canZombieHear(this.zombie, player, config);
                }

                if (canHear) {
                    // Footsteps heard: update last known pos and give additional search time
                    mem.lastKnownPos = target.getBlockPos();
                    mem.lostVisualTicks = timeoutTicks / 2;
                } else {
                    BlockPos lastSpot = mem.lastKnownPos != null ? mem.lastKnownPos : this.zombie.getBlockPos();
                    this.zombie.setTarget(null);
                    this.zombie.getNavigation().stop();
                    mem.reset();
                    DayZAIHelper.startSearchingLostTarget(this.zombie, lastSpot);
                }
            }
        }
    }

    @Override
    public boolean shouldContinue() {
        LivingEntity target = this.zombie.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (target instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        return true;
    }

    @Override
    public void stop() {
        super.stop();
        this.zombie.getNavigation().stop();
    }
}
