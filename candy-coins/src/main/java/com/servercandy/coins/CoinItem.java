package com.servercandy.coins;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public class CoinItem extends Item {
    public enum Type {
        IRON, SILVER, GOLD
    }

    private final Type coinType;

    public CoinItem(Settings settings, Type coinType) {
        super(settings);
        this.coinType = coinType;
    }

    public Type getCoinType() {
        return coinType;
    }

    @Override
    public Text getName(ItemStack stack) {
        return switch (this.coinType) {
            case GOLD -> Text.translatable(this.getTranslationKey(stack)).formatted(Formatting.GOLD);
            case SILVER -> Text.translatable(this.getTranslationKey(stack)).formatted(Formatting.WHITE);
            case IRON -> Text.translatable(this.getTranslationKey(stack)).formatted(Formatting.GRAY);
        };
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable(this.getTranslationKey() + ".desc").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.candy_coins.currency_info").formatted(Formatting.DARK_GRAY));
    }
}