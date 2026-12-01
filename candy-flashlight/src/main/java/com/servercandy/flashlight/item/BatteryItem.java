package com.servercandy.flashlight.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;

import java.util.List;

public class BatteryItem extends Item {
    public static final int MAX_CHARGE = TacticalDeviceItem.MAX_CHARGE;

    public BatteryItem(Settings settings) {
        super(settings.maxCount(16));
    }

    public static int getCharge(ItemStack stack) {
        NbtComponent nbtComponent = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        NbtCompound nbt = nbtComponent.getNbt();
        if (nbt.contains("Charge")) {
            return nbt.getInt("Charge");
        }
        return MAX_CHARGE; // Default fresh battery is 100% full
    }

    public static void setCharge(ItemStack stack, int charge) {
        charge = Math.clamp(charge, 0, MAX_CHARGE);
        final int finalCharge = charge;
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putInt("Charge", finalCharge));
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return getCharge(stack) < MAX_CHARGE;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        int charge = getCharge(stack);
        return Math.round((float) charge * 13.0f / (float) MAX_CHARGE);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        float ratio = (float) getCharge(stack) / (float) MAX_CHARGE;
        if (ratio > 0.5f) {
            return 0x55FF55;
        } else if (ratio > 0.2f) {
            return 0xFFFF55;
        } else {
            return 0xFF5555;
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int charge = getCharge(stack);
        int percent = Math.round((float) charge * 100.0f / (float) MAX_CHARGE);
        int totalSeconds = charge / 20;
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;

        if (charge <= 0) {
            tooltip.add(Text.literal("§c⚡ Заряд: 0% (Разряжена)"));
        } else {
            Formatting color = percent > 50 ? Formatting.GREEN : (percent > 20 ? Formatting.YELLOW : Formatting.RED);
            tooltip.add(Text.translatable("tooltip.candy_flashlight.battery_charge", percent, String.format("%02d:%02d", mins, secs)).formatted(color));
        }

        tooltip.add(Text.translatable("tooltip.candy_flashlight.battery_desc").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("§7[ПКМ/ЛКМ по фонарику в инвентаре для зарядки]").formatted(Formatting.DARK_GREEN));
        super.appendTooltip(stack, context, tooltip, type);
    }

    @Override
    public boolean onClicked(ItemStack stack, ItemStack otherStack, Slot slot, ClickType clickType, PlayerEntity player, StackReference cursorStackReference) {
        if (otherStack.getItem() instanceof TacticalDeviceItem) {
            if (clickType == ClickType.RIGHT || clickType == ClickType.LEFT) {
                int battCharge = getCharge(stack);
                if (battCharge <= 0) {
                    if (player.getWorld().isClient()) {
                        player.sendMessage(Text.literal("§cЭта батарейка полностью разряжена (0%)!"), true);
                    }
                    return true;
                }

                if (TacticalDeviceItem.hasBattery(otherStack)) {
                    int currentCharge = TacticalDeviceItem.getCharge(otherStack);
                    if (currentCharge >= MAX_CHARGE) {
                        if (player.getWorld().isClient()) {
                            player.sendMessage(Text.literal("§eФонарик уже полностью заряжен!"), true);
                        }
                        return true;
                    }

                    if (currentCharge > 0 && !player.getWorld().isClient()) {
                        ItemStack oldBatt = new ItemStack(ModItems.BATTERY);
                        setCharge(oldBatt, currentCharge);
                        player.getInventory().offerOrDrop(oldBatt);
                    }
                }

                TacticalDeviceItem.setCharge(otherStack, battCharge);
                stack.decrement(1);

                player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), 1.0f, 1.5f);
                if (player.getWorld().isClient()) {
                    int percent = Math.round((float) battCharge * 100.0f / (float) MAX_CHARGE);
                    player.sendMessage(Text.literal("§aБатарейка установлена! Заряд: " + percent + "%"), true);
                }
                return true;
            }
        }
        return super.onClicked(stack, otherStack, slot, clickType, player, cursorStackReference);
    }
}
