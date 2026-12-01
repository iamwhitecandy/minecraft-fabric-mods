package com.servercandy.flashlight.mixin;

import com.servercandy.flashlight.light.FlashlightManager;
import com.servercandy.flashlight.slot.TacticalPlayerAccess;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin implements TacticalPlayerAccess {

    @Unique
    private final SimpleInventory candyFlashlight$tacticalInventory = new SimpleInventory(1);

    @Unique
    private boolean candyFlashlight$active = false;

    @Override
    public SimpleInventory candyFlashlight$getTacticalInventory() {
        return candyFlashlight$tacticalInventory;
    }

    @Override
    public boolean candyFlashlight$isTacticalActive() {
        return candyFlashlight$active;
    }

    @Override
    public void candyFlashlight$setTacticalActive(boolean active) {
        this.candyFlashlight$active = active;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void candyFlashlight$onTick(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (!self.getWorld().isClient() && self instanceof ServerPlayerEntity serverPlayer) {
            FlashlightManager.tickPlayer(serverPlayer);
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void candyFlashlight$readNbt(NbtCompound nbt, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (nbt.contains("CandyTacticalSlot", 10)) {
            ItemStack stack = ItemStack.fromNbtOrEmpty(self.getRegistryManager(), nbt.getCompound("CandyTacticalSlot"));
            this.candyFlashlight$tacticalInventory.setStack(0, stack);
        } else {
            this.candyFlashlight$tacticalInventory.setStack(0, ItemStack.EMPTY);
        }
        this.candyFlashlight$active = nbt.getBoolean("CandyTacticalActive");
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void candyFlashlight$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        ItemStack equipped = this.candyFlashlight$tacticalInventory.getStack(0);
        if (!equipped.isEmpty()) {
            nbt.put("CandyTacticalSlot", equipped.encode(self.getRegistryManager()));
        }
        nbt.putBoolean("CandyTacticalActive", this.candyFlashlight$active);
    }

    @Inject(method = "dropInventory", at = @At("TAIL"))
    private void candyFlashlight$dropOnDeath(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (!self.getWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) {
            ItemStack equipped = this.candyFlashlight$tacticalInventory.getStack(0);
            if (!equipped.isEmpty()) {
                self.dropItem(equipped, true, false);
                this.candyFlashlight$tacticalInventory.setStack(0, ItemStack.EMPTY);
                this.candyFlashlight$active = false;
            }
        }
        if (!self.getWorld().isClient() && self instanceof ServerPlayerEntity serverPlayer) {
            FlashlightManager.clearPlayer(serverPlayer);
        }
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void candyFlashlight$onCrawlingJump(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (candyFlashlight$isPlayerCrawling(self)) {
            Vec3d vel = self.getVelocity();
            float jumpBoost = self.getJumpBoostVelocityModifier();
            double vy = 0.46D + (double) jumpBoost;

            double vx = vel.x;
            double vz = vel.z;

            double horizontalSpeedSq = vel.x * vel.x + vel.z * vel.z;
            if (horizontalSpeedSq > 0.0004D) {
                float yawRad = self.getYaw() * 0.017453292F;
                double forwardBoost = 0.18D;
                vx -= MathHelper.sin(yawRad) * forwardBoost;
                vz += MathHelper.cos(yawRad) * forwardBoost;
            }

            self.setVelocity(vx, vy, vz);
            self.velocityDirty = true;
        }
    }

    @Unique
    private static boolean candyFlashlight$isPlayerCrawling(PlayerEntity player) {
        if (player.isTouchingWater() || player.isInLava()) return false;
        EntityPose pose = player.getPose();
        return pose == EntityPose.SWIMMING || "CRAWLING".equals(pose.name());
    }
}

