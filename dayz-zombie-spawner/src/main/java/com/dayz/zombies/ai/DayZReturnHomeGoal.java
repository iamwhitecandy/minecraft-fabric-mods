package com.dayz.zombies.ai;

import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.EnumSet;

public class DayZReturnHomeGoal extends Goal {
    private final ZombieEntity zombie;
    private int idleTicks = 0;
    private int walkTimeout = 0;
    private BlockPos currentPatrolTarget = null;

    private static final double RETURN_TRIGGER_RADIUS_SQ = 18.0 * 18.0;

    public DayZReturnHomeGoal(ZombieEntity zombie) {
        this.zombie = zombie;
        this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (this.zombie.getTarget() != null && this.zombie.getTarget().isAlive()) {
            return false;
        }

        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        if (mem.investigatePos != null && mem.investigateTicks > 0) {
            return false; // Investigating sound
        }

        BlockPos origin = DayZAIHelper.getSpawnOrigin(this.zombie);
        return origin != null;
    }

    @Override
    public boolean shouldContinue() {
        if (this.zombie.getTarget() != null && this.zombie.getTarget().isAlive()) {
            return false;
        }

        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        if (mem.investigatePos != null && mem.investigateTicks > 0) {
            return false;
        }

        return true;
    }

    @Override
    public void start() {
        this.idleTicks = this.zombie.getRandom().nextInt(40);
        this.currentPatrolTarget = null;
        this.walkTimeout = 0;
    }

    @Override
    public void tick() {
        BlockPos origin = DayZAIHelper.getSpawnOrigin(this.zombie);
        if (origin == null) return;

        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        double distToOriginSq = this.zombie.squaredDistanceTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);

        if (mem.searchTicks > 0) {
            mem.searchTicks--;

            // Slowly pace around searchCenter (radius 3-4 blocks) and look around suspiciously
            if (this.currentPatrolTarget != null) {
                this.walkTimeout--;
                double distSq = this.zombie.squaredDistanceTo(
                        this.currentPatrolTarget.getX() + 0.5,
                        this.currentPatrolTarget.getY(),
                        this.currentPatrolTarget.getZ() + 0.5
                );
                if (distSq <= 2.0 || this.zombie.getNavigation().isIdle() || this.walkTimeout <= 0) {
                    this.currentPatrolTarget = null;
                    this.idleTicks = 25 + this.zombie.getRandom().nextInt(35);
                    this.zombie.getNavigation().stop();
                }
            } else if (this.idleTicks > 0) {
                this.idleTicks--;
                if (this.idleTicks % 15 == 0) {
                    double lookX = this.zombie.getX() + (this.zombie.getRandom().nextDouble() - 0.5) * 8.0;
                    double lookZ = this.zombie.getZ() + (this.zombie.getRandom().nextDouble() - 0.5) * 8.0;
                    this.zombie.getLookControl().lookAt(lookX, this.zombie.getEyeY(), lookZ);
                }
            } else if (mem.searchCenter != null) {
                // Pick a search point near searchCenter (radius 3-5 blocks)
                BlockPos searchPos = pickLocalSearchTarget(mem.searchCenter);
                if (searchPos != null) {
                    this.currentPatrolTarget = searchPos;
                    this.walkTimeout = 70;
                    this.zombie.getNavigation().startMovingTo(
                            searchPos.getX() + 0.5,
                            searchPos.getY(),
                            searchPos.getZ() + 0.5,
                            0.7D
                    );
                } else {
                    this.idleTicks = 25;
                }
            }

            // Once search time has fully elapsed, calm down and start returning home!
            if (mem.searchTicks <= 0) {
                mem.searchCenter = null;
                mem.returningHome = true;
                this.currentPatrolTarget = null;
                this.idleTicks = 30;
                this.zombie.getNavigation().stop();
            }
            return;
        }

        if (mem.returningHome || distToOriginSq > RETURN_TRIGGER_RADIUS_SQ) {
            // Once we are back inside the home zone (within 10 blocks), clear returningHome and resume patrol
            if (distToOriginSq <= 100.0) {
                mem.returningHome = false;
                this.currentPatrolTarget = null;
                this.idleTicks = 30 + this.zombie.getRandom().nextInt(40);
                this.zombie.getNavigation().stop();
                return;
            }

            if (this.zombie.getNavigation().isIdle() || this.walkTimeout-- <= 0) {
                this.walkTimeout = 60;
                this.zombie.getNavigation().startMovingTo(
                        origin.getX() + 0.5,
                        origin.getY(),
                        origin.getZ() + 0.5,
                        0.85D
                );
            }
            return;
        }

        if (this.currentPatrolTarget != null) {
            this.walkTimeout--;
            double distToTargetSq = this.zombie.squaredDistanceTo(
                    this.currentPatrolTarget.getX() + 0.5,
                    this.currentPatrolTarget.getY(),
                    this.currentPatrolTarget.getZ() + 0.5
            );

            // Reached destination or timed out (stuck / obstructed)
            if (distToTargetSq <= 2.25 || this.zombie.getNavigation().isIdle() || this.walkTimeout <= 0) {
                this.currentPatrolTarget = null;
                // Idle and look around naturally for 2 to 5 seconds
                this.idleTicks = 40 + this.zombie.getRandom().nextInt(60);
                this.zombie.getNavigation().stop();
            }
            return;
        }

        if (this.idleTicks > 0) {
            this.idleTicks--;
            if (this.idleTicks % 25 == 0) {
                double lookX = this.zombie.getX() + (this.zombie.getRandom().nextDouble() - 0.5) * 6.0;
                double lookZ = this.zombie.getZ() + (this.zombie.getRandom().nextDouble() - 0.5) * 6.0;
                this.zombie.getLookControl().lookAt(lookX, this.zombie.getEyeY(), lookZ);
            }
            return;
        }

        // Pick a new patrol position within the territory
        BlockPos nextTarget = pickPatrolTarget(origin);
        if (nextTarget != null) {
            this.currentPatrolTarget = nextTarget;
            this.walkTimeout = 140;
            this.zombie.getNavigation().startMovingTo(
                    nextTarget.getX() + 0.5,
                    nextTarget.getY(),
                    nextTarget.getZ() + 0.5,
                    0.65D // Calm wandering speed
            );
        } else {
            // Couldn't find safe spot, wait 1-2 seconds and try again
            this.idleTicks = 30 + this.zombie.getRandom().nextInt(30);
        }
    }

    private BlockPos pickLocalSearchTarget(BlockPos center) {
        World world = this.zombie.getWorld();
        for (int attempt = 0; attempt < 8; attempt++) {
            int dx = this.zombie.getRandom().nextInt(9) - 4; // -4 to +4
            int dz = this.zombie.getRandom().nextInt(9) - 4;
            int targetX = center.getX() + dx;
            int targetZ = center.getZ() + dz;
            int currentY = this.zombie.getBlockY();

            for (int dy = 2; dy >= -2; dy--) {
                BlockPos pos = new BlockPos(targetX, currentY + dy, targetZ);
                BlockPos below = pos.down();
                BlockPos above = pos.up();

                BlockState stateGround = world.getBlockState(below);
                BlockState stateFeet = world.getBlockState(pos);
                BlockState stateHead = world.getBlockState(above);

                if (stateGround.blocksMovement() &&
                    !stateGround.isAir() &&
                    stateFeet.isAir() &&
                    stateFeet.getFluidState().isEmpty() &&
                    stateHead.isAir()) {
                    return pos;
                }
            }
        }
        return null;
    }

    private BlockPos pickPatrolTarget(BlockPos origin) {
        World world = this.zombie.getWorld();
        for (int attempt = 0; attempt < 10; attempt++) {
            int dx = this.zombie.getRandom().nextInt(25) - 12;
            int dz = this.zombie.getRandom().nextInt(25) - 12;

            int targetX = origin.getX() + dx;
            int targetZ = origin.getZ() + dz;
            int currentY = this.zombie.getBlockY();

            // Search for walkable ground +/- 3 blocks vertically
            for (int dy = 3; dy >= -3; dy--) {
                BlockPos pos = new BlockPos(targetX, currentY + dy, targetZ);
                BlockPos below = pos.down();
                BlockPos above = pos.up();

                BlockState stateGround = world.getBlockState(below);
                BlockState stateFeet = world.getBlockState(pos);
                BlockState stateHead = world.getBlockState(above);

                if (stateGround.blocksMovement() &&
                    !stateGround.isAir() &&
                    stateFeet.isAir() &&
                    stateFeet.getFluidState().isEmpty() &&
                    stateHead.isAir()) {
                    return pos;
                }
            }
        }
        return null;
    }

    @Override
    public void stop() {
        this.currentPatrolTarget = null;
        this.idleTicks = 0;
        this.walkTimeout = 0;
        this.zombie.getNavigation().stop();
    }
}
