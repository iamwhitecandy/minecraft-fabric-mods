package com.servercandy.coins.storage.vault;

import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;

import java.util.UUID;

public class PlayerVaultData {
    public static final int TOTAL_ROWS = 5;
    public static final int SLOTS_PER_ROW = 9;
    public static final int TOTAL_SLOTS = TOTAL_ROWS * SLOTS_PER_ROW;

    private final UUID playerUuid;
    private final DefaultedList<ItemStack> items;
    private final long[] rowExpiries; // index 0 is permanent (-1), 1..4 are epoch millis
    private boolean dirty = false;

    public PlayerVaultData(UUID playerUuid) {
        this.playerUuid = playerUuid;
        DefaultedList<ItemStack> list;
        try {
            list = DefaultedList.ofSize(TOTAL_SLOTS, ItemStack.EMPTY);
        } catch (Throwable t) {
            list = DefaultedList.of();
        }
        this.items = list;
        this.rowExpiries = new long[TOTAL_ROWS];
        this.rowExpiries[0] = -1L; // Free base tier
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public DefaultedList<ItemStack> getItems() {
        return items;
    }

    public long[] getRowExpiries() {
        return rowExpiries;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public boolean isRowUnlocked(int row) {
        if (row == 0) return true;
        if (row < 0 || row >= TOTAL_ROWS) return false;
        return rowExpiries[row] > System.currentTimeMillis();
    }

    public boolean isRowFrozen(int row) {
        if (row == 0) return false;
        return !isRowUnlocked(row);
    }

    public long getRowExpiry(int row) {
        if (row < 0 || row >= TOTAL_ROWS) return 0L;
        return rowExpiries[row];
    }

    public void extendRow(int row, int durationDays) {
        if (row <= 0 || row >= TOTAL_ROWS) return;
        long now = System.currentTimeMillis();
        long addMillis = (long) durationDays * 24L * 60L * 60L * 1000L;
        if (rowExpiries[row] > now) {
            rowExpiries[row] += addMillis;
        } else {
            rowExpiries[row] = now + addMillis;
        }
        markDirty();
    }

    public void setRowExpiry(int row, long timestamp) {
        if (row <= 0 || row >= TOTAL_ROWS) return;
        this.rowExpiries[row] = timestamp;
        markDirty();
    }

    public NbtCompound toNbt(RegistryWrapper.WrapperLookup registries) {
        NbtCompound nbt = new NbtCompound();
        nbt.putUuid("PlayerUuid", playerUuid);
        Inventories.writeNbt(nbt, items, registries);

        for (int i = 1; i < TOTAL_ROWS; i++) {
            nbt.putLong("RowExpiry_" + i, rowExpiries[i]);
        }
        return nbt;
    }

    public void fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        items.clear();
        Inventories.readNbt(nbt, items, registries);

        rowExpiries[0] = -1L;
        for (int i = 1; i < TOTAL_ROWS; i++) {
            if (nbt.contains("RowExpiry_" + i)) {
                rowExpiries[i] = nbt.getLong("RowExpiry_" + i);
            } else {
                rowExpiries[i] = 0L;
            }
        }
        dirty = false;
    }
}
