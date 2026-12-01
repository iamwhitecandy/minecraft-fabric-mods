package com.dayz.zombies.ai;

import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import com.dayz.zombies.config.ZombieProfileConfig;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

import java.util.EnumSet;
import java.util.List;

public class DayZTargetPlayerGoal extends Goal {
    private final ZombieEntity zombie;
    private PlayerEntity targetPlayer;
    private int checkCooldown = 0;

    public DayZTargetPlayerGoal(ZombieEntity zombie) {
        this.zombie = zombie;
        this.setControls(EnumSet.of(Goal.Control.TARGET));
    }

    @Override
    public boolean canStart() {
        if (this.zombie.getTarget() != null && this.zombie.getTarget().isAlive()) {
            return false;
        }

        if (--this.checkCooldown > 0) {
            return false;
        }
        this.checkCooldown = 5; // Performance: check 4 times a second

        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        if (!config.enabled) return false;

        ZombieProfileConfig profile = DayZAIHelper.getProfileForZombie(this.zombie);
        double maxVisual = Math.max(profile.getSprintVisualRange(config), profile.getVisualRange(config));
        double maxHearing = Math.max(profile.getSprintNoiseRadius(config), profile.getWalkNoiseRadius(config));
        double maxSearchRange = Math.max(maxVisual, maxHearing);

        Box searchBox = this.zombie.getBoundingBox().expand(maxSearchRange);
        List<PlayerEntity> players = this.zombie.getWorld().getEntitiesByClass(
                PlayerEntity.class,
                searchBox,
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative()
        );

        PlayerEntity bestCandidate = null;
        double closestDistSq = Double.MAX_VALUE;

        for (PlayerEntity player : players) {
            double distSq = this.zombie.squaredDistanceTo(player);

            if (DayZAIHelper.canZombieSee(this.zombie, player, config)) {
                if (distSq < closestDistSq) {
                    closestDistSq = distSq;
                    bestCandidate = player;
                }
                continue;
            }

            if (DayZAIHelper.canZombieHear(this.zombie, player, config)) {
                double dist = Math.sqrt(distSq);
                if (dist <= 4.5 || player.isSprinting()) {
                    if (distSq < closestDistSq) {
                        closestDistSq = distSq;
                        bestCandidate = player;
                    }
                } else {
                    DayZAIHelper.setInvestigate(this.zombie, player.getBlockPos(), 80);
                }
            }
        }

        if (bestCandidate != null) {
            this.targetPlayer = bestCandidate;
            return true;
        }

        return false;
    }

    @Override
    public void start() {
        this.zombie.setTarget(this.targetPlayer);
        DayZAIHelper.onTargetAcquired(this.zombie, this.targetPlayer);
        super.start();
    }

    @Override
    public boolean shouldContinue() {
        if (this.zombie.getTarget() == null || !this.zombie.getTarget().isAlive()) {
            return false;
        }
        if (this.zombie.getTarget() instanceof PlayerEntity player) {
            if (player.isCreative() || player.isSpectator()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void stop() {
        this.targetPlayer = null;
        super.stop();
    }
}
