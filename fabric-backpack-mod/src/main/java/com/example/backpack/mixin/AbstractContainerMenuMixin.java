package com.example.backpack.mixin;

import com.example.backpack.item.BackpackTier;
import com.example.backpack.player.BackpackPlayerAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Блокирует клики по заблокированным строкам инвентаря в любом меню (инвентарь, сундук, верстак и т.д.).
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

    @Shadow @Final public NonNullList<Slot> slots;

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void blockLockedSlotClick(int slotId, int button, ClickType clickType,
                                      Player player, CallbackInfo ci) {
        if (slotId < 0 || slotId >= this.slots.size()) return;

        Slot slot = this.slots.get(slotId);
        if (slot.container instanceof Inventory inv) {
            ItemStack equipped = ((BackpackPlayerAccess) inv.player).backpack_getSlotInventory().getItem(0);
            if (BackpackTier.isInventorySlotLocked(slot.getContainerSlot(), equipped)) {
                ci.cancel();
            }
        }
    }
}
