package com.servercandy.flashlight.slot;

import net.minecraft.inventory.SimpleInventory;

public interface TacticalPlayerAccess {
    SimpleInventory candyFlashlight$getTacticalInventory();
    boolean candyFlashlight$isTacticalActive();
    void candyFlashlight$setTacticalActive(boolean active);
}
