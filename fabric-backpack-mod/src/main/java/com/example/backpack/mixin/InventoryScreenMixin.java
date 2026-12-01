package com.example.backpack.mixin;

import com.example.backpack.item.BackpackTier;
import com.example.backpack.player.BackpackPlayerAccess;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Рендерит:
 * 1. Рамку слота рюкзака через стандартный спрайт слота (container/slot) с блендингом.
 *    Полная совместимость с любыми ресурспаками (Dark Mode, Transparent GUI, Faithful и т.д.).
 * 2. Полупрозрачное затемнение заблокированных строк.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends EffectRenderingInventoryScreen<InventoryMenu> {

    @Unique
    private static final ResourceLocation BACKPACK_SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    public InventoryScreenMixin(InventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void renderBackpackOverlay(GuiGraphics graphics, float delta,
                                       int mouseX, int mouseY, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;

        // Рендерим спрайт ячейки со сглаживанием/прозрачностью из активного ресурспака
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blitSprite(BACKPACK_SLOT_SPRITE, this.leftPos + 76, this.topPos + 43, 18, 18);
        RenderSystem.disableBlend();

        SimpleContainer backpackInv = ((BackpackPlayerAccess) player).backpack_getSlotInventory();
        ItemStack equipped = backpackInv.getItem(0);
        int unlockedRows = BackpackTier.getUnlockedRows(equipped);

        for (int row = unlockedRows; row < 3; row++) {
            int rowY = this.topPos + 84 + row * 18;
            for (int col = 0; col < 9; col++) {
                int colX = this.leftPos + 8 + col * 18;
                // Полупрозрачный оверлей затемнения (0x80000000), сохраняющий видимость текстуры ячейки
                graphics.fill(colX, rowY, colX + 16, rowY + 16, 0x80000000);
            }
        }
    }
}

