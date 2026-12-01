package com.dayz.zombies.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

public class DayZInvestigateGoal extends Goal {
    private final ZombieEntity zombie;
    private int timeoutTicks = 0;

    public DayZInvestigateGoal(ZombieEntity zombie) {
        this.zombie = zombie;
        this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (this.zombie.getTarget() != null && this.zombie.getTarget().isAlive()) {
            return false;
        }
        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        return mem.investigatePos != null && mem.investigateTicks > 0;
    }

    @Override
    public boolean shouldContinue() {
        if (this.zombie.getTarget() != null && this.zombie.getTarget().isAlive()) {
            return false;
        }
        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        return mem.investigatePos != null && mem.investigateTicks > 0 && this.timeoutTicks > 0;
    }

    @Override
    public void start() {
        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        if (mem.investigatePos != null) {
            this.timeoutTicks = mem.investigateTicks;
            this.zombie.getNavigation().startMovingTo(
                    mem.investigatePos.getX() + 0.5,
                    mem.investigatePos.getY(),
                    mem.investigatePos.getZ() + 0.5,
                    1.15
            );
        }
    }

    @Override
    public void tick() {
        this.timeoutTicks--;
        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        mem.investigateTicks = this.timeoutTicks;

        if (mem.investigatePos != null) {
            double distSq = this.zombie.squaredDistanceTo(Vec3d.ofCenter(mem.investigatePos));
            if (distSq <= 4.0) {
                // Reached the investigated sound spot: look around suspiciously
                this.zombie.getLookControl().lookAt(
                        mem.investigatePos.getX() + 0.5 + (this.zombie.getRandom().nextDouble() - 0.5) * 4.0,
                        mem.investigatePos.getY() + 1.0,
                        mem.investigatePos.getZ() + 0.5 + (this.zombie.getRandom().nextDouble() - 0.5) * 4.0
                );
            } else if (this.zombie.getNavigation().isIdle()) {
                this.zombie.getNavigation().startMovingTo(
                        mem.investigatePos.getX() + 0.5,
                        mem.investigatePos.getY(),
                        mem.investigatePos.getZ() + 0.5,
                        1.15
                );
            }
        }
    }

    @Override
    public void stop() {
        DayZAIHelper.ZombieMemory mem = DayZAIHelper.getMemory(this.zombie);
        mem.investigatePos = null;
        mem.investigateTicks = 0;
        this.zombie.getNavigation().stop();
    }
}
