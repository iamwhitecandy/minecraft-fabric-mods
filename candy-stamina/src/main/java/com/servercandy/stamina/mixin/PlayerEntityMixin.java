package com.servercandy.stamina.mixin;

import com.servercandy.stamina.config.StaminaConfig;
import com.servercandy.stamina.data.PlayerStaminaAccess;
import com.servercandy.stamina.network.StaminaSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin extends LivingEntity implements PlayerStaminaAccess {
    @Unique
    private float candyStamina$stamina = 100.0f;

    @Unique
    private boolean candyStamina$exhausted = false;

    @Unique
    private int candyStamina$regenDelay = 0;

    @Unique
    private int candyStamina$syncTimer = 0;

    @Unique
    private float candyStamina$lastSyncedStamina = 100.0f;

    protected PlayerEntityMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    public float candyStamina$getStamina() {
        return this.candyStamina$stamina;
    }

    @Override
    public void candyStamina$setStamina(float stamina) {
        this.candyStamina$stamina = Math.clamp(stamina, 0.0f, StaminaConfig.get().maxStamina);
        if (this.candyStamina$stamina <= 0.0f) {
            this.candyStamina$exhausted = true;
        } else if (this.candyStamina$exhausted && this.candyStamina$stamina >= StaminaConfig.get().minStaminaToSprint) {
            this.candyStamina$exhausted = false;
        }
    }

    @Override
    public boolean candyStamina$consumeStamina(float amount) {
        if (this.candyStamina$stamina <= 0.0f) {
            this.candyStamina$exhausted = true;
            return false;
        }
        this.candyStamina$stamina = Math.max(0.0f, this.candyStamina$stamina - amount);
        this.candyStamina$regenDelay = StaminaConfig.get().regenDelayTicks;
        if (this.candyStamina$stamina <= 0.0f) {
            this.candyStamina$exhausted = true;
            this.setSprinting(false);
        }
        return true;
    }

    @Override
    public boolean candyStamina$isExhausted() {
        return this.candyStamina$exhausted;
    }

    @Override
    public void candyStamina$setExhausted(boolean exhausted) {
        this.candyStamina$exhausted = exhausted;
    }

    @Override
    public int candyStamina$getRegenDelay() {
        return this.candyStamina$regenDelay;
    }

    @Override
    public void candyStamina$setRegenDelay(int delay) {
        this.candyStamina$regenDelay = delay;
    }

    @Override
    public boolean candyStamina$canJump() {
        return !this.candyStamina$exhausted && this.candyStamina$stamina >= StaminaConfig.get().minStaminaToJump;
    }

    @Override
    public boolean candyStamina$canSprint() {
        return !this.candyStamina$exhausted && this.candyStamina$stamina >= StaminaConfig.get().minStaminaToSprint;
    }

    @Override
    public boolean candyStamina$canPunch() {
        return !this.candyStamina$exhausted && this.candyStamina$stamina >= StaminaConfig.get().minStaminaToPunch;
    }

    @Inject(method = "jump", at = @At("HEAD"), cancellable = true)
    private void candyStamina$onJump(CallbackInfo ci) {
        StaminaConfig config = StaminaConfig.get();
        if (!this.candyStamina$canJump()) {
            ci.cancel();
            return;
        }

        candyStamina$consumeStamina(config.jumpCost);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void candyStamina$onAttack(Entity target, CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (target == null || !target.isAttackable() || player.isCreative() || player.isSpectator()) {
            return;
        }

        ItemStack stack = this.getMainHandStack();
        if (StaminaConfig.isItemExcluded(stack)) {
            return; // Never interfere with excluded weapons/items
        }

        StaminaConfig config = StaminaConfig.get();
        boolean isHand = stack.isEmpty();

        if (isHand || !config.onlyEmptyHandPunch) {
            if (!this.candyStamina$canPunch()) {
                // Out of stamina / exhausted: attack cancelled (deals no damage)
                ci.cancel();
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void candyStamina$onTick(CallbackInfo ci) {
        StaminaConfig config = StaminaConfig.get();

        if (this.isSprinting()) {
            float sprintDrainPerTick = config.sprintDrainPerSecond / 20.0f;
            this.candyStamina$consumeStamina(sprintDrainPerTick);
            if (this.candyStamina$stamina <= 0.0f) {
                this.setSprinting(false);
                this.candyStamina$exhausted = true;
            }
        } else {
            // Not sprinting: handle delay and regeneration
            if (this.candyStamina$regenDelay > 0) {
                this.candyStamina$regenDelay--;
            } else if (this.candyStamina$stamina < config.maxStamina) {
                // Standing still or sneaking regenerates faster
                boolean isResting = this.getVelocity().horizontalLengthSquared() < 0.001 || this.isSneaking();
                float rate = isResting ? (config.restRegenRatePerSecond / 20.0f) : (config.regenRatePerSecond / 20.0f);
                this.candyStamina$stamina = Math.min(config.maxStamina, this.candyStamina$stamina + rate);

                // Recover from exhaustion when threshold reached
                if (this.candyStamina$exhausted && this.candyStamina$stamina >= config.minStaminaToSprint) {
                    this.candyStamina$exhausted = false;
                }
            }
        }

        if (this.candyStamina$exhausted && this.isSprinting()) {
            this.setSprinting(false);
        }

        if (!this.getWorld().isClient() && (Object) this instanceof ServerPlayerEntity serverPlayer) {
            this.candyStamina$syncTimer++;
            boolean significantChange = Math.abs(this.candyStamina$stamina - this.candyStamina$lastSyncedStamina) >= 1.0f;
            if (this.candyStamina$syncTimer >= 5 || significantChange) {
                this.candyStamina$syncTimer = 0;
                this.candyStamina$lastSyncedStamina = this.candyStamina$stamina;
                ServerPlayNetworking.send(serverPlayer, new StaminaSyncPayload(
                        this.candyStamina$stamina,
                        config.maxStamina,
                        this.candyStamina$exhausted
                ));
            }
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void candyStamina$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        nbt.putFloat("CandyStamina", this.candyStamina$stamina);
        nbt.putBoolean("CandyExhausted", this.candyStamina$exhausted);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void candyStamina$readNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("CandyStamina")) {
            this.candyStamina$stamina = nbt.getFloat("CandyStamina");
        }
        if (nbt.contains("CandyExhausted")) {
            this.candyStamina$exhausted = nbt.getBoolean("CandyExhausted");
        }
    }
}
