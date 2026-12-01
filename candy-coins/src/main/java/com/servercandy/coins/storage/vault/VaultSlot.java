package com.servercandy.coins.storage.vault;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

public class VaultSlot extends Slot {
    private final PlayerVaultData vaultData;
    private final boolean isAdmin;
    private final int rowIndex;

    public VaultSlot(Inventory inventory, int index, int x, int y, PlayerVaultData vaultData, boolean isAdmin) {
        super(inventory, index, x, y);
        this.vaultData = vaultData;
        this.isAdmin = isAdmin;
        this.rowIndex = index / PlayerVaultData.SLOTS_PER_ROW;
    }

    public int getRowIndex() {
        return rowIndex;
    }

    public boolean isLocked() {
        if (isAdmin) return false;
        if (rowIndex == 0) return false;
        return !vaultData.isRowUnlocked(rowIndex);
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        if (isAdmin) return true;
        if (rowIndex == 0) return true;
        return vaultData.isRowUnlocked(rowIndex); // Freeze mode: block deposit if locked/expired
    }

    @Override
    public boolean canTakeItems(PlayerEntity playerEntity) {
        // In freeze mode, players can always withdraw their items from any slot
        return true;
    }
}
