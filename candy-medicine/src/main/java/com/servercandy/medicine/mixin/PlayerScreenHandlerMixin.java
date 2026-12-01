package com.servercandy.medicine.mixin;

import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerScreenHandler.class)
public abstract class PlayerScreenHandlerMixin {
    @Shadow
    private CraftingResultInventory craftingResult;

    @Inject(method = "onContentChanged", at = @At("HEAD"), cancellable = true)
    private void candyMedicine$disableVanillaCrafting(Inventory inventory, CallbackInfo ci) {
        if (this.craftingResult != null) {
            this.craftingResult.setStack(0, ItemStack.EMPTY);
        }
        ci.cancel();
    }
}
