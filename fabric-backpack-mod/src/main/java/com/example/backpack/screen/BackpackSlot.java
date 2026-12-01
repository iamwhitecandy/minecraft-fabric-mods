package com.example.backpack.screen;

import com.example.backpack.item.BackpackItem;
import com.example.backpack.item.BackpackTier;
import com.example.backpack.player.BackpackPlayerAccess;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Кастомный слот для рюкзака в инвентаре.
 * Гарантирует, что при любых изменениях (снятие, замена на меньший):
 * 1. Предметы из блокируемых строк сначала автоматически складываются в оставшиеся свободные разрешенные слоты (хотбар/открытые строки).
 * 2. Если места нет — аккуратно выбрасываются под ноги с сокращенной дистанцией.
 */
public class BackpackSlot extends Slot {

    private final Player player;

    public BackpackSlot(SimpleContainer inventory, Player player, int x, int y) {
        super(inventory, 0, x, y);
        this.player = player;
    }

    /** Только предметы BackpackItem принимаются в этот слот. */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return stack.getItem() instanceof BackpackItem;
    }

    @Override
    public void onTake(Player player, ItemStack stack) {
        super.onTake(player, stack);
        enforceNoLockedItems(player);
    }

    @Override
    public void set(ItemStack newStack) {
        super.set(newStack);
        enforceNoLockedItems(player);
    }

    @Override
    public void setByPlayer(ItemStack newStack) {
        super.setByPlayer(newStack);
        enforceNoLockedItems(player);
    }

    /**
     * Проверяет все слоты инвентаря игрока.
     * Если какой-либо предмет оказался в заблокированной строке:
     * 1. Сначала пытается сложить в свободные слоты хотбара или открытых строк.
     * 2. Излишки сбрасывает прямо под ноги без разлета.
     */
    public static void enforceNoLockedItems(Player player) {
        if (player == null || player.level().isClientSide()) return;
        ItemStack equipped = ((BackpackPlayerAccess) player).backpack_getSlotInventory().getItem(0);
        Inventory inv = player.getInventory();
        int unlockedRows = BackpackTier.getUnlockedRows(equipped);

        for (int row = unlockedRows; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int slot = 9 + row * 9 + col;
                ItemStack stack = inv.getItem(slot);
                if (!stack.isEmpty()) {
                    tryStowOrDrop(player, inv, slot, unlockedRows);
                }
            }
        }
    }

    /**
     * Пытается переложить предмет в доступные слоты (хотбар и открытые строки),
     * а если места нет — выбрасывает под ноги с уменьшенной в 2.5 раза дистанцией.
     */
    private static void tryStowOrDrop(Player player, Inventory inv, int fromSlot, int unlockedRows) {
        ItemStack stack = inv.getItem(fromSlot);
        if (stack.isEmpty()) return;

        int maxUnlockedSlot = 9 + unlockedRows * 9;

        // Хотбар (0..8)
        for (int i = 0; i < 9 && !stack.isEmpty(); i++) {
            mergeInto(inv, i, stack);
        }
        // Разблокированные строки (9..maxUnlockedSlot-1)
        for (int i = 9; i < maxUnlockedSlot && !stack.isEmpty(); i++) {
            mergeInto(inv, i, stack);
        }

        for (int i = 0; i < 9 && !stack.isEmpty(); i++) {
            if (inv.getItem(i).isEmpty()) {
                inv.setItem(i, stack.copy());
                stack.setCount(0);
            }
        }
        for (int i = 9; i < maxUnlockedSlot && !stack.isEmpty(); i++) {
            if (inv.getItem(i).isEmpty()) {
                inv.setItem(i, stack.copy());
                stack.setCount(0);
            }
        }

        if (!stack.isEmpty()) {
            dropCompact(player, stack.copy());
        }

        inv.setItem(fromSlot, ItemStack.EMPTY);
    }

    private static void mergeInto(Inventory inv, int targetSlot, ItemStack incoming) {
        ItemStack target = inv.getItem(targetSlot);
        if (!target.isEmpty() && ItemStack.isSameItemSameComponents(target, incoming) && target.isStackable()) {
            int space = target.getMaxStackSize() - target.getCount();
            if (space > 0) {
                int move = Math.min(space, incoming.getCount());
                target.grow(move);
                incoming.shrink(move);
            }
        }
    }

    /**
     * Выбрасывает предмет вокруг игрока с комфортным сбалансированным радиусом разлёта.
     */
    private static void dropCompact(Player player, ItemStack stack) {
        if (stack.isEmpty() || player.level().isClientSide()) return;
        double y = player.getY() + 0.3;
        ItemEntity entity = new ItemEntity(player.level(), player.getX(), y, player.getZ(), stack);
        entity.setPickUpDelay(40);
        float angle = player.getRandom().nextFloat() * ((float) Math.PI * 2F);
        float speed = 0.05F + player.getRandom().nextFloat() * 0.12F;
        entity.setDeltaMovement(-Math.sin(angle) * speed, 0.12, Math.cos(angle) * speed);
        player.level().addFreshEntity(entity);
    }
}
