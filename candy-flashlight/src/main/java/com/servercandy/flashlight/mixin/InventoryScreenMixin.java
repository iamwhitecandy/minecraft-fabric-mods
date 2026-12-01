package com.servercandy.flashlight.mixin;

import com.servercandy.flashlight.slot.TacticalPlayerAccess;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractInventoryScreen<PlayerScreenHandler> {

    @Unique
    private static final Identifier SLOT_TEXTURE = Identifier.ofVanilla("container/slot");
    @Unique
    private static final Identifier EMPTY_TACTICAL_ICON = Identifier.of("candy_flashlight", "textures/gui/empty_tactical_slot.png");
    @Unique
    private static final Identifier EMPTY_BACKPACK_ICON = Identifier.of("candy_flashlight", "textures/gui/empty_backpack_slot.png");

    public InventoryScreenMixin(PlayerScreenHandler screenHandler, PlayerInventory playerInventory, Text text) {
        super(screenHandler, playerInventory, text);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void candyFlashlight$renderCustomSlots(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        PlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        context.drawGuiTexture(SLOT_TEXTURE, this.x + 76, this.y + 25, 18, 18);
        if (player instanceof TacticalPlayerAccess access && access.candyFlashlight$getTacticalInventory().getStack(0).isEmpty()) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.35F);
            context.drawTexture(EMPTY_TACTICAL_ICON, this.x + 77, this.y + 26, 0, 0, 16, 16, 16, 16);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        Slot bpSlot = null;
        for (Slot s : this.handler.slots) {
            if (s.x == 77 && s.y == 44) {
                bpSlot = s;
                break;
            }
        }
        if (bpSlot != null && !bpSlot.hasStack()) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.35F);
            context.drawTexture(EMPTY_BACKPACK_ICON, this.x + 77, this.y + 44, 0, 0, 16, 16, 16, 16);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        RenderSystem.disableBlend();
    }
}
