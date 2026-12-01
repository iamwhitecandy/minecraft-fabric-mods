package com.servercandy.medicine.mixin;

import com.servercandy.medicine.CandyMedicineMod;
import com.servercandy.medicine.access.BleedingEntity;
import com.servercandy.medicine.config.CandyMedicineConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements BleedingEntity {
    @Unique
    private final List<Integer> candyMedicine$bleedingWounds = new ArrayList<>();

    @Unique
    private boolean candyMedicine$hadFracture = false;

    @Unique
    private int candyMedicine$customHealTimer = 0;

    @Override
    public void candyMedicine$addBleedingWound(int duration) {
        this.candyMedicine$bleedingWounds.add(duration);
        this.candyMedicine$syncBleedingEffect();
    }

    @Override
    public boolean candyMedicine$removeBleedingWound() {
        if (!this.candyMedicine$bleedingWounds.isEmpty()) {
            int maxIndex = 0;
            int maxDuration = this.candyMedicine$bleedingWounds.get(0);
            for (int i = 1; i < this.candyMedicine$bleedingWounds.size(); i++) {
                int dur = this.candyMedicine$bleedingWounds.get(i);
                if (dur > maxDuration) {
                    maxDuration = dur;
                    maxIndex = i;
                }
            }
            this.candyMedicine$bleedingWounds.remove(maxIndex);
            this.candyMedicine$syncBleedingEffect();
            return true;
        }
        return false;
    }

    @Override
    public int candyMedicine$getBleedingWoundCount() {
        return this.candyMedicine$bleedingWounds.size();
    }

    @Override
    public void candyMedicine$clearBleedingWounds() {
        this.candyMedicine$bleedingWounds.clear();
        LivingEntity entity = (LivingEntity) (Object) this;
        entity.removeStatusEffect(CandyMedicineMod.BLEEDING);
    }

    @Unique
    private void candyMedicine$syncBleedingEffect() {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (this.candyMedicine$bleedingWounds.isEmpty()) {
            if (entity.hasStatusEffect(CandyMedicineMod.BLEEDING)) {
                entity.removeStatusEffect(CandyMedicineMod.BLEEDING);
            }
        } else {
            int maxDuration = 0;
            for (int d : this.candyMedicine$bleedingWounds) {
                if (d > maxDuration) {
                    maxDuration = d;
                }
            }
            int amplifier = this.candyMedicine$bleedingWounds.size() - 1;
            entity.removeStatusEffect(CandyMedicineMod.BLEEDING);
            int effectDuration = CandyMedicineConfig.get().hideBleedingDuration ? StatusEffectInstance.INFINITE : maxDuration;
            entity.addStatusEffect(new StatusEffectInstance(
                    CandyMedicineMod.BLEEDING,
                    effectDuration,
                    amplifier,
                    false,
                    true,
                    true
            ));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void candyMedicine$onTick(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;

        if (!this.candyMedicine$bleedingWounds.isEmpty()) {
            boolean anyExpired = false;
            for (int i = this.candyMedicine$bleedingWounds.size() - 1; i >= 0; i--) {
                int remaining = this.candyMedicine$bleedingWounds.get(i) - 1;
                if (remaining <= 0) {
                    this.candyMedicine$bleedingWounds.remove(i);
                    anyExpired = true;
                } else {
                    this.candyMedicine$bleedingWounds.set(i, remaining);
                }
            }

            if (anyExpired) {
                this.candyMedicine$syncBleedingEffect();
                if (entity instanceof ServerPlayerEntity player && player.isAlive()) {
                    if (this.candyMedicine$bleedingWounds.isEmpty()) {
                        player.sendMessage(
                                Text.translatable("message.candy_medicine.bleeding_healed").formatted(Formatting.GREEN),
                                true
                        );
                    } else {
                        player.sendMessage(
                                Text.translatable("message.candy_medicine.single_wound_healed", this.candyMedicine$bleedingWounds.size()).formatted(Formatting.GREEN),
                                true
                        );
                    }
                }
            }
        }

        if (entity instanceof ServerPlayerEntity player) {
            boolean hasFrac = player.hasStatusEffect(CandyMedicineMod.FRACTURE);
            if (this.candyMedicine$hadFracture && !hasFrac && player.isAlive()) {
                if (!CandyMedicineMod.consumeFractureCuredByItem(player.getUuid())) {
                    player.sendMessage(
                            Text.translatable("message.candy_medicine.fracture_healed").formatted(Formatting.GREEN),
                            true
                    );
                }
            }
            this.candyMedicine$hadFracture = hasFrac;

            if (CandyMedicineConfig.get().fracturePreventSprint && hasFrac && player.isSprinting()) {
                player.setSprinting(false);
            }

            if (player.isAlive() && !player.isCreative() && !player.isSpectator()) {
                CandyMedicineConfig config = CandyMedicineConfig.get();
                if (config.metabolismEnabled) {
                    if (player.age % 20 == 0) {
                        player.getHungerManager().addExhaustion(config.passiveHungerExhaustionPerSecond);
                        com.servercandy.medicine.util.ThirstHelperCompat.addThirstExhaustion(player, config.passiveThirstExhaustionPerSecond);
                    }

                    boolean naturalRegen = player.getWorld().getGameRules().getBoolean(net.minecraft.world.GameRules.NATURAL_REGENERATION);
                    if (naturalRegen && player.canFoodHeal()) {
                        int foodLevel = player.getHungerManager().getFoodLevel();
                        int thirstLevel = com.servercandy.medicine.util.ThirstHelperCompat.getThirst(player);

                        if (foodLevel >= config.minFoodLevelToRegen && thirstLevel >= config.minThirstLevelToRegen) {
                            if (foodLevel >= 18 && thirstLevel >= 18) {
                                // ToughAsNails handles foodLevel >= 18 and thirst >= 18 natively.
                                this.candyMedicine$customHealTimer = 0;
                                if (config.slowRegenIntervalTicks < 80) {
                                    if (player.getHungerManager() instanceof HungerManagerAccessor accessor) {
                                        int timer = accessor.candyMedicine$getFoodTickTimer();
                                        if (timer >= config.slowRegenIntervalTicks && timer < 80) {
                                            accessor.candyMedicine$setFoodTickTimer(80);
                                        }
                                    }
                                }
                            } else {
                                // TAN does not heal below 18. Our custom timer handles range [minLevel, 17]:
                                this.candyMedicine$customHealTimer++;
                                if (this.candyMedicine$customHealTimer >= config.slowRegenIntervalTicks) {
                                    player.heal(1.0F);
                                    player.getHungerManager().addExhaustion(2.0F);
                                    com.servercandy.medicine.util.ThirstHelperCompat.addThirstExhaustion(player, 2.0F);
                                    this.candyMedicine$customHealTimer = 0;
                                }
                            }
                        } else {
                            this.candyMedicine$customHealTimer = 0;
                        }
                    } else {
                        this.candyMedicine$customHealTimer = 0;
                    }
                }
            }
        }
    }

    @Inject(method = "onDeath", at = @At("HEAD"))
    private void candyMedicine$onDeath(DamageSource damageSource, CallbackInfo ci) {
        this.candyMedicine$clearBleedingWounds();
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void candyMedicine$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        if (!this.candyMedicine$bleedingWounds.isEmpty()) {
            int[] array = this.candyMedicine$bleedingWounds.stream().mapToInt(Integer::intValue).toArray();
            nbt.putIntArray("CandyMedicineWounds", array);
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void candyMedicine$readNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("CandyMedicineWounds", NbtElement.INT_ARRAY_TYPE)) {
            this.candyMedicine$bleedingWounds.clear();
            for (int val : nbt.getIntArray("CandyMedicineWounds")) {
                this.candyMedicine$bleedingWounds.add(val);
            }
        }
    }
}
