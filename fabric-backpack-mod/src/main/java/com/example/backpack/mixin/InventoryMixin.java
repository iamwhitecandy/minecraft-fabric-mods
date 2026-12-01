package com.example.backpack.mixin;

import com.example.backpack.item.BackpackTier;
import com.example.backpack.player.BackpackPlayerAccess;
import com.example.backpack.screen.BackpackSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Блокирует поиск свободных слотов и добавление предметов в заблокированные строки инвентаря,
 * а также принудительно выбрасывает любые предметы, оказавшиеся в заблокированных строках.
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {

    @Shadow @Final public Player player;
    @Shadow @Final public NonNullList<ItemStack> items;
    @Shadow public int selected;
    @Shadow public abstract ItemStack getItem(int slot);

    @Unique
    private boolean backpack_hasSpace(ItemStack existing, ItemStack incoming) {
        return !existing.isEmpty()
                && ItemStack.isSameItemSameComponents(existing, incoming)
                && existing.isStackable()
                && existing.getCount() < existing.getMaxStackSize();
    }

    /**
     * Блокирует поиск свободного слота среди заблокированных ячеек при автоподборе и выдаче.
     */
    @Inject(method = "getFreeSlot", at = @At("HEAD"), cancellable = true)
    private void getUnlockedFreeSlot(CallbackInfoReturnable<Integer> cir) {
        ItemStack equipped = ((BackpackPlayerAccess) this.player).backpack_getSlotInventory().getItem(0);
        for (int i = 0; i < this.items.size(); i++) {
            if (this.items.get(i).isEmpty() && !BackpackTier.isInventorySlotLocked(i, equipped)) {
                cir.setReturnValue(i);
                return;
            }
        }
        cir.setReturnValue(-1);
    }

    /**
     * Блокирует поиск слота с оставшимся местом среди заблокированных ячеек.
     */
    @Inject(method = "getSlotWithRemainingSpace", at = @At("HEAD"), cancellable = true)
    private void getUnlockedSlotWithRemainingSpace(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        ItemStack equipped = ((BackpackPlayerAccess) this.player).backpack_getSlotInventory().getItem(0);
        if (backpack_hasSpace(this.getItem(this.selected), stack)) {
            cir.setReturnValue(this.selected);
            return;
        }
        if (backpack_hasSpace(this.getItem(40), stack)) {
            cir.setReturnValue(40);
            return;
        }
        for (int i = 0; i < this.items.size(); i++) {
            if (!BackpackTier.isInventorySlotLocked(i, equipped) && backpack_hasSpace(this.items.get(i), stack)) {
                cir.setReturnValue(i);
                return;
            }
        }
        cir.setReturnValue(-1);
    }

    /**
     * Блокирует прямое добавление в конкретный слот, если строка заблокирована рюкзаком.
     */
    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void blockLockedSlotInsert(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot < 9 || slot > 35) return;

        ItemStack equipped = ((BackpackPlayerAccess) this.player).backpack_getSlotInventory().getItem(0);
        if (BackpackTier.isInventorySlotLocked(slot, equipped)) {
            cir.setReturnValue(false);
        }
    }

    /**
     * На каждый тик инвентаря проверяет, чтобы ни в одной заблокированной строке не было предметов.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void enforceNoLockedItemsOnTick(CallbackInfo ci) {
        BackpackSlot.enforceNoLockedItems(this.player);
    }
}
