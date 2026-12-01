package com.servercandy.car.item;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.entity.DayzCarEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.List;

public class FuelCanisterItem extends Item {
    public static final int MAX_FUEL = 2000;

    public FuelCanisterItem(Settings settings) {
        super(settings.maxDamage(MAX_FUEL).maxCount(1));
    }

    public static int getFuel(ItemStack stack) {
        return Math.max(0, MAX_FUEL - stack.getDamage());
    }

    public static void setFuel(ItemStack stack, int fuel) {
        int clamped = Math.max(0, Math.min(MAX_FUEL, fuel));
        stack.setDamage(MAX_FUEL - clamped);
    }

    public static int drainFuel(ItemStack stack, int amount) {
        int current = getFuel(stack);
        int toDrain = Math.min(current, amount);
        setFuel(stack, current - toDrain);
        return toDrain;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int fuel = getFuel(stack);
        tooltip.add(Text.translatable("tooltip.candy_car.fuel", fuel, MAX_FUEL).formatted(Formatting.YELLOW));
        tooltip.add(Text.translatable("tooltip.candy_car.fuel_usage").formatted(Formatting.GRAY));
    }
}
