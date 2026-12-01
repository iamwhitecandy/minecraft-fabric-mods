package com.servercandy.car.screen;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.config.CarConfig;
import com.servercandy.car.network.WorkshopScreenPayload;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.BlockPos;

public class CarWorkshopScreenHandler extends ScreenHandler {
    private final ScreenHandlerContext context;
    private final BlockPos pos;
    private final CarConfig config;

    public CarWorkshopScreenHandler(int syncId, PlayerInventory playerInventory, WorkshopScreenPayload payload) {
        this(syncId, playerInventory, ScreenHandlerContext.EMPTY, payload.pos(), CarConfig.fromJson(payload.configJson()));
    }

    public CarWorkshopScreenHandler(int syncId, PlayerInventory playerInventory, ScreenHandlerContext context, BlockPos pos, CarConfig config) {
        super(CandyCarMod.CAR_WORKSHOP_SCREEN_HANDLER, syncId);
        this.context = context;
        this.pos = pos;
        this.config = config != null ? config : CarConfig.get();

        // Centered horizontally: (210 - 162) / 2 = 24
        int playerInvX = 24;
        int playerInvY = 126;
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, playerInvX + col * 18, playerInvY + row * 18));
            }
        }

        int hotbarY = playerInvY + 58;
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInventory, col, playerInvX + col * 18, hotbarY));
        }
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public CarConfig getConfig() {
        return this.config;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return canUse(this.context, player, CandyCarMod.CAR_WORKSHOP_BLOCK);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int invSlot) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(invSlot);
        if (slot != null && slot.hasStack()) {
            ItemStack originalStack = slot.getStack();
            newStack = originalStack.copy();

            if (invSlot < 27) {
                if (!this.insertItem(originalStack, 27, 36, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.insertItem(originalStack, 0, 27, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (originalStack.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }
        return newStack;
    }
}
