package com.adminlootspawner.mixin;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

    @Shadow
    public abstract ItemStack getStack();

    @Inject(
            method = "onPlayerCollision",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;insertStack(Lnet/minecraft/item/ItemStack;)Z")
    )
    private void adminlootspawner$cleanCustomTagsOnPickup(PlayerEntity player, CallbackInfo ci) {
        ItemStack stack = this.getStack();
        if (!stack.isEmpty()) {
            NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (customData != null && customData.contains("AdminLootSpawner")) {
                NbtCompound nbt = customData.copyNbt();
                nbt.remove("AdminLootSpawner");
                nbt.remove("SpawnerPos");
                nbt.remove("ProfileId");
                if (nbt.isEmpty()) {
                    stack.remove(DataComponentTypes.CUSTOM_DATA);
                } else {
                    stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
                }
            }
        }
    }
}
