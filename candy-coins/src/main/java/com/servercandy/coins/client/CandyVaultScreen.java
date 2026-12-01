package com.servercandy.coins.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.net.VaultActionPayload;
import com.servercandy.coins.storage.config.CandyStorageConfig;
import com.servercandy.coins.storage.config.CandyStorageConfigLoader;
import com.servercandy.coins.storage.vault.CandyVaultScreenHandler;
import com.servercandy.coins.storage.vault.PlayerVaultData;
import com.servercandy.coins.storage.vault.VaultSlot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class CandyVaultScreen extends HandledScreen<CandyVaultScreenHandler> {
    private static final int WINDOW_WIDTH = 250;
    private static final int WINDOW_HEIGHT = 206;

    public CandyVaultScreen(CandyVaultScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = WINDOW_WIDTH;
        this.backgroundHeight = WINDOW_HEIGHT;
        this.playerInventoryTitleY = 108;
    }

    @Override
    protected void init() {
        super.init();
        this.x = (this.width - WINDOW_WIDTH) / 2;
        this.y = (this.height - WINDOW_HEIGHT) / 2;
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        if (client != null && client.player != null) {
            if (!this.handler.canUse(client.player)) {
                this.close();
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (client != null && (client.options.inventoryKey.matchesKey(keyCode, scanCode)
                || keyCode == GLFW.GLFW_KEY_E
                || scanCode == 18)) { // Key E or scanCode 18 ('У')
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        int winX = this.x;
        int winY = this.y;

        ctx.fill(winX, winY, winX + WINDOW_WIDTH, winY + WINDOW_HEIGHT, 0xFA141714);
        ctx.drawBorder(winX, winY, WINDOW_WIDTH, WINDOW_HEIGHT, 0xFF2C382E);

        ctx.fill(winX + 1, winY + 1, winX + WINDOW_WIDTH - 1, winY + 16, 0xFF1A221C);
        ctx.fill(winX + 1, winY + 16, winX + WINDOW_WIDTH - 1, winY + 17, 0xFF273529);

        for (int r = 0; r < PlayerVaultData.TOTAL_ROWS; r++) {
            boolean unlocked = (r == 0) || this.handler.getVaultData().isRowUnlocked(r) || this.handler.isAdmin();

            for (int c = 0; c < PlayerVaultData.SLOTS_PER_ROW; c++) {
                int sx = winX + 8 + c * 18;
                int sy = winY + 18 + r * 18;

                if (unlocked) {
                    ctx.fill(sx, sy, sx + 18, sy + 18, 0xFF18201A);
                    ctx.drawBorder(sx, sy, 18, 18, 0xFF29382C);
                } else {
                    ctx.fill(sx, sy, sx + 18, sy + 18, 0xAA241616);
                    ctx.drawBorder(sx, sy, 18, 18, 0xFF542222);
                }
            }

            int btnX = winX + 174;
            int btnY = winY + 19 + r * 18;
            int btnW = 68;
            int btnH = 16;

            if (r == 0) {
                ctx.fill(btnX, btnY, btnX + btnW, btnY + btnH, 0xFF182A1B);
                ctx.drawBorder(btnX, btnY, btnW, btnH, 0xFF2A5930);
                ctx.drawText(textRenderer, "§2✔ БАЗОВЫЙ", btnX + 5, btnY + 4, 0xFFFFFF, false);
            } else {
                CandyStorageConfig.RowRentalConfig cfg = CandyStorageConfigLoader.get().vault.getRowConfig(r);
                long expiry = this.handler.getVaultData().getRowExpiry(r);
                boolean active = expiry > System.currentTimeMillis();

                boolean btnHovered = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;

                if (active) {
                    long remainingMs = expiry - System.currentTimeMillis();
                    long days = remainingMs / (24L * 3600L * 1000L);
                    long hours = (remainingMs % (24L * 3600L * 1000L)) / (3600L * 1000L);
                    String timeStr = days > 0 ? (days + "д " + hours + "ч") : (hours + "ч");

                    ctx.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnHovered ? 0xFF223E28 : 0xFF182D1E);
                    ctx.drawBorder(btnX, btnY, btnW, btnH, btnHovered ? 0xFF3E8550 : 0xFF2B5C35);
                    ctx.drawText(textRenderer, "§2" + timeStr, btnX + 6, btnY + 4, 0xFFFFFF, false);
                } else {
                    boolean hasItems = false;
                    for (int c = 0; c < PlayerVaultData.SLOTS_PER_ROW; c++) {
                        if (!this.handler.getSlot(r * 9 + c).getStack().isEmpty()) {
                            hasItems = true;
                            break;
                        }
                    }

                    int bgCol = btnHovered ? 0xFF4A1F1F : 0xFF2D1414;
                    int borderCol = btnHovered ? 0xFF8A3030 : 0xFF542020;
                    ctx.fill(btnX, btnY, btnX + btnW, btnY + btnH, bgCol);
                    ctx.drawBorder(btnX, btnY, btnW, btnH, borderCol);

                    String label = hasItems ? "§6ПРОДЛИТЬ" : "§7АРЕНДА";
                    ctx.drawText(textRenderer, label, btnX + 10, btnY + 4, 0xFFFFFF, false);
                }
            }
        }

        int playerInvStartY = winY + 120;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int sx = winX + 8 + c * 18;
                int sy = playerInvStartY + r * 18;
                ctx.fill(sx, sy, sx + 18, sy + 18, 0xFF18201A);
                ctx.drawBorder(sx, sy, 18, 18, 0xFF29382C);
            }
        }

        int hotbarY = playerInvStartY + 58;
        for (int c = 0; c < 9; c++) {
            int sx = winX + 8 + c * 18;
            ctx.fill(sx, hotbarY, sx + 18, hotbarY + 18, 0xFF18201A);
            ctx.drawBorder(sx, hotbarY, 18, 18, 0xFF334537);
        }

        int closeX = winX + WINDOW_WIDTH - 15;
        int closeY = winY + 2;
        boolean closeHovered = mouseX >= closeX && mouseX < closeX + 12 && mouseY >= closeY && mouseY < closeY + 12;
        ctx.fill(closeX, closeY, closeX + 12, closeY + 12, closeHovered ? 0xFF5C2020 : 0xFF241616);
        ctx.drawBorder(closeX, closeY, 12, 12, closeHovered ? 0xFFB03838 : 0xFF452222);
        ctx.drawText(textRenderer, "✕", closeX + 3, closeY + 2, closeHovered ? 0xFFFFFF : 0x8FA092, false);
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        String titleText = this.handler.isAdmin()
                ? "§8[§4ADMIN§8] §7СЕЙФ: §f" + this.handler.getTargetPlayerName()
                : "§8[§2СЕЙФ§8] §fАРМЕЙСКИЙ СЕЙФ ВЫЖИВШЕГО";
        ctx.drawText(this.textRenderer, Text.literal(titleText), 8, 5, 0xFFFFFF, false);

        ctx.drawText(this.textRenderer, Text.literal("§8РЮКЗАК ВЫЖИВШЕГО"), 8, 109, 0x8FA092, false);

        for (int i = 0; i < PlayerVaultData.TOTAL_SLOTS; i++) {
            if (this.handler.getSlot(i) instanceof VaultSlot vs && vs.isLocked()) {
                int sx = vs.x;
                int sy = vs.y;
                ctx.fill(sx, sy, sx + 16, sy + 16, 0x55000000);
                if (vs.getStack().isEmpty()) {
                    ctx.drawText(textRenderer, "✕", sx + 5, sy + 4, 0x99FF5555, false);
                }
            }
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(ctx, mouseX, mouseY);
        renderRowButtonTooltips(ctx, mouseX, mouseY);
    }

    private void renderRowButtonTooltips(DrawContext ctx, int mouseX, int mouseY) {
        int btnX = this.x + 174;
        int btnW = 68;
        if (mouseX >= btnX && mouseX < btnX + btnW) {
            for (int r = 1; r < PlayerVaultData.TOTAL_ROWS; r++) {
                int btnY = this.y + 19 + r * 18;
                if (mouseY >= btnY && mouseY < btnY + 16) {
                    CandyStorageConfig.RowRentalConfig cfg = CandyStorageConfigLoader.get().vault.getRowConfig(r);
                    long expiry = this.handler.getVaultData().getRowExpiry(r);
                    boolean active = expiry > System.currentTimeMillis();

                    List<Text> lines = new ArrayList<>();
                    lines.add(Text.literal("§7Ряд №" + (r + 1) + " §8(9 слотов)"));
                    if (active) {
                        long remainingMs = expiry - System.currentTimeMillis();
                        long days = remainingMs / (24L * 3600L * 1000L);
                        long hours = (remainingMs % (24L * 3600L * 1000L)) / (3600L * 1000L);
                        lines.add(Text.literal("§2Статус: Активен §8(" + (days > 0 ? (days + "д " + hours + "ч") : (hours + "ч")) + ")"));
                        lines.add(Text.literal("§8Нажмите для продления"));
                    } else {
                        lines.add(Text.literal("§4Статус: Истёк (Заморожен)"));
                        lines.add(Text.literal("§8Вещи можно забрать, новые положить нельзя."));
                        lines.add(Text.literal("§8Нажмите для активации:"));
                    }
                    if (cfg != null) {
                        String coinName = CandyStorageConfig.getCoinRussianName(cfg.coin);
                        lines.add(Text.literal("§7Стоимость: §f" + cfg.price + " " + coinName + " §8/ §7" + cfg.durationDays + " дн."));
                    }
                    ctx.drawTooltip(textRenderer, lines, mouseX, mouseY);
                    break;
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int winX = this.x;
            int winY = this.y;

            int closeX = winX + WINDOW_WIDTH - 15;
            int closeY = winY + 2;
            if (mouseX >= closeX && mouseX < closeX + 12 && mouseY >= closeY && mouseY < closeY + 12) {
                if (client != null && client.player != null) {
                    client.player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.6f, 1.0f);
                }
                this.close();
                return true;
            }

            int btnX = winX + 174;
            int btnW = 68;
            int btnH = 16;
            if (mouseX >= btnX && mouseX < btnX + btnW) {
                for (int r = 1; r < PlayerVaultData.TOTAL_ROWS; r++) {
                    int bY = winY + 19 + r * 18;
                    if (mouseY >= bY && mouseY < bY + btnH) {
                        if (client != null && client.player != null) {
                            client.player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.7f, 1.2f);
                        }
                        ClientPlayNetworking.send(new VaultActionPayload(VaultActionPayload.ACTION_RENT_ROW, r));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public void updateSyncData(String json) {
        if (json == null || json.isEmpty()) return;
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            if (obj.has("expiries") && obj.get("expiries").isJsonArray()) {
                var arr = obj.getAsJsonArray("expiries");
                for (int i = 0; i < arr.size() && i < PlayerVaultData.TOTAL_ROWS; i++) {
                    this.handler.getVaultData().setRowExpiry(i, arr.get(i).getAsLong());
                }
            }
        } catch (Exception ignored) {}
    }
}
