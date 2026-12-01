package com.servercandy.flashlight.mixin;

import com.servercandy.flashlight.item.TacticalDeviceItem;
import com.servercandy.flashlight.slot.TacticalPlayerAccess;
import com.servercandy.flashlight.slot.TacticalSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerScreenHandler.class)
public abstract class PlayerScreenHandlerMixin extends ScreenHandler {

    protected PlayerScreenHandlerMixin(ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void candyFlashlight$addTacticalSlot(PlayerInventory inventory, boolean onServer, PlayerEntity player, CallbackInfo ci) {
        SimpleInventory tacticalInv = ((TacticalPlayerAccess) player).candyFlashlight$getTacticalInventory();
        // x=77, y=26 (placed in column: y=26 Tactical, y=44 Backpack, y=62 Offhand)
        this.addSlot(new TacticalSlot(tacticalInv, player, 77, 26));
    }

    @Inject(method = "quickMove", at = @At("HEAD"), cancellable = true)
    private void candyFlashlight$handleQuickMove(PlayerEntity player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        if (slotIndex < 0 || slotIndex >= this.slots.size()) return;

        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasStack()) return;

        ItemStack itemstack1 = slot.getStack();

        if (slot instanceof TacticalSlot) {
            ItemStack copy = itemstack1.copy();
            if (!this.insertItem(itemstack1, 9, 45, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            if (itemstack1.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
            slot.onTakeItem(player, itemstack1);
            cir.setReturnValue(copy);
            return;
        }

        if (itemstack1.getItem() instanceof TacticalDeviceItem) {
            for (int i = 0; i < this.slots.size(); i++) {
                Slot s = this.slots.get(i);
                if (s instanceof TacticalSlot && !s.hasStack()) {
                    ItemStack copy = itemstack1.copy();
                    if (this.insertItem(itemstack1, i, i + 1, false)) {
                        if (itemstack1.isEmpty()) {
                            slot.setStack(ItemStack.EMPTY);
                        } else {
                            slot.markDirty();
                        }
                        slot.onTakeItem(player, itemstack1);
                        cir.setReturnValue(copy);
                        return;
                    }
                }
            }
        }
    }
}
