package com.servercandy.medicine.effect;

import com.servercandy.medicine.CandyMedicineMod;
import com.servercandy.medicine.config.CandyMedicineConfig;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;

public class BleedingStatusEffect extends StatusEffect {
    public BleedingStatusEffect() {
        super(StatusEffectCategory.HARMFUL, 0x990000);
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity.getWorld() instanceof ServerWorld serverWorld) {
            var registry = serverWorld.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE);
            DamageSource source = (registry != null)
                    ? new DamageSource(registry.entryOf(CandyMedicineMod.BLEEDING_DAMAGE_TYPE))
                    : entity.getDamageSources().generic();

            float damage = CandyMedicineConfig.get().bleedingDamagePerWound * (amplifier + 1);
            entity.damage(source, damage);

            int particleCount = 4 + (amplifier * 3);
            serverWorld.spawnParticles(
                    new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.getDefaultState()),
                    entity.getX(),
                    entity.getY() + entity.getHeight() * 0.4,
                    entity.getZ(),
                    particleCount,
                    0.15,
                    0.2,
                    0.15,
                    0.05
            );
        }
        return true;
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        int interval = Math.max(1, CandyMedicineConfig.get().bleedingDamageIntervalTicks);
        return duration % interval == 0;
    }
}
