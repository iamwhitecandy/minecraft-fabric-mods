package com.servercandy.medicine.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.recipebook.RecipeBookProvider;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractInventoryScreen<PlayerScreenHandler> implements RecipeBookProvider {

    @Shadow
    public abstract RecipeBookWidget getRecipeBookWidget();

    public InventoryScreenMixin(PlayerScreenHandler screenHandler, PlayerInventory playerInventory, Text text) {
        super(screenHandler, playerInventory, text);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void candyMedicine$onInit(CallbackInfo ci) {
        for (int i = 0; i <= 4; i++) {
            if (i < this.handler.slots.size()) {
                Slot slot = this.handler.slots.get(i);
                if (slot instanceof SlotAccessor accessor) {
                    accessor.setX(-9999);
                    accessor.setY(-9999);
                }
            }
        }

        try {
            RecipeBookWidget recipeBook = this.getRecipeBookWidget();
            if (recipeBook != null) {
                recipeBook.reset();
            }
        } catch (Exception ignored) {}

        this.clearChildren();
    }

    @Inject(method = "drawForeground", at = @At("HEAD"), cancellable = true)
    private void candyMedicine$drawForeground(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        // Suppress "Создание" title text
        ci.cancel();
    }
}
