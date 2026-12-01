package com.example.backpack.item;

import net.minecraft.world.item.ItemStack;

public enum BackpackTier {
    SMALL(1),
    MEDIUM(2),
    LARGE(3);

    private final int rows;

    BackpackTier(int rows) {
        this.rows = rows;
    }

    public int getRows() {
        return rows;
    }

    /** Возвращает кол-во разблокированных строк (0 = нет рюкзака). */
    public static int getUnlockedRows(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BackpackItem item)) return 0;
        return item.getTier().getRows();
    }

    /**
     * Является ли данный слот PlayerInventory заблокированным?
     * Заблокированные слоты: indices 9-35 (3 ряда основного инвентаря).
     * Незаблокированные: hotbar (0-8) и все слоты снаряжения.
     */
    public static boolean isInventorySlotLocked(int inventorySlot, ItemStack equipped) {
        if (inventorySlot < 9 || inventorySlot > 35) return false;
        int row = (inventorySlot - 9) / 9; // ряд 0, 1 или 2
        return row >= getUnlockedRows(equipped);
    }

    /**
     * Является ли данный слот InventoryMenu (PlayerScreenHandler) заблокированным?
     * Слоты 9-35 хэндлера = основной инвентарь.
     */
    public static boolean isMenuSlotLocked(int menuSlot, ItemStack equipped) {
        if (menuSlot < 9 || menuSlot > 35) return false;
        int row = (menuSlot - 9) / 9;
        return row >= getUnlockedRows(equipped);
    }
}
