package com.dayz.zombies.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.ZombieEntity;

import java.util.EnumSet;

public class DayZRevengeGoal extends Goal {
    private final ZombieEntity zombie;
    private int lastAttackedTime;

    public DayZRevengeGoal(ZombieEntity zombie) {
        this.zombie = zombie;
        this.setControls(EnumSet.of(Goal.Control.TARGET));
    }

    @Override
    public boolean canStart() {
        int lastDamageTime = this.zombie.getLastAttackedTime();
        LivingEntity attacker = this.zombie.getAttacker();
        if (lastDamageTime != this.lastAttackedTime && attacker != null) {
            return attacker.isAlive();
        }
        return false;
    }

    @Override
    public void start() {
        LivingEntity attacker = this.zombie.getAttacker();
        this.lastAttackedTime = this.zombie.getLastAttackedTime();
        if (attacker != null && attacker.isAlive()) {
            this.zombie.setTarget(attacker);
            DayZAIHelper.onTargetAcquired(this.zombie, attacker);

            // Alert ONLY the local pack (same spawner or close proximity <= 10m)
            DayZAIHelper.alertPack(this.zombie, attacker);
        }
        super.start();
    }
}
