package com.dayz.zombies.mixin;

import com.dayz.zombies.ai.DayZAIHelper;
import com.dayz.zombies.ai.DayZAttackGoal;
import com.dayz.zombies.ai.DayZInvestigateGoal;
import com.dayz.zombies.ai.DayZRevengeGoal;
import com.dayz.zombies.ai.DayZTargetPlayerGoal;
import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import com.dayz.zombies.config.ZombieProfileConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ZombieEntity.class)
public abstract class ZombieEntityMixin extends HostileEntity {

    @Unique
    private boolean dayzAIInitialized = false;

    protected ZombieEntityMixin(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    // Daylight burning immunity for DayZ zombies
    @Inject(method = "burnsInDaylight", at = @At("HEAD"), cancellable = true)
    private void onBurnsInDaylight(CallbackInfoReturnable<Boolean> cir) {
        if (this.getCommandTags().contains("DayZZombie")) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setBaby", at = @At("HEAD"), cancellable = true)
    private void onSetBaby(boolean baby, CallbackInfo ci) {
        if (baby && this.getCommandTags().contains("DayZZombie")) {
            ci.cancel();
        }
    }

    @Override
    public void takeKnockback(double strength, double x, double z) {
        if (this.getCommandTags().contains("DayZZombie")) {
            return;
        }
        super.takeKnockback(strength, x, z);
    }

    @Inject(method = "getXpToDrop", at = @At("HEAD"), cancellable = true)
    private void onGetXpToDrop(CallbackInfoReturnable<Integer> cir) {
        if (this.getCommandTags().contains("DayZZombie")) {
            DayZZombiesConfig config = ZombieConfigManager.getConfig();
            ZombieProfileConfig profile = DayZAIHelper.getProfileForZombie((ZombieEntity) (Object) this);

            int xp = profile.getXpDrop(config);
            if (xp >= 0) {
                cir.setReturnValue(xp);
                return;
            }

            if (profile.isDisableExperienceDrop(config)) {
                cir.setReturnValue(0);
            }
        }
    }

    @Unique
    private void setupDayZGoals() {
        ZombieEntity self = (ZombieEntity) (Object) this;

        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        ZombieProfileConfig profile = DayZAIHelper.getProfileForZombie(self);
        int xp = profile.getXpDrop(config);
        if (xp == 0 || (profile.isDisableExperienceDrop(config) && xp < 0)) {
            this.disableExperienceDropping();
        }

        this.targetSelector.clear(goal -> true);

        this.targetSelector.add(1, new DayZRevengeGoal(self));
        this.targetSelector.add(2, new DayZTargetPlayerGoal(self));

        this.goalSelector.clear(goal -> goal instanceof ZombieAttackGoal);
        this.goalSelector.add(2, new DayZAttackGoal(self, 1.0, false));

        this.goalSelector.add(4, new DayZInvestigateGoal(self));

        this.goalSelector.clear(goal -> goal instanceof net.minecraft.entity.ai.goal.WanderAroundGoal);
        this.goalSelector.add(5, new com.dayz.zombies.ai.DayZReturnHomeGoal(self));
    }

    // Soft despawn when players leave the area (> despawnDistance)
    @Inject(method = "tick", at = @At("TAIL"))
    private void onZombieTick(CallbackInfo ci) {
        if (!this.getWorld().isClient() && this.getWorld() instanceof ServerWorld serverWorld) {
            if (this.getCommandTags().contains("DayZZombie")) {
                if (!this.dayzAIInitialized) {
                    this.dayzAIInitialized = true;
                    this.setupDayZGoals();
                }

                DayZAIHelper.tickZombie((ZombieEntity) (Object) this);

                if ((this.age + this.getId()) % 100 == 0) {
                    DayZZombiesConfig config = ZombieConfigManager.getConfig();
                    PlayerEntity player = serverWorld.getClosestPlayer(this, config.despawnDistance);
                    if (player == null) {
                        this.discard();
                    }
                }
            }
        }
    }
}
