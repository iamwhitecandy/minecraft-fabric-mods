package com.servercandy.medicine.item;

import com.servercandy.medicine.CandyMedicineMod;
import com.servercandy.medicine.access.BleedingEntity;
import com.servercandy.medicine.config.CandyMedicineConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

public class BandageItem extends Item {
    public BandageItem(Settings settings) {
        super(settings);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return CandyMedicineConfig.get().bandageUseTimeTicks;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient()) {
            boolean curedWound = false;
            int remainingWounds = 0;

            if (user instanceof BleedingEntity bleedingEntity) {
                curedWound = bleedingEntity.candyMedicine$removeBleedingWound();
                remainingWounds = bleedingEntity.candyMedicine$getBleedingWoundCount();
            } else if (user.hasStatusEffect(CandyMedicineMod.BLEEDING)) {
                user.removeStatusEffect(CandyMedicineMod.BLEEDING);
                curedWound = true;
            }

            user.heal(CandyMedicineConfig.get().bandageHealAmount);

            world.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
                    SoundCategory.PLAYERS,
                    1.0f,
                    1.0f
            );

            if (user instanceof PlayerEntity player) {
                if (curedWound) {
                    if (remainingWounds > 0) {
                        player.sendMessage(
                                Text.translatable("message.candy_medicine.bandage_reduced", remainingWounds).formatted(Formatting.YELLOW),
                                true
                        );
                    } else {
                        player.sendMessage(
                                Text.translatable("message.candy_medicine.bandage_used_bleeding").formatted(Formatting.GREEN),
                                true
                        );
                    }
                } else {
                    player.sendMessage(
                            Text.translatable("message.candy_medicine.bandage_used").formatted(Formatting.GREEN),
                            true
                    );
                }

                if (!player.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
            }
        }
        return stack;
    }
}
