package com.vicinity.looting.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.vicinity.looting.VicinityLootingMod;
import com.vicinity.looting.network.PickupVicinityItemPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin extends Screen {

    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;
    @Shadow protected int backgroundHeight;

    @Shadow protected abstract void onMouseClick(Slot slot, int slotId, int button, SlotActionType actionType);

    @Unique
    private static final Identifier INVENTORY_BACKGROUND = Identifier.ofVanilla("textures/gui/container/inventory.png");

    @Unique
    private static final int PANEL_WIDTH = 84;
    @Unique
    private static final int PANEL_HEIGHT = 166;
    @Unique
    private static final int COLS = 4;
    @Unique
    private static final int ROWS = 7;
    @Unique
    private static final int SLOT_SIZE = 18;
    @Unique
    private static final double SCAN_RADIUS = 4.5;

    @Unique
    private int vicinityScrollRow = 0;

    protected HandledScreenMixin(Text title) {
        super(title);
    }

    @Unique
    private boolean isTargetScreen() {
        return ((Object) this) instanceof InventoryScreen;
    }

    @Unique
    private int getPanelX() {
        return Math.max(4, this.x - PANEL_WIDTH - 4);
    }

    @Unique
    private int getPanelY() {
        return this.y;
    }

    @Unique
    private boolean isMouseInPanel(double mouseX, double mouseY) {
        if (!isTargetScreen()) {
            return false;
        }
        int panelX = getPanelX();
        int panelY = getPanelY();
        return mouseX >= panelX && mouseX <= panelX + PANEL_WIDTH && mouseY >= panelY && mouseY <= panelY + PANEL_HEIGHT;
    }

    @Unique
    private List<ItemEntity> getNearbyItems() {
        if (this.client == null || this.client.world == null || this.client.player == null) {
            return List.of();
        }

        List<ItemEntity> items = new ArrayList<>(this.client.world.getEntitiesByClass(
                ItemEntity.class,
                this.client.player.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive()
                        && !entity.getStack().isEmpty()
                        && VicinityLootingMod.hasLineOfSight(this.client.player, entity)
        ));

        items.sort(Comparator.comparingDouble(entity -> this.client.player.squaredDistanceTo(entity)));
        return items;
    }

    @Unique
    private int getMaxScrollRows(int itemCount) {
        int totalRows = (int) Math.ceil((double) itemCount / COLS);
        return Math.max(0, totalRows - ROWS);
    }

    @Inject(method = "isClickOutsideBounds", at = @At("HEAD"), cancellable = true)
    private void onIsClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button, CallbackInfoReturnable<Boolean> cir) {
        if (isMouseInPanel(mouseX, mouseY)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void onMouseReleased(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (isMouseInPanel(mouseX, mouseY)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY, CallbackInfoReturnable<Boolean> cir) {
        if (isMouseInPanel(mouseX, mouseY)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderHead(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!isTargetScreen()) {
            return;
        }

        int panelX = getPanelX();
        int panelY = getPanelY();

        int startX = panelX + 6;
        int startY = panelY + 18;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int slotX = startX + c * SLOT_SIZE;
                int slotY = startY + r * SLOT_SIZE;
                context.drawTexture(INVENTORY_BACKGROUND, slotX, slotY, 7, 83, 18, 18);
            }
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderTail(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!isTargetScreen()) {
            return;
        }

        int panelX = getPanelX();
        int panelY = getPanelY();

        context.drawText(this.textRenderer, Text.translatable("gui.vicinity_looting.title"), panelX + 6, panelY + 6, 0xFFFFFF, true);

        List<ItemEntity> items = getNearbyItems();
        int maxScroll = getMaxScrollRows(items.size());
        if (this.vicinityScrollRow > maxScroll) {
            this.vicinityScrollRow = maxScroll;
        }

        ItemStack hoveredStack = null;

        int startX = panelX + 6;
        int startY = panelY + 18;

        for (int r = 0; r < ROWS; r++) {
            int currentRow = r + this.vicinityScrollRow;
            for (int c = 0; c < COLS; c++) {
                int slotX = startX + c * SLOT_SIZE;
                int slotY = startY + r * SLOT_SIZE;

                int itemIndex = currentRow * COLS + c;
                if (itemIndex < items.size()) {
                    ItemEntity itemEntity = items.get(itemIndex);
                    ItemStack stack = itemEntity.getStack();

                    context.drawItem(stack, slotX + 1, slotY + 1);
                    context.drawItemInSlot(this.textRenderer, stack, slotX + 1, slotY + 1);

                    if (mouseX >= slotX && mouseX < slotX + SLOT_SIZE && mouseY >= slotY && mouseY < slotY + SLOT_SIZE) {
                        context.fill(slotX + 1, slotY + 1, slotX + SLOT_SIZE - 1, slotY + SLOT_SIZE - 1, 0x80FFFFFF);
                        hoveredStack = stack;
                    }
                }
            }
        }

        if (maxScroll > 0) {
            int scrollBarHeight = PANEL_HEIGHT - 24;
            int thumbHeight = Math.max(12, scrollBarHeight / (maxScroll + 1));
            int thumbY = panelY + 18 + (int) ((float) this.vicinityScrollRow / maxScroll * (scrollBarHeight - thumbHeight));
            int scrollX = panelX + PANEL_WIDTH - 4;
            context.fill(scrollX, panelY + 18, scrollX + 2, panelY + 18 + scrollBarHeight, 0x44000000);
            context.fill(scrollX, thumbY, scrollX + 2, thumbY + thumbHeight, 0xAAFFFFFF);
        }

        if (items.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("gui.vicinity_looting.empty"), panelX + (PANEL_WIDTH / 2), panelY + 74, 0xAAAAAA);
        }

        if (hoveredStack != null) {
            context.drawItemTooltip(this.textRenderer, hoveredStack, mouseX, mouseY);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (!isTargetScreen() || (button != 0 && button != 1)) {
            return;
        }

        if (this.client == null || this.client.player == null) {
            return;
        }

        int panelX = getPanelX();
        int panelY = getPanelY();

        int startX = panelX + 6;
        int startY = panelY + 18;

        List<ItemEntity> items = getNearbyItems();
        ItemStack cursorStack = this.client.player.currentScreenHandler.getCursorStack();

        if (!cursorStack.isEmpty()) {
            if (isMouseInPanel(mouseX, mouseY)) {
                this.onMouseClick(null, -999, button, SlotActionType.PICKUP);
                cir.setReturnValue(true);
                return;
            }
        }

        for (int r = 0; r < ROWS; r++) {
            int currentRow = r + this.vicinityScrollRow;
            for (int c = 0; c < COLS; c++) {
                int slotX = startX + c * SLOT_SIZE;
                int slotY = startY + r * SLOT_SIZE;

                if (mouseX >= slotX && mouseX < slotX + SLOT_SIZE && mouseY >= slotY && mouseY < slotY + SLOT_SIZE) {
                    int itemIndex = currentRow * COLS + c;
                    if (itemIndex < items.size()) {
                        ItemEntity itemEntity = items.get(itemIndex);
                        boolean isShiftClick = Screen.hasShiftDown();
                        boolean isRightClick = (button == 1);

                        ClientPlayNetworking.send(new PickupVicinityItemPayload(itemEntity.getId(), isShiftClick, isRightClick));
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }

        if (isMouseInPanel(mouseX, mouseY)) {
            cir.setReturnValue(true);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (isMouseInPanel(mouseX, mouseY)) {
            List<ItemEntity> items = getNearbyItems();
            int maxScroll = getMaxScrollRows(items.size());
            if (maxScroll > 0) {
                if (verticalAmount > 0 && this.vicinityScrollRow > 0) {
                    this.vicinityScrollRow--;
                    return true;
                } else if (verticalAmount < 0 && this.vicinityScrollRow < maxScroll) {
                    this.vicinityScrollRow++;
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }
}
