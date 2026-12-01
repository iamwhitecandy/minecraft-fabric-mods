package com.example.backpack.mixin;

import com.example.backpack.item.BackpackItem;
import com.example.backpack.item.BackpackTier;
import com.example.backpack.player.BackpackPlayerAccess;
import com.example.backpack.screen.BackpackSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Добавляет слот рюкзака к InventoryMenu и обрабатывает быстрый перенос (Shift-клик).
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {

    protected InventoryMenuMixin(MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void addBackpackSlot(Inventory playerInventory, boolean onServer,
                                 Player player, CallbackInfo ci) {
        SimpleContainer backpackInv = ((BackpackPlayerAccess) player).backpack_getSlotInventory();
        this.addSlot(new BackpackSlot(backpackInv, player, 77, 44));
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void handleBackpackQuickMove(Player player, int slotIndex,
                                         CallbackInfoReturnable<ItemStack> cir) {
        if (slotIndex < 0 || slotIndex >= this.slots.size()) return;

        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) return;

        ItemStack itemstack1 = slot.getItem();
        SimpleContainer bpInv = ((BackpackPlayerAccess) player).backpack_getSlotInventory();
        ItemStack equipped = bpInv.getItem(0);

        if (slot.container instanceof Inventory inv && BackpackTier.isInventorySlotLocked(slot.getContainerSlot(), equipped)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        if (slot instanceof BackpackSlot) {
            ItemStack copy = itemstack1.copy();
            // Перемещаем ТОЛЬКО в хотбар (слоты 36..45). Если места в хотбаре нет — НЕ снимаем.
            if (!this.moveItemStackTo(itemstack1, 36, 45, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }

            if (itemstack1.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            slot.onTake(player, itemstack1);
            BackpackSlot.enforceNoLockedItems(player);
            cir.setReturnValue(copy);
            return;
        }

        if (itemstack1.getItem() instanceof BackpackItem && this.slots.size() > 46) {
            Slot bpSlot = this.slots.get(46);
            if (bpSlot instanceof BackpackSlot && !bpSlot.hasItem()) {
                ItemStack copy = itemstack1.copy();
                if (this.moveItemStackTo(itemstack1, 46, 47, false)) {
                    if (itemstack1.isEmpty()) {
                        slot.setByPlayer(ItemStack.EMPTY);
                    } else {
                        slot.setChanged();
                    }
                    slot.onTake(player, itemstack1);
                    cir.setReturnValue(copy);
                    return;
                }
            }
        }
    }
}
