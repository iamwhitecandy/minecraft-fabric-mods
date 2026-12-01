package com.servercandy.flashlight.slot;

import com.servercandy.flashlight.item.TacticalDeviceItem;
import com.servercandy.flashlight.light.FlashlightManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

public class TacticalSlot extends Slot {
    private final PlayerEntity player;

    public TacticalSlot(Inventory inventory, PlayerEntity player, int x, int y) {
        super(inventory, 0, x, y);
        this.player = player;
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return stack.getItem() instanceof TacticalDeviceItem;
    }

    @Override
    public int getMaxItemCount() {
        return 1;
    }

    @Override
    public void setStack(ItemStack stack) {
        super.setStack(stack);
        checkState();
    }

    @Override
    public void onTakeItem(PlayerEntity player, ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof TacticalDeviceItem) {
            TacticalDeviceItem.setDeviceActive(stack, false);
        }
        super.onTakeItem(player, stack);
        checkState();
    }

    private void checkState() {
        if (player instanceof TacticalPlayerAccess access) {
            access.candyFlashlight$setTacticalActive(false);
        }
        if (!player.getWorld().isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            FlashlightManager.clearPlayer(serverPlayer);
        }
    }
}
