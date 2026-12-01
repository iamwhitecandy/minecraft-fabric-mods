package com.servercandy.medicine.effect;

import com.servercandy.medicine.CandyMedicineMod;
import com.servercandy.medicine.config.CandyMedicineConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.util.Identifier;

public class FractureStatusEffect extends StatusEffect {
    public FractureStatusEffect() {
        super(StatusEffectCategory.HARMFUL, 0xDCDCDC);

        CandyMedicineConfig config = CandyMedicineConfig.get();

        this.addAttributeModifier(
                EntityAttributes.GENERIC_MOVEMENT_SPEED,
                Identifier.of(CandyMedicineMod.MOD_ID, "fracture_speed"),
                config.fractureSpeedModifier,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );

        this.addAttributeModifier(
                EntityAttributes.GENERIC_JUMP_STRENGTH,
                Identifier.of(CandyMedicineMod.MOD_ID, "fracture_jump"),
                config.fractureJumpModifier,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (CandyMedicineConfig.get().fracturePreventSprint && entity.isSprinting()) {
            entity.setSprinting(false);
        }
        return true;
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }
}
