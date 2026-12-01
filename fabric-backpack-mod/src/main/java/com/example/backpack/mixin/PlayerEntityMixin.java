package com.example.backpack.mixin;

import com.example.backpack.player.BackpackPlayerAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Добавляет к каждому Player хранилище надетого рюкзака.
 * Инвентарь из 1 слота сохраняется/загружается через NBT.
 */
@Mixin(Player.class)
public abstract class PlayerEntityMixin implements BackpackPlayerAccess {

    /** SimpleContainer(1) — хранит надетый рюкзак. Живёт вместе с Player. */
    @Unique
    private final SimpleContainer backpackSlotInventory = new SimpleContainer(1);

    @Override
    public SimpleContainer backpack_getSlotInventory() {
        return backpackSlotInventory;
    }

@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void readBackpackData(CompoundTag nbt, CallbackInfo ci) {
        if (nbt.contains("BackpackEquipped", 10 /* CompoundTag */)) {
            Player self = (Player) (Object) this;
            ItemStack equipped = ItemStack.parseOptional(self.registryAccess(),
                    nbt.getCompound("BackpackEquipped"));
            backpackSlotInventory.setItem(0, equipped);
        } else {
            backpackSlotInventory.setItem(0, ItemStack.EMPTY);
        }
    }

@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void writeBackpackData(CompoundTag nbt, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        ItemStack equipped = backpackSlotInventory.getItem(0);
        if (!equipped.isEmpty()) {
            nbt.put("BackpackEquipped", equipped.save(self.registryAccess()));
        }
    }

@Inject(method = "dropEquipment", at = @At("TAIL"))
    private void dropBackpackOnDeath(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (!self.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            ItemStack equipped = backpackSlotInventory.getItem(0);
            if (!equipped.isEmpty()) {
                self.drop(equipped, true, false);
                backpackSlotInventory.setItem(0, ItemStack.EMPTY);
            }
        }
    }
}
