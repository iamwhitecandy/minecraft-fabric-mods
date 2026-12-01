package com.example.backpack.mixin;

import com.example.backpack.item.BackpackTier;
import com.example.backpack.player.BackpackPlayerAccess;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Блокирует mayPlace, mayPickup и isActive для слотов игрока, находящихся в заблокированных строках.
 * Благодаря этому shift-клик (quickMoveStack / moveItemStackTo) пропускает заблокированные слоты,
 * как если бы они были недоступны или заполнены.
 */
@Mixin(Slot.class)
public abstract class SlotMixin {

    @Shadow @Final public Container container;
    @Shadow public abstract int getContainerSlot();

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void blockLockedMayPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (this.container instanceof Inventory inv) {
            ItemStack equipped = ((BackpackPlayerAccess) inv.player).backpack_getSlotInventory().getItem(0);
            if (BackpackTier.isInventorySlotLocked(this.getContainerSlot(), equipped)) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void blockLockedMayPickup(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (this.container instanceof Inventory inv) {
            ItemStack equipped = ((BackpackPlayerAccess) inv.player).backpack_getSlotInventory().getItem(0);
            if (BackpackTier.isInventorySlotLocked(this.getContainerSlot(), equipped)) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void blockLockedIsActive(CallbackInfoReturnable<Boolean> cir) {
        if (this.container instanceof Inventory inv) {
            ItemStack equipped = ((BackpackPlayerAccess) inv.player).backpack_getSlotInventory().getItem(0);
            if (BackpackTier.isInventorySlotLocked(this.getContainerSlot(), equipped)) {
                cir.setReturnValue(false);
            }
        }
    }
}
