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
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public abstract class TacticalDeviceItem extends Item {
    public static final int MAX_CHARGE = 12000;

    public TacticalDeviceItem(Settings settings) {
        super(settings.maxCount(1));
    }

    public static boolean hasBattery(ItemStack stack) {
        NbtComponent nbtComponent = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        NbtCompound nbt = nbtComponent.getNbt();
        if (nbt.contains("HasBattery")) {
            return nbt.getBoolean("HasBattery");
        }
        if (nbt.contains("Charge")) {
            return nbt.getInt("Charge") > 0;
        }
        return true;
    }

    public static int getCharge(ItemStack stack) {
        NbtComponent nbtComponent = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        NbtCompound nbt = nbtComponent.getNbt();
        if (nbt.contains("Charge")) {
            return nbt.getInt("Charge");
        }
        return MAX_CHARGE;
    }

    public static void setCharge(ItemStack stack, int charge) {
        charge = Math.clamp(charge, 0, MAX_CHARGE);
        final int finalCharge = charge;
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> {
            nbt.putInt("Charge", finalCharge);
            nbt.putBoolean("HasBattery", true);
        });
    }

    public static void removeBattery(ItemStack stack) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> {
            nbt.putInt("Charge", 0);
            nbt.putBoolean("HasBattery", false);
            nbt.putBoolean("Active", false);
        });
    }

    public static boolean isDeviceActive(ItemStack stack) {
        NbtComponent nbtComponent = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        NbtCompound nbt = nbtComponent.getNbt();
        return nbt.getBoolean("Active");
    }

    public static void setDeviceActive(ItemStack stack, boolean active) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putBoolean("Active", active));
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
    public boolean onClicked(ItemStack stack, ItemStack otherStack, Slot slot, ClickType clickType, PlayerEntity player, StackReference cursorStackReference) {
        if (otherStack.getItem() instanceof BatteryItem) {
            if (clickType == ClickType.RIGHT || clickType == ClickType.LEFT) {
                int battCharge = BatteryItem.getCharge(otherStack);
                if (battCharge <= 0) {
                    if (player.getWorld().isClient()) {
                        player.sendMessage(Text.literal("§cЭта батарейка полностью разряжена (0%)!"), true);
                    }
                    return true;
                }

                if (hasBattery(stack)) {
                    int currentCharge = getCharge(stack);
                    if (currentCharge >= MAX_CHARGE) {
                        if (player.getWorld().isClient()) {
                            player.sendMessage(Text.literal("§eФонарик уже полностью заряжен!"), true);
                        }
                        return true;
                    }

                    // Eject old battery with its remaining charge back to player
                    if (currentCharge > 0 && !player.getWorld().isClient()) {
                        ItemStack oldBatt = new ItemStack(ModItems.BATTERY);
                        BatteryItem.setCharge(oldBatt, currentCharge);
                        player.getInventory().offerOrDrop(oldBatt);
                    }
                }

                setCharge(stack, battCharge);
                otherStack.decrement(1);
                if (otherStack.isEmpty()) {
                    cursorStackReference.set(ItemStack.EMPTY);
                }

                player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), 1.0f, 1.5f);
                if (player.getWorld().isClient()) {
                    int percent = Math.round((float) battCharge * 100.0f / (float) MAX_CHARGE);
                    player.sendMessage(Text.literal("§aБатарейка установлена! Заряд: " + percent + "%"), true);
                }
                return true;
            }
        }

        if (otherStack.isEmpty() && clickType == ClickType.RIGHT) {
            if (hasBattery(stack)) {
                int remainingCharge = getCharge(stack);
                removeBattery(stack);

                ItemStack extractedBattery = new ItemStack(ModItems.BATTERY);
                BatteryItem.setCharge(extractedBattery, remainingCharge);
                cursorStackReference.set(extractedBattery);

                player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), 0.8f, 0.8f);
                if (player.getWorld().isClient()) {
                    int percent = Math.round((float) remainingCharge * 100.0f / (float) MAX_CHARGE);
                    player.sendMessage(Text.literal("§eБатарейка извлечена! Оставшийся заряд: " + percent + "%"), true);
                }
                return true;
            } else {
                if (player.getWorld().isClient()) {
                    player.sendMessage(Text.literal("§cВ приборе нет батарейки!"), true);
                }
                return true;
            }
        }

        return super.onClicked(stack, otherStack, slot, clickType, player, cursorStackReference);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        ItemStack offhand = player.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);

        // In-world: If holding a battery in offhand, right-click charges the flashlight
        if (offhand.getItem() instanceof BatteryItem) {
            int battCharge = BatteryItem.getCharge(offhand);
            if (battCharge <= 0) {
                if (world.isClient()) {
                    player.sendMessage(Text.literal("§cЭта батарейка полностью разряжена (0%)!"), true);
                }
                return TypedActionResult.fail(stack);
            }

            if (!world.isClient()) {
                if (hasBattery(stack) && getCharge(stack) > 0) {
                    ItemStack oldBatt = new ItemStack(ModItems.BATTERY);
                    BatteryItem.setCharge(oldBatt, getCharge(stack));
                    player.getInventory().offerOrDrop(oldBatt);
                }
                setCharge(stack, battCharge);
                offhand.decrement(1);
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.PLAYERS, 1.0f, 1.5f);
                int percent = Math.round((float) battCharge * 100.0f / (float) MAX_CHARGE);
                player.sendMessage(Text.literal("§aБатарейка установлена! Заряд: " + percent + "%"), true);
            }
            return TypedActionResult.success(stack, world.isClient());
        }

        // In-world: Sneak + Right Click unloads the battery
        if (player.isSneaking()) {
            if (hasBattery(stack)) {
                if (!world.isClient()) {
                    int remainingCharge = getCharge(stack);
                    removeBattery(stack);
                    ItemStack extractedBattery = new ItemStack(ModItems.BATTERY);
                    BatteryItem.setCharge(extractedBattery, remainingCharge);
                    player.getInventory().offerOrDrop(extractedBattery);
                    world.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.PLAYERS, 0.8f, 0.8f);
                    int percent = Math.round((float) remainingCharge * 100.0f / (float) MAX_CHARGE);
                    player.sendMessage(Text.literal("§eБатарейка извлечена! Оставшийся заряд: " + percent + "%"), true);
                }
                return TypedActionResult.success(stack, world.isClient());
            } else {
                if (world.isClient()) {
                    player.sendMessage(Text.literal("§cВ приборе нет батарейки!"), true);
                }
                return TypedActionResult.fail(stack);
            }
        }

        return super.use(world, player, hand);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int charge = getCharge(stack);
        int percent = Math.round((float) charge * 100.0f / (float) MAX_CHARGE);
        int totalSeconds = charge / 20;
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;

        if (!hasBattery(stack) || charge <= 0) {
            tooltip.add(Text.literal("§c⚡ Батарея: Отсутствует или разряжена (0%)"));
        } else {
            Formatting color = percent > 50 ? Formatting.GREEN : (percent > 20 ? Formatting.YELLOW : Formatting.RED);
            tooltip.add(Text.translatable("tooltip.candy_flashlight.battery_charge", percent, String.format("%02d:%02d", mins, secs)).formatted(color));
        }

        boolean active = isDeviceActive(stack);
        if (active) {
            tooltip.add(Text.translatable("tooltip.candy_flashlight.status_on").formatted(Formatting.AQUA));
        } else {
            tooltip.add(Text.translatable("tooltip.candy_flashlight.status_off").formatted(Formatting.GRAY));
        }

        tooltip.add(Text.translatable("tooltip.candy_flashlight.hint_toggle").formatted(Formatting.DARK_GRAY));
        tooltip.add(Text.literal("§7[ПКМ/ЛКМ батарейкой в инвентаре — вставить]").formatted(Formatting.DARK_GRAY));
        tooltip.add(Text.literal("§7[ПКМ пустым курсором в инвентаре — извлечь батарейку]").formatted(Formatting.DARK_GRAY));
        super.appendTooltip(stack, context, tooltip, type);
    }
}
