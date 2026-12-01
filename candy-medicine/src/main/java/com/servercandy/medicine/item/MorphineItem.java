package com.servercandy.medicine.item;

import com.servercandy.medicine.CandyMedicineMod;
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

public class MorphineItem extends Item {
    public MorphineItem(Settings settings) {
        super(settings);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return CandyMedicineConfig.get().morphineUseTimeTicks;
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
            boolean hadFracture = user.hasStatusEffect(CandyMedicineMod.FRACTURE);
            if (hadFracture) {
                CandyMedicineMod.markFractureCuredByItem(user.getUuid());
                user.removeStatusEffect(CandyMedicineMod.FRACTURE);
            }

            world.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.BLOCK_BREWING_STAND_BREW,
                    SoundCategory.PLAYERS,
                    1.0f,
                    1.2f
            );

            if (user instanceof PlayerEntity player) {
                if (hadFracture) {
                    player.sendMessage(
                            Text.translatable("message.candy_medicine.morphine_used_fracture").formatted(Formatting.AQUA),
                            true
                    );
                } else {
                    player.sendMessage(
                            Text.translatable("message.candy_medicine.morphine_used").formatted(Formatting.AQUA),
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
