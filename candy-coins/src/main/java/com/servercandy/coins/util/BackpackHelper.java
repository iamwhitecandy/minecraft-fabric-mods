package com.servercandy.coins.util;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Reflection-based helper to integrate with the backpack mod (com.example.backpack).
 * Zero compile-time dependency, completely crash-safe.
 */
public class BackpackHelper {

    public static boolean isBackpack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        return id != null && "backpack".equalsIgnoreCase(id.getNamespace());
    }

    public static boolean isBackpackEquipped(ServerPlayerEntity player) {
        if (player == null) return false;
        try {
            Class<?> accessClass = Class.forName("com.example.backpack.player.BackpackPlayerAccess");
            if (accessClass.isInstance(player)) {
                Object invObj = accessClass.getMethod("backpack_getSlotInventory").invoke(player);
                if (invObj instanceof Inventory inv) {
                    return !inv.getStack(0).isEmpty();
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    /**
     * Attempts to equip a backpack on the player if their backpack slot is currently empty.
     * @return true if the backpack was equipped; false if slot was occupied or mod not found.
     */
    public static boolean tryEquipBackpack(ServerPlayerEntity player, ItemStack backpackStack) {
        if (player == null || backpackStack == null || backpackStack.isEmpty()) return false;
        if (!isBackpack(backpackStack)) return false;

        try {
            Class<?> accessClass = Class.forName("com.example.backpack.player.BackpackPlayerAccess");
            if (accessClass.isInstance(player)) {
                Object invObj = accessClass.getMethod("backpack_getSlotInventory").invoke(player);
                if (invObj instanceof Inventory inv) {
                    if (inv.getStack(0).isEmpty()) {
                        inv.setStack(0, backpackStack.copy());
                        player.playSoundToPlayer(SoundEvents.ITEM_ARMOR_EQUIP_GENERIC.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                        player.sendMessage(Text.literal("§a🎒 Рюкзак был автоматически надет на вашу спину!"), false);
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    /**
     * Delivers an item to the player. If it's an unequipped backpack, equips it directly.
     */
    public static void deliverOrEquip(ServerPlayerEntity player, ItemStack item) {
        if (player == null || item == null || item.isEmpty()) return;

        if (isBackpack(item)) {
            if (tryEquipBackpack(player, item)) {
                return;
            }
        }

        player.getInventory().offerOrDrop(item.copy());
    }
}
