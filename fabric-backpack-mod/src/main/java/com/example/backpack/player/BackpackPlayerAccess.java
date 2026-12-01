package com.example.backpack.player;

import net.minecraft.world.SimpleContainer;

/**
 * Интерфейс, добавляемый к Player через PlayerEntityMixin.
 * Предоставляет доступ к хранилищу надетого рюкзака.
 */
public interface BackpackPlayerAccess {
    SimpleContainer backpack_getSlotInventory();
}
