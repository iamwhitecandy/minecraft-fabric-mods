package com.servercandy.car.client.screen;

import com.servercandy.car.entity.DayzCarEntity;
import com.servercandy.car.network.CarActionC2SPacket;
import com.servercandy.car.screen.DayzCarScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class DayzCarScreen extends HandledScreen<DayzCarScreenHandler> {
    private ButtonWidget lockButton;
    private final int trunkRows;

    public DayzCarScreen(DayzCarScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        DayzCarEntity car = handler.getCar();
        this.trunkRows = car != null ? car.getCarType().getTrunkRows() : 3;
        this.backgroundWidth = 252;
        this.backgroundHeight = 136 + this.trunkRows * 18;
        this.playerInventoryTitleX = 8;
        this.playerInventoryTitleY = 36 + this.trunkRows * 18 + 3;
    }

    @Override
    protected void init() {
        super.init();
        this.titleX = 8;
        this.titleY = 6;

        int btnX = this.x + 178;
        int btnY = this.y + 8;
        int btnW = 68;
        int btnH = 20;

        DayzCarEntity car = this.handler.getCar();
        boolean isInside = this.client != null && this.client.player != null && car != null && this.client.player.getVehicle() == car;
        boolean locked = car != null && car.isLocked();
        Text btnText = Text.literal(locked ? "Закрыто" : "Открыто")
                .formatted(locked ? Formatting.RED : Formatting.GREEN);

        this.lockButton = ButtonWidget.builder(btnText, button -> {
            ClientPlayNetworking.send(new CarActionC2SPacket(CarActionC2SPacket.ACTION_TOGGLE_LOCK));
        }).dimensions(btnX, btnY, btnW, btnH).build();
        this.lockButton.visible = isInside;

        this.addDrawableChild(this.lockButton);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int left = this.x;
        int top = this.y;

        context.fill(left, top, left + this.backgroundWidth, top + this.backgroundHeight, 0xFF2B3227);
        context.fill(left + 2, top + 2, left + this.backgroundWidth - 2, top + this.backgroundHeight - 2, 0xFF3E4839);
        context.fill(left + 4, top + 4, left + this.backgroundWidth - 4, top + this.backgroundHeight - 4, 0xFF242A21);

        // Vertical divider between storage and control/fuel panel
        context.fill(left + 172, top + 4, left + 173, top + this.backgroundHeight - 4, 0xFF3E4839);
        context.fill(left + 173, top + 4, left + 174, top + this.backgroundHeight - 4, 0xFF181C16);

        for (int row = 0; row < this.trunkRows; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(context, left + 7 + col * 18, top + 35 + row * 18);
            }
        }

        String fuelLabel = "Заправка";
        int flW = this.textRenderer.getWidth(fuelLabel);
        context.drawText(this.textRenderer, fuelLabel, left + 178 + (68 - flW) / 2, top + 31, 0xFFCCCCCC, false);

        drawSlotBox(context, left + 199, top + 41);

        String hint1 = "Канистра";
        int h1W = this.textRenderer.getWidth(hint1);
        context.drawText(this.textRenderer, hint1, left + 178 + (68 - h1W) / 2, top + 63, 0xFF888888, false);

        String hint2 = "с бензином";
        int h2W = this.textRenderer.getWidth(hint2);
        context.drawText(this.textRenderer, hint2, left + 178 + (68 - h2W) / 2, top + 74, 0xFF666666, false);

        int playerInvY = 36 + this.trunkRows * 18 + 14;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(context, left + 7 + col * 18, top + playerInvY - 1 + row * 18);
            }
        }

        int hotbarY = playerInvY + 58;
        for (int col = 0; col < 9; col++) {
            drawSlotBox(context, left + 7 + col * 18, top + hotbarY - 1);
        }

        DayzCarEntity car = this.handler.getCar();
        float health = car != null ? car.getCarHealth() : 0.0f;
        float maxHealth = car != null ? car.getCarType().getMaxHealth() : 100.0f;
        float hpRatio = Math.max(0.0f, Math.min(1.0f, health / maxHealth));

        int fuel = car != null ? car.getFuel() : 0;
        int maxFuel = car != null ? car.getCarType().getMaxFuel() : 6000;
        float fuelRatio = Math.max(0.0f, Math.min(1.0f, fuel / (float) maxFuel));

        int hpBarX = left + 7;
        int hpBarY = top + 18;
        int hpBarW = 79;
        int hpBarH = 12;

        context.fill(hpBarX - 1, hpBarY - 1, hpBarX + hpBarW + 1, hpBarY + hpBarH + 1, 0xFF111111);
        context.fill(hpBarX, hpBarY, hpBarX + hpBarW, hpBarY + hpBarH, 0xFF2A2E26);

        int filledHpW = (int) (hpBarW * hpRatio);
        int hpColor = hpRatio > 0.5f ? 0xFF2E7D32 : (hpRatio > 0.25f ? 0xFFEF6C00 : 0xFFC62828);
        if (filledHpW > 0) {
            context.fill(hpBarX, hpBarY, hpBarX + filledHpW, hpBarY + hpBarH, hpColor);
        }

        String hpStr = (int) health + "/" + (int) maxHealth + " HP";
        int hpTextW = this.textRenderer.getWidth(hpStr);
        context.drawText(this.textRenderer, hpStr, hpBarX + (hpBarW - hpTextW) / 2, hpBarY + 2, 0xFFFFFFFF, true);

        int fuelBarX = left + 90;
        int fuelBarY = top + 18;
        int fuelBarW = 79;
        int fuelBarH = 12;

        context.fill(fuelBarX - 1, fuelBarY - 1, fuelBarX + fuelBarW + 1, fuelBarY + fuelBarH + 1, 0xFF111111);
        context.fill(fuelBarX, fuelBarY, fuelBarX + fuelBarW, fuelBarY + fuelBarH, 0xFF2A2E26);

        int filledFuelW = (int) (fuelBarW * fuelRatio);
        int fuelColor = fuelRatio > 0.40f ? 0xFF1B5E20 : (fuelRatio > 0.15f ? 0xFFF57F17 : 0xFFB71C1C);
        if (filledFuelW > 0) {
            context.fill(fuelBarX, fuelBarY, fuelBarX + filledFuelW, fuelBarY + fuelBarH, fuelColor);
        }

        String fuelStr = fuel + "/" + maxFuel + " л";
        int fuelTextW = this.textRenderer.getWidth(fuelStr);
        context.drawText(this.textRenderer, fuelStr, fuelBarX + (fuelBarW - fuelTextW) / 2, fuelBarY + 2, 0xFFFFFFFF, true);

        int cardX = left + 178;
        int cardY = top + 86;
        int cardW = 68;
        int cardH = 50;

        context.fill(cardX, cardY, cardX + cardW, cardY + cardH, 0xFF181C16);
        context.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + cardH - 1, 0xFF363D33);
        context.fill(cardX + 2, cardY + 2, cardX + cardW - 2, cardY + cardH - 2, 0xFF242A21);

        String condLabel = "Прочность";
        int clW = this.textRenderer.getWidth(condLabel);
        context.drawText(this.textRenderer, condLabel, cardX + (cardW - clW) / 2, cardY + 5, 0xFFCCCCCC, false);

        String hpVal = (int) health + " HP";
        int hvW = this.textRenderer.getWidth(hpVal);
        int valColor = hpRatio > 0.5f ? 0xFF55FF55 : (hpRatio > 0.25f ? 0xFFFFAA00 : 0xFFFF5555);
        context.drawText(this.textRenderer, hpVal, cardX + (cardW - hvW) / 2, cardY + 16, valColor, true);

        int miniX = cardX + 6;
        int miniY = cardY + 28;
        int miniW = cardW - 12;
        int miniH = 5;
        context.fill(miniX - 1, miniY - 1, miniX + miniW + 1, miniY + miniH + 1, 0xFF111111);
        context.fill(miniX, miniY, miniX + miniW, miniY + miniH, 0xFF333333);
        int miniFilled = (int) (miniW * hpRatio);
        if (miniFilled > 0) {
            context.fill(miniX, miniY, miniX + miniFilled, miniY + miniH, hpColor);
        }

        String repHint = health >= maxHealth ? "В норме" : "+25 HP (Fe)";
        int rhColor = health >= maxHealth ? 0xFF88FF88 : 0xFFE0E0E0;
        int rhW = this.textRenderer.getWidth(repHint);
        context.drawText(this.textRenderer, repHint, cardX + (cardW - rhW) / 2, cardY + 37, rhColor, false);

        if (car != null) {
            boolean locked = car.isLocked();
            Text btnText = Text.literal(locked ? "Закрыто" : "Открыто")
                    .formatted(locked ? Formatting.RED : Formatting.GREEN);
            this.lockButton.setMessage(btnText);
        }
    }

    private void drawSlotBox(DrawContext context, int x, int y) {
        context.fill(x, y, x + 18, y + 18, 0xFF181C16);
        context.fill(x + 1, y + 1, x + 17, y + 17, 0xFF545E50);
        context.fill(x + 1, y + 1, x + 16, y + 16, 0xFF363D33);
        context.fill(x + 2, y + 2, x + 16, y + 16, 0xFF2A3027);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);

        DayzCarEntity car = this.handler.getCar();
        float health = car != null ? car.getCarHealth() : 0.0f;
        float maxHealth = car != null ? car.getCarType().getMaxHealth() : 100.0f;
        int fuel = car != null ? car.getFuel() : 0;
        int maxFuel = car != null ? car.getCarType().getMaxFuel() : 6000;

        int hpBarX = this.x + 7;
        int hpBarY = this.y + 18;
        int cardX = this.x + 178;
        int cardY = this.y + 86;

        boolean overHpBar = mouseX >= hpBarX && mouseX <= hpBarX + 79 && mouseY >= hpBarY && mouseY <= hpBarY + 12;
        boolean overHpCard = mouseX >= cardX && mouseX <= cardX + 68 && mouseY >= cardY && mouseY <= cardY + 50;

        if (overHpBar || overHpCard) {
            int hpPct = (int) ((health / maxHealth) * 100);
            java.util.List<Text> lines = java.util.List.of(
                    Text.literal("❤ Прочность: ").formatted(Formatting.RED)
                            .append(Text.literal(String.format("%.0f / %.0f HP (%d%%)", health, maxHealth, hpPct)).formatted(Formatting.WHITE)),
                    Text.literal("Ремонт: ПКМ железным слитком (+25 HP)").formatted(Formatting.GRAY)
            );
            context.drawTooltip(this.textRenderer, lines, mouseX, mouseY);
        }

        int fuelBarX = this.x + 90;
        int fuelBarY = this.y + 18;
        if (mouseX >= fuelBarX && mouseX <= fuelBarX + 79 && mouseY >= fuelBarY && mouseY <= fuelBarY + 12) {
            int fuelPct = (int) (((float) fuel / maxFuel) * 100);
            java.util.List<Text> lines = java.util.List.of(
                    Text.literal("⛽ Топливо: ").formatted(Formatting.GOLD)
                            .append(Text.literal(String.format("%d / %d л (%d%%)", fuel, maxFuel, fuelPct)).formatted(Formatting.WHITE)),
                    Text.literal("Заправка: Канистра с бензином").formatted(Formatting.GRAY)
            );
            context.drawTooltip(this.textRenderer, lines, mouseX, mouseY);
        }

        if (this.lockButton != null && this.lockButton.visible && this.lockButton.isMouseOver(mouseX, mouseY)) {
            boolean locked = car != null && car.isLocked();
            Text msg = locked
                    ? Text.translatable("tooltip.candy_car.locked_by").formatted(Formatting.RED)
                    : Text.translatable("tooltip.candy_car.unlocked_hint").formatted(Formatting.GREEN);
            context.drawTooltip(this.textRenderer, msg, mouseX, mouseY);
        }

        int slotX = this.x + 199;
        int slotY = this.y + 41;
        int fuelSlot = this.handler.getTrunkSlots();
        if (mouseX >= slotX && mouseX <= slotX + 18 && mouseY >= slotY && mouseY <= slotY + 18 && !this.handler.getSlot(fuelSlot).hasStack()) {
            context.drawTooltip(this.textRenderer, Text.translatable("tooltip.candy_car.fuel_slot_hint").formatted(Formatting.GOLD), mouseX, mouseY);
        }
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        DayzCarEntity car = this.handler.getCar();
        if (car != null && this.lockButton != null) {
            boolean isInside = this.client != null && this.client.player != null && this.client.player.getVehicle() == car;
            this.lockButton.visible = isInside;
            if (isInside) {
                boolean locked = car.isLocked();
                this.lockButton.setMessage(Text.literal(locked ? "Закрыто" : "Открыто")
                        .formatted(locked ? Formatting.RED : Formatting.GREEN));
            }
        }
    }
}
