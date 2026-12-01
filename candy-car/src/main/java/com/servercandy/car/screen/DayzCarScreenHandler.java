package com.servercandy.car.screen;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.entity.CarType;
import com.servercandy.car.entity.DayzCarEntity;
import com.servercandy.car.network.CarScreenPayload;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

public class DayzCarScreenHandler extends ScreenHandler {
    private final Inventory carInventory;
    private final DayzCarEntity car;
    private final int trunkSlots;
    private final int fuelSlotIndex;

    public DayzCarScreenHandler(int syncId, PlayerInventory playerInventory, CarScreenPayload payload) {
        this(syncId, playerInventory, new SimpleInventory(DayzCarEntity.MAX_INVENTORY_SIZE),
                playerInventory.player.getWorld().getEntityById(payload.entityId()) instanceof DayzCarEntity c ? c : null);
    }

    public DayzCarScreenHandler(int syncId, PlayerInventory playerInventory, Inventory carInventory, DayzCarEntity car) {
        super(CandyCarMod.CAR_SCREEN_HANDLER, syncId);
        this.carInventory = carInventory;
        this.car = car;
        carInventory.onOpen(playerInventory.player);

        CarType carType = car != null ? car.getCarType() : CarType.OFFROADER;
        int trunkRows = carType.getTrunkRows();
        this.trunkSlots = carType.getTrunkSlots();
        this.fuelSlotIndex = carType.getFuelSlotIndex();

        for (int row = 0; row < trunkRows; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(carInventory, col + row * 9, 8 + col * 18, 36 + row * 18));
            }
        }

        this.addSlot(new Slot(carInventory, this.fuelSlotIndex, 200, 42) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return DayzCarEntity.isFuelItem(stack);
            }
        });

        int playerInvY = 36 + trunkRows * 18 + 14;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, playerInvY + row * 18));
            }
        }

        int hotbarY = playerInvY + 58;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, hotbarY));
        }
    }

    public DayzCarEntity getCar() {
        return this.car;
    }

    public int getTrunkSlots() {
        return this.trunkSlots;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.carInventory.canPlayerUse(player) && (this.car == null || !this.car.isRemoved());
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int invSlot) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(invSlot);
        if (slot != null && slot.hasStack()) {
            ItemStack originalStack = slot.getStack();
            newStack = originalStack.copy();

            int totalCarSlots = this.trunkSlots + 1; // trunk slots + fuel slot

            if (invSlot < totalCarSlots) {
                if (!this.insertItem(originalStack, totalCarSlots, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (DayzCarEntity.isFuelItem(originalStack)) {
                    // Try fuel slot first (index this.trunkSlots in ScreenHandler), then trunk
                    if (!this.insertItem(originalStack, this.trunkSlots, this.trunkSlots + 1, false) &&
                        !this.insertItem(originalStack, 0, this.trunkSlots, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.insertItem(originalStack, 0, this.trunkSlots, false)) {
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

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.carInventory.onClose(player);
    }
}
