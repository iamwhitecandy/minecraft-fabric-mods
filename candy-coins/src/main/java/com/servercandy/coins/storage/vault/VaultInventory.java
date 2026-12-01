package com.servercandy.coins.storage.vault;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

public class VaultInventory implements Inventory {
    private final PlayerVaultData vaultData;

    public VaultInventory(PlayerVaultData vaultData) {
        this.vaultData = vaultData;
    }

    public PlayerVaultData getVaultData() {
        return vaultData;
    }

    @Override
    public int size() {
        return PlayerVaultData.TOTAL_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : vaultData.getItems()) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        if (slot < 0 || slot >= size()) return ItemStack.EMPTY;
        return vaultData.getItems().get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack result = Inventories.splitStack(vaultData.getItems(), slot, amount);
        if (!result.isEmpty()) {
            markDirty();
        }
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        ItemStack result = Inventories.removeStack(vaultData.getItems(), slot);
        if (!result.isEmpty()) {
            markDirty();
        }
        return result;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        if (slot >= 0 && slot < size()) {
            vaultData.getItems().set(slot, stack);
            markDirty();
        }
    }

    @Override
    public void markDirty() {
        vaultData.markDirty();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return true;
    }

    @Override
    public void clear() {
        vaultData.getItems().clear();
        markDirty();
    }
}
