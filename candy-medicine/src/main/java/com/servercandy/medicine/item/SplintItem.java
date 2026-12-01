package com.servercandy.medicine.item;

import com.servercandy.medicine.CandyMedicineMod;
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

public class SplintItem extends Item {
    public SplintItem(Settings settings) {
        super(settings);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 80;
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
            boolean curedFracture = false;
            if (user.hasStatusEffect(CandyMedicineMod.FRACTURE)) {
                CandyMedicineMod.markFractureCuredByItem(user.getUuid());
                user.removeStatusEffect(CandyMedicineMod.FRACTURE);
                curedFracture = true;
            }

            world.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
                    SoundCategory.PLAYERS,
                    1.0f,
                    0.8f
            );

            if (user instanceof PlayerEntity player) {
                if (curedFracture) {
                    player.sendMessage(
                            Text.translatable("message.candy_medicine.splint_used_fracture").formatted(Formatting.GREEN),
                            true
                    );
                } else {
                    player.sendMessage(
                            Text.translatable("message.candy_medicine.splint_used").formatted(Formatting.GRAY),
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
