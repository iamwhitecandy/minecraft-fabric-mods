package com.servercandy.coins.client;

import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.CoinItem;
import com.servercandy.coins.net.ShopActionPayload;
import com.servercandy.coins.shop.ShopCategory;
import com.servercandy.coins.shop.ShopItem;
import com.servercandy.coins.shop.ShopProfile;
import com.servercandy.coins.shop.ShopRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class CandyShopScreen extends Screen {
    private final String initialCategory;
    private final String shopTitle;
    private ShopProfile profile = ShopProfile.ALL;
    private ShopCategory currentCategory = ShopCategory.ALL;

    private boolean isBuyMode = true;

    private List<ShopItem> buyItems = new ArrayList<>();

    private final List<SellableEntry> sellItems = new ArrayList<>();

    private final int windowWidth = 404;
    private final int windowHeight = 224;
    private int winX;
    private int winY;

    // Distance-based auto-close (max 5 blocks from opening pos)
    private double openX;
    private double openY;
    private double openZ;
    private boolean hasOpenPos = false;

    // Grid: 7 columns x 3 rows = 21 items visible at once
    private static final int GRID_COLS = 7;
    private static final int GRID_ROWS = 3;
    private static final int TILE_W = 52;
    private static final int TILE_H = 48;
    private static final int TILE_GAP = 3;
    private static final int GRID_TOTAL_W = GRID_COLS * TILE_W + (GRID_COLS - 1) * TILE_GAP;
    private static final int GRID_TOTAL_H = GRID_ROWS * TILE_H + (GRID_ROWS - 1) * TILE_GAP;

    private int scrollOffset = 0;

    public CandyShopScreen(String category, String title) {
        super(Text.literal(title != null ? title : "Рынок"));
        this.initialCategory = category;
        this.profile = ShopProfile.fromString(category);
        this.shopTitle = (title != null && !title.isEmpty()) ? title : this.profile.getDefaultTitle();
    }

    @Override
    protected void init() {
        super.init();
        this.winX = Math.max(2, (this.width - windowWidth) / 2);
        this.winY = Math.max(2, (this.height - windowHeight) / 2);

        // Record player position when opened for distance auto-closing
        if (!hasOpenPos && client != null && client.player != null) {
            this.openX = client.player.getX();
            this.openY = client.player.getY();
            this.openZ = client.player.getZ();
            this.hasOpenPos = true;
        }

        List<ShopCategory> allowed = profile.getCategories();
        this.currentCategory = allowed.isEmpty() ? ShopCategory.ALL : allowed.get(0);

        if (initialCategory != null) {
            for (ShopCategory cat : allowed) {
                if (cat.name().equalsIgnoreCase(initialCategory)) {
                    currentCategory = cat;
                    break;
                }
            }
        }
        updateItems();
    }

    @Override
    public void tick() {
        super.tick();
        if (hasOpenPos && client != null && client.player != null) {
            double dx = client.player.getX() - openX;
            double dy = client.player.getY() - openY;
            double dz = client.player.getZ() - openZ;
            if (dx * dx + dy * dy + dz * dz > 25.0) {
                this.close();
            }
        }
    }

    private void updateItems() {
        if (isBuyMode) {
            buyItems = ShopRegistry.getForProfile(profile, currentCategory);
        } else {
            updateSellItems();
        }
        scrollOffset = 0;
    }

    private void updateSellItems() {
        sellItems.clear();
        if (client == null || client.player == null) return;
        if (profile == ShopProfile.BANKER) return;

        Set<String> sellableItemIds = new HashSet<>();
        List<ShopItem> allProfileItems = ShopRegistry.getForProfile(profile, ShopCategory.ALL);
        Map<String, ShopItem> itemMap = new HashMap<>();

        for (ShopItem si : allProfileItems) {
            if (!si.isExchange() && si.getSellEarn() > 0) {
                sellableItemIds.add(si.getItemId());
                itemMap.putIfAbsent(si.getItemId(), si);
            }
        }

        Map<String, Integer> countMap = new LinkedHashMap<>();
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            String itemId = Registries.ITEM.getId(stack.getItem()).toString();
            if (sellableItemIds.contains(itemId)) {
                countMap.put(itemId, countMap.getOrDefault(itemId, 0) + stack.getCount());
            }
        }

        for (Map.Entry<String, Integer> entry : countMap.entrySet()) {
            ShopItem si = itemMap.get(entry.getKey());
            if (si != null) {
                sellItems.add(new SellableEntry(si, entry.getValue()));
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.client != null && (this.client.options.inventoryKey.matchesKey(keyCode, scanCode) || keyCode == GLFW.GLFW_KEY_E)) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private int countCoins(Item coin) {
        if (client == null || client.player == null) return 0;
        int count = 0;
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack s = client.player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() == coin) {
                count += s.getCount();
            }
        }
        return count;
    }

    private int countItemInInventory(String itemId) {
        if (client == null || client.player == null) return 0;
        Identifier id = Identifier.tryParse(itemId);
        if (id == null || !Registries.ITEM.containsId(id)) return 0;
        Item item = Registries.ITEM.get(id);
        int count = 0;
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack s = client.player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() == item) {
                count += s.getCount();
            }
        }
        return count;
    }

    private void playClickSound() {
        if (client != null && client.player != null) {
            client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35f, 1.0f);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        if (!isBuyMode && profile != ShopProfile.BANKER) {
            updateSellItems();
        }

        ctx.fill(winX, winY, winX + windowWidth, winY + windowHeight, 0xFA141714);
        ctx.drawBorder(winX, winY, windowWidth, windowHeight, 0xFF2C382E);

        ctx.fill(winX + 1, winY + 1, winX + windowWidth - 1, winY + 20, 0xFF1A221C);
        ctx.fill(winX + 1, winY + 20, winX + windowWidth - 1, winY + 21, 0xFF273529);

        int ironCount = countCoins(CandyCoinsMod.IRON_COIN);
        int silverCount = countCoins(CandyCoinsMod.SILVER_COIN);
        int goldCount = countCoins(CandyCoinsMod.GOLD_COIN);

        int coinsRight = winX + windowWidth - 24;
        int goldX = coinsRight - 40;
        int silverX = goldX - 44;
        int ironX = silverX - 44;
        int balLabelX = ironX - 48;

        // Dynamic Title Trimming to prevent ANY overlap with balance
        int titleMaxW = balLabelX - (winX + 8) - 8;
        String fullTitle = "§8[§2ТОРГОВЛЯ§8] §f" + shopTitle.toUpperCase();
        if (textRenderer.getWidth(fullTitle) > titleMaxW && titleMaxW > 20) {
            fullTitle = textRenderer.trimToWidth(fullTitle, titleMaxW - 8) + "…";
        }
        ctx.drawText(textRenderer, Text.literal(fullTitle), winX + 8, winY + 6, 0xFFFFFF, false);

        ctx.drawText(textRenderer, Text.literal("§7БАЛАНС:"), balLabelX, winY + 6, 0x8FA092, false);

        ctx.drawItem(new ItemStack(CandyCoinsMod.IRON_COIN), ironX, winY + 2);
        ctx.drawText(textRenderer, Text.literal("§f" + ironCount), ironX + 16, winY + 6, 0xCCCCCC, false);

        ctx.drawItem(new ItemStack(CandyCoinsMod.SILVER_COIN), silverX, winY + 2);
        ctx.drawText(textRenderer, Text.literal("§f" + silverCount), silverX + 16, winY + 6, 0xE0E0E0, false);

        ctx.drawItem(new ItemStack(CandyCoinsMod.GOLD_COIN), goldX, winY + 2);
        ctx.drawText(textRenderer, Text.literal("§6" + goldCount), goldX + 16, winY + 6, 0xD4A030, false);

        int closeX = winX + windowWidth - 18;
        int closeY = winY + 4;
        boolean closeHov = mouseX >= closeX && mouseX < closeX + 13 && mouseY >= closeY && mouseY < closeY + 13;
        ctx.fill(closeX, closeY, closeX + 13, closeY + 13, closeHov ? 0xFF5C2020 : 0xFF241616);
        ctx.drawBorder(closeX, closeY, 13, 13, closeHov ? 0xFFB03838 : 0xFF452222);
        ctx.drawText(textRenderer, Text.literal("✕"), closeX + 3, closeY + 2, closeHov ? 0xFFFFFF : 0x8FA092, false);

        if (profile == ShopProfile.BANKER) {
            renderBankerUI(ctx, mouseX, mouseY);
        } else {
            renderShopUI(ctx, mouseX, mouseY);
        }
    }

private void renderBankerUI(DrawContext ctx, int mouseX, int mouseY) {
        ctx.drawText(textRenderer, Text.literal("§7ОБМЕННЫЙ ПУНКТ: §8конвертация армейских монет без комиссии"), winX + 10, winY + 24, 0x8FA092, false);

        int cardW = windowWidth - 16;
        int cardH = 36;
        int startY = winY + 36;

        List<ShopItem> exchanges = buyItems.isEmpty() ? ShopRegistry.getForProfile(profile, ShopCategory.ALL) : buyItems;
        for (int i = 0; i < exchanges.size(); i++) {
            ShopItem it = exchanges.get(i);
            int cardX = winX + 8;
            int cardY = startY + i * (cardH + 3);

            boolean cardHov = mouseX >= cardX && mouseX < cardX + cardW && mouseY >= cardY && mouseY < cardY + cardH;
            ctx.fill(cardX, cardY, cardX + cardW, cardY + cardH, cardHov ? 0xFF19241B : 0xFF131A14);
            ctx.drawBorder(cardX, cardY, cardW, cardH, cardHov ? 0xFF354E3A : 0xFF223025);

            Item inItem = ShopItem.getCoinItem(it.getExchangeInCoin());
            ctx.drawItem(new ItemStack(inItem), cardX + 8, cardY + 10);
            String inText = it.getExchangeInCount() + " " + getCoinName(it.getExchangeInCoin());
            ctx.drawText(textRenderer, Text.literal(inText), cardX + 28, cardY + 14, 0xCCCCCC, false);

            ctx.drawText(textRenderer, Text.literal("§8▶"), cardX + 108, cardY + 14, 0x8FA092, false);

            Item outItem = ShopItem.getCoinItem(it.getExchangeOutCoin());
            ctx.drawItem(new ItemStack(outItem), cardX + 124, cardY + 10);
            String outText = "§2" + it.getExchangeOutCount() + " " + getCoinName(it.getExchangeOutCoin());
            ctx.drawText(textRenderer, Text.literal(outText), cardX + 144, cardY + 14, 0x66BB6A, false);

            int has = countCoins(inItem);
            int maxTrades = has / it.getExchangeInCount();
            boolean canAfford = (maxTrades > 0);

            int btn2W = 54;
            int btn1W = 64;
            int btnH = 20;
            int btn2X = cardX + cardW - btn2W - 8;
            int btn1X = btn2X - btn1W - 6;
            int btnY = cardY + 8;
            boolean b1Hov = mouseX >= btn1X && mouseX < btn1X + btn1W && mouseY >= btnY && mouseY < btnY + btnH;

            int b1Bg = canAfford ? (b1Hov ? 0xFF245724 : 0xFF183B18) : 0xFF151C16;
            int b1Border = canAfford ? (b1Hov ? 0xFF4CD485 : 0xFF2E7D32) : 0xFF223025;
            ctx.fill(btn1X, btnY, btn1X + btn1W, btnY + btnH, b1Bg);
            ctx.drawBorder(btn1X, btnY, btn1W, btnH, b1Border);
            String b1Text = canAfford ? "§fОбменять" : "§8Обменять";
            int b1Tw = textRenderer.getWidth(b1Text);
            ctx.drawText(textRenderer, Text.literal(b1Text), btn1X + (btn1W - b1Tw) / 2, btnY + 6, 0xFFFFFF, false);

            boolean b2Hov = mouseX >= btn2X && mouseX < btn2X + btn2W && mouseY >= btnY && mouseY < btnY + btnH;

            int b2Bg = canAfford ? (b2Hov ? 0xFF1C4566 : 0xFF122E45) : 0xFF151C16;
            int b2Border = canAfford ? (b2Hov ? 0xFF4CA6E5 : 0xFF225580) : 0xFF223025;
            ctx.fill(btn2X, btnY, btn2X + btn2W, btnY + btnH, b2Bg);
            ctx.drawBorder(btn2X, btnY, btn2W, btnH, b2Border);
            String b2Text = canAfford ? ("§fВсё (" + maxTrades + ")") : "§8Всё";
            int b2Tw = textRenderer.getWidth(b2Text);
            ctx.drawText(textRenderer, Text.literal(b2Text), btn2X + (btn2W - b2Tw) / 2, btnY + 6, 0xFFFFFF, false);
        }

        ctx.drawText(textRenderer, Text.literal("§8[КУРС] 10 Железных = 1 Серебряная   |   10 Серебряных = 1 Золотая"), winX + 10, winY + 196, 0x6E8072, false);
        ctx.drawText(textRenderer, Text.literal("§8[ПОДСКАЗКА] Кнопка «Всё» производит размен всех монет из инвентаря"), winX + 10, winY + 208, 0x58695C, false);
    }

private void renderShopUI(DrawContext ctx, int mouseX, int mouseY) {
        renderIconModeButtons(ctx, mouseX, mouseY);

        if (isBuyMode) {
            renderTabs(ctx, mouseX, mouseY);
        } else {
            ctx.drawText(textRenderer, Text.literal("§7СБЫТ ХАБАРА: §8нажмите на предмет в сетке для сбыта"), winX + 105, winY + 26, 0x8FA092, false);
        }

        int gridX = winX + 8;
        int gridY = winY + 41;
        int gridW = windowWidth - 16;
        int gridH = 158;

        ctx.fill(gridX, gridY, gridX + gridW, gridY + gridH, 0xFF0F1410);
        ctx.drawBorder(gridX, gridY, gridW, gridH, 0xFF222E24);

        if (isBuyMode) {
            renderBuyGrid(ctx, mouseX, mouseY, gridX, gridY, gridW, gridH);
            ctx.drawText(textRenderer, Text.literal("§8[ЛКМ] Купить 1 шт.   |   [Shift + ЛКМ] Купить пачку / максимум"), winX + 10, winY + 208, 0x6E8072, false);
        } else {
            renderSellGrid(ctx, mouseX, mouseY, gridX, gridY, gridW, gridH);
            ctx.drawText(textRenderer, Text.literal("§8[ЛКМ] Сдать 1 шт.    |   [Shift + ЛКМ] Сдать все имеющиеся"), winX + 10, winY + 208, 0x6E8072, false);
        }
    }

    private void renderIconModeButtons(DrawContext ctx, int mouseX, int mouseY) {
        int btnY = winY + 22;
        int btnH = 17;

        int buyX = winX + 8;
        int buyW = 44;
        boolean buyHov = mouseX >= buyX && mouseX < buyX + buyW && mouseY >= btnY && mouseY < btnY + btnH;
        int buyBg = isBuyMode ? 0xFF1E3823 : (buyHov ? 0xFF19241B : 0xFF121A14);
        int buyBorder = isBuyMode ? 0xFF36783F : (buyHov ? 0xFF2E4532 : 0xFF202C22);
        ctx.fill(buyX, btnY, buyX + buyW, btnY + btnH, buyBg);
        ctx.drawBorder(buyX, btnY, buyW, btnH, buyBorder);
        ctx.drawText(textRenderer, Text.literal(isBuyMode ? "§fКУПИТЬ" : "§8КУПИТЬ"), buyX + 5, btnY + 5, 0xFFFFFF, false);

        int sellX = winX + 55;
        int sellW = 42;
        boolean sellHov = mouseX >= sellX && mouseX < sellX + sellW && mouseY >= btnY && mouseY < btnY + btnH;
        int sellBg = !isBuyMode ? 0xFF3D2D14 : (sellHov ? 0xFF19241B : 0xFF121A14);
        int sellBorder = !isBuyMode ? 0xFFC88A2E : (sellHov ? 0xFF2E4532 : 0xFF202C22);
        ctx.fill(sellX, btnY, sellX + sellW, btnY + btnH, sellBg);
        ctx.drawBorder(sellX, btnY, sellW, btnH, sellBorder);
        ctx.drawText(textRenderer, Text.literal(!isBuyMode ? "§fСДАТЬ" : "§8СДАТЬ"), sellX + 6, btnY + 5, 0xFFFFFF, false);
    }

    private void renderTabs(DrawContext ctx, int mouseX, int mouseY) {
        List<ShopCategory> categories = profile.getCategories();
        int tabX = winX + 103;
        int tabY = winY + 22;
        int tabH = 17;

        for (ShopCategory cat : categories) {
            String label = getTabLabel(profile, cat);
            int labelW = textRenderer.getWidth(label);
            int curTabW = labelW + 10;

            boolean active = (cat == currentCategory);
            boolean tabHov = mouseX >= tabX && mouseX < tabX + curTabW && mouseY >= tabY && mouseY < tabY + tabH;
            int bgColor = active ? 0xFF243326 : (tabHov ? 0xFF1A261C : 0xFF131A14);
            int borderColor = active ? 0xFF426847 : (tabHov ? 0xFF2E4532 : 0xFF202C22);

            ctx.fill(tabX, tabY, tabX + curTabW, tabY + tabH, bgColor);
            ctx.drawBorder(tabX, tabY, curTabW, tabH, borderColor);
            ctx.drawText(textRenderer, Text.literal(label), tabX + (curTabW - labelW) / 2, tabY + 5,
                active ? 0xFFFFFF : (tabHov ? 0xDDDDDD : 0x8FA092), false);

            tabX += curTabW + 3;
        }
    }

    private void renderBuyGrid(DrawContext ctx, int mouseX, int mouseY, int gridX, int gridY, int gridW, int gridH) {
        int startX = gridX + (gridW - GRID_TOTAL_W) / 2;
        int startY = gridY + (gridH - GRID_TOTAL_H) / 2;

        int startIndex = scrollOffset * GRID_COLS;
        ItemStack hoveredStack = null;
        ShopItem hoveredItem = null;
        int hoveredX = 0, hoveredY = 0;

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                int idx = startIndex + row * GRID_COLS + col;
                if (idx >= buyItems.size()) break;

                ShopItem it = buyItems.get(idx);
                int tileX = startX + col * (TILE_W + TILE_GAP);
                int tileY = startY + row * (TILE_H + TILE_GAP);

                boolean isHovered = mouseX >= tileX && mouseX < tileX + TILE_W
                                 && mouseY >= tileY && mouseY < tileY + TILE_H;

                int tileBg = isHovered ? 0xFF202B22 : 0xFF141B15;
                int tileBorder = isHovered ? 0xFF4EB863 : 0xFF253327;
                ctx.fill(tileX, tileY, tileX + TILE_W, tileY + TILE_H, tileBg);
                ctx.drawBorder(tileX, tileY, TILE_W, TILE_H, tileBorder);

                ItemStack stack = it.createStack();
                if (!stack.isEmpty()) {
                    int iconX = tileX + (TILE_W - 16) / 2;
                    int iconY = tileY + 4;
                    ctx.drawItem(stack, iconX, iconY);
                    ctx.drawItemInSlot(textRenderer, stack, iconX, iconY);

                    if (isHovered) {
                        hoveredStack = stack;
                        hoveredItem = it;
                        hoveredX = mouseX;
                        hoveredY = mouseY;
                    }
                }

                int inInv = countItemInInventory(it.getItemId());
                if (inInv > 0) {
                    ctx.drawText(textRenderer, "§a✓", tileX + TILE_W - 7, tileY + 2, 0x66FF66, false);
                }

                Item coin = ShopItem.getCoinItem(it.getBuyCoin());
                String costStr = String.valueOf(it.getBuyCost());
                int numW = textRenderer.getWidth(costStr);

                int priceBlockW = numW + 16;
                int priceStartX = tileX + (TILE_W - priceBlockW) / 2;

                ctx.drawText(textRenderer, costStr, priceStartX, tileY + 30, 0xFFFFFF, false);
                ctx.drawItem(new ItemStack(coin), priceStartX + numW, tileY + 26);
            }
        }

        int totalRows = (buyItems.size() + GRID_COLS - 1) / GRID_COLS;
        int maxScrollRows = Math.max(0, totalRows - GRID_ROWS);
        if (maxScrollRows > 0) {
            int sbX = gridX + gridW - 6;
            int sbTrackH = gridH - 6;
            int thumbH = Math.max(16, sbTrackH * GRID_ROWS / totalRows);
            int thumbY = gridY + 3 + (sbTrackH - thumbH) * scrollOffset / maxScrollRows;
            ctx.fill(sbX, gridY + 3, sbX + 3, gridY + 3 + sbTrackH, 0xFF141A15);
            ctx.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, 0xFF3D5241);
        }

        if (hoveredStack != null && hoveredItem != null && this.client != null) {
            List<Text> lines = new ArrayList<>(getTooltipFromItem(this.client, hoveredStack));
            lines.add(Text.literal("§8──────────────"));
            lines.add(Text.literal("§aЦена покупки: §f" + hoveredItem.getBuyCost() + " " + getCoinName(hoveredItem.getBuyCoin()) +
                (hoveredItem.getCount() > 1 ? (" (за " + hoveredItem.getCount() + " шт.)") : "")));

            int inInv = countItemInInventory(hoveredItem.getItemId());
            if (inInv > 0) {
                lines.add(Text.literal("§2В вашем инвентаре: §a" + inInv + " шт."));
            }
            lines.add(Text.literal("§7[ЛКМ] Купить 1 шт.   |   [Shift+ЛКМ] Купить максимум"));
            ctx.drawTooltip(textRenderer, lines, hoveredX, hoveredY);
        }
    }

    private void renderSellGrid(DrawContext ctx, int mouseX, int mouseY, int gridX, int gridY, int gridW, int gridH) {
        if (sellItems.isEmpty()) {
            String msg1 = "У вас нет предметов, подходящих для сдачи";
            String msg2 = "Этот торговец не принимает вещи, которые сейчас в инвентаре";
            int w1 = textRenderer.getWidth(msg1);
            int w2 = textRenderer.getWidth(msg2);
            ctx.drawText(textRenderer, Text.literal("§7" + msg1), gridX + (gridW - w1) / 2, gridY + 65, 0x8FA092, false);
            ctx.drawText(textRenderer, Text.literal("§8" + msg2), gridX + (gridW - w2) / 2, gridY + 80, 0x58695C, false);
            return;
        }

        int startX = gridX + (gridW - GRID_TOTAL_W) / 2;
        int startY = gridY + (gridH - GRID_TOTAL_H) / 2;

        int startIndex = scrollOffset * GRID_COLS;
        ItemStack hoveredStack = null;
        SellableEntry hoveredEntry = null;
        int hoveredX = 0, hoveredY = 0;

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                int idx = startIndex + row * GRID_COLS + col;
                if (idx >= sellItems.size()) break;

                SellableEntry entry = sellItems.get(idx);
                int tileX = startX + col * (TILE_W + TILE_GAP);
                int tileY = startY + row * (TILE_H + TILE_GAP);

                boolean isHovered = mouseX >= tileX && mouseX < tileX + TILE_W
                                 && mouseY >= tileY && mouseY < tileY + TILE_H;

                int tileBg = isHovered ? 0xFF2B251A : 0xFF181512;
                int tileBorder = isHovered ? 0xFFE59424 : 0xFF352B1D;
                ctx.fill(tileX, tileY, tileX + TILE_W, tileY + TILE_H, tileBg);
                ctx.drawBorder(tileX, tileY, TILE_W, TILE_H, tileBorder);

                ItemStack stack = entry.shopItem.createStack();
                if (!stack.isEmpty()) {
                    int iconX = tileX + (TILE_W - 16) / 2;
                    int iconY = tileY + 4;
                    ctx.drawItem(stack, iconX, iconY);
                    String countStr = entry.inventoryCount > 1 ? String.valueOf(entry.inventoryCount) : null;
                    ctx.drawItemInSlot(textRenderer, stack, iconX, iconY, countStr);

                    if (isHovered) {
                        hoveredStack = stack;
                        hoveredEntry = entry;
                        hoveredX = mouseX;
                        hoveredY = mouseY;
                    }
                }

                Item coin = ShopItem.getCoinItem(entry.shopItem.getSellCoin());
                String earnStr = "+" + entry.shopItem.getSellEarn();
                int numW = textRenderer.getWidth(earnStr);

                int priceBlockW = numW + 16;
                int priceStartX = tileX + (TILE_W - priceBlockW) / 2;

                ctx.drawText(textRenderer, earnStr, priceStartX, tileY + 30, 0xFFA500, false);
                ctx.drawItem(new ItemStack(coin), priceStartX + numW, tileY + 26);
            }
        }

        int totalRows = (sellItems.size() + GRID_COLS - 1) / GRID_COLS;
        int maxScrollRows = Math.max(0, totalRows - GRID_ROWS);
        if (maxScrollRows > 0) {
            int sbX = gridX + gridW - 6;
            int sbTrackH = gridH - 6;
            int thumbH = Math.max(16, sbTrackH * GRID_ROWS / totalRows);
            int thumbY = gridY + 3 + (sbTrackH - thumbH) * scrollOffset / maxScrollRows;
            ctx.fill(sbX, gridY + 3, sbX + 3, gridY + 3 + sbTrackH, 0xFF141A15);
            ctx.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, 0xFF8A6224);
        }

        if (hoveredStack != null && hoveredEntry != null && this.client != null) {
            List<Text> lines = new ArrayList<>(getTooltipFromItem(this.client, hoveredStack));
            lines.add(Text.literal("§8──────────────"));
            lines.add(Text.literal("§6Вы получите: §e+" + hoveredEntry.shopItem.getSellEarn() + " " + getCoinName(hoveredEntry.shopItem.getSellCoin())));
            lines.add(Text.literal("§2В наличии в инвентаре: §a" + hoveredEntry.inventoryCount + " шт."));
            lines.add(Text.literal("§7[ЛКМ] Сдать 1 шт.   |   [Shift+ЛКМ] Сдать ВСЁ (" + hoveredEntry.inventoryCount + " шт.)"));
            ctx.drawTooltip(textRenderer, lines, hoveredX, hoveredY);
        }
    }

@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) return super.mouseClicked(mouseX, mouseY, button);

        int closeX = winX + windowWidth - 18;
        int closeY = winY + 4;
        if (mouseX >= closeX && mouseX < closeX + 13 && mouseY >= closeY && mouseY < closeY + 13) {
            playClickSound();
            this.close();
            return true;
        }

        if (profile == ShopProfile.BANKER) {
            return handleBankerClick(mouseX, mouseY);
        }

        int btnY = winY + 22;
        int btnH = 17;

        if (mouseX >= winX + 8 && mouseX < winX + 8 + 44 && mouseY >= btnY && mouseY < btnY + btnH) {
            if (!isBuyMode) {
                isBuyMode = true;
                playClickSound();
                updateItems();
            }
            return true;
        }

        if (mouseX >= winX + 55 && mouseX < winX + 55 + 42 && mouseY >= btnY && mouseY < btnY + btnH) {
            if (isBuyMode) {
                isBuyMode = false;
                playClickSound();
                updateItems();
            }
            return true;
        }

        if (isBuyMode && handleTabClick(mouseX, mouseY)) return true;

        if (isBuyMode) {
            return handleBuyGridClick(mouseX, mouseY);
        } else {
            return handleSellGridClick(mouseX, mouseY);
        }
    }

    private boolean handleBankerClick(double mouseX, double mouseY) {
        int cardW = windowWidth - 16;
        int cardH = 36;
        int startY = winY + 36;

        List<ShopItem> exchanges = buyItems.isEmpty() ? ShopRegistry.getForProfile(profile, ShopCategory.ALL) : buyItems;
        for (int i = 0; i < exchanges.size(); i++) {
            ShopItem it = exchanges.get(i);
            int cardX = winX + 8;
            int cardY = startY + i * (cardH + 3);

            int btn2W = 54;
            int btn1W = 64;
            int btnH = 20;
            int btn2X = cardX + cardW - btn2W - 8;
            int btn1X = btn2X - btn1W - 6;
            int btnY = cardY + 8;

            if (mouseX >= btn1X && mouseX < btn1X + btn1W && mouseY >= btnY && mouseY < btnY + btnH) {
                playClickSound();
                ClientPlayNetworking.send(new ShopActionPayload(it.getId(), true, 1));
                return true;
            }

            if (mouseX >= btn2X && mouseX < btn2X + btn2W && mouseY >= btnY && mouseY < btnY + btnH) {
                playClickSound();
                ClientPlayNetworking.send(new ShopActionPayload(it.getId(), true, 999));
                return true;
            }
        }
        return false;
    }

    private boolean handleTabClick(double mouseX, double mouseY) {
        List<ShopCategory> categories = profile.getCategories();
        int tabX = winX + 103;
        int tabY = winY + 22;
        int tabH = 17;

        for (ShopCategory cat : categories) {
            String label = getTabLabel(profile, cat);
            int labelW = textRenderer.getWidth(label);
            int curTabW = labelW + 10;

            if (mouseX >= tabX && mouseX < tabX + curTabW && mouseY >= tabY && mouseY < tabY + tabH) {
                if (currentCategory != cat) {
                    currentCategory = cat;
                    playClickSound();
                    updateItems();
                }
                return true;
            }
            tabX += curTabW + 3;
        }
        return false;
    }

    private boolean handleBuyGridClick(double mouseX, double mouseY) {
        int gridX = winX + 8;
        int gridY = winY + 41;
        int gridW = windowWidth - 16;
        int gridH = 158;

        int startX = gridX + (gridW - GRID_TOTAL_W) / 2;
        int startY = gridY + (gridH - GRID_TOTAL_H) / 2;
        int startIndex = scrollOffset * GRID_COLS;

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                int idx = startIndex + row * GRID_COLS + col;
                if (idx >= buyItems.size()) return false;

                int tileX = startX + col * (TILE_W + TILE_GAP);
                int tileY = startY + row * (TILE_H + TILE_GAP);

                if (mouseX >= tileX && mouseX < tileX + TILE_W
                    && mouseY >= tileY && mouseY < tileY + TILE_H) {

                    ShopItem it = buyItems.get(idx);
                    int qty = hasShiftDown() ? 999 : 1;
                    playClickSound();
                    ClientPlayNetworking.send(new ShopActionPayload(it.getId(), true, qty));
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleSellGridClick(double mouseX, double mouseY) {
        int gridX = winX + 8;
        int gridY = winY + 41;
        int gridW = windowWidth - 16;
        int gridH = 158;

        int startX = gridX + (gridW - GRID_TOTAL_W) / 2;
        int startY = gridY + (gridH - GRID_TOTAL_H) / 2;
        int startIndex = scrollOffset * GRID_COLS;

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                int idx = startIndex + row * GRID_COLS + col;
                if (idx >= sellItems.size()) return false;

                int tileX = startX + col * (TILE_W + TILE_GAP);
                int tileY = startY + row * (TILE_H + TILE_GAP);

                if (mouseX >= tileX && mouseX < tileX + TILE_W
                    && mouseY >= tileY && mouseY < tileY + TILE_H) {

                    SellableEntry entry = sellItems.get(idx);
                    int qty = hasShiftDown() ? 999 : 1;
                    playClickSound();
                    ClientPlayNetworking.send(new ShopActionPayload(entry.shopItem.getId(), false, qty));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (profile == ShopProfile.BANKER) return false;

        int totalCount = isBuyMode ? buyItems.size() : sellItems.size();
        int totalRows = (totalCount + GRID_COLS - 1) / GRID_COLS;
        int maxScrollRows = Math.max(0, totalRows - GRID_ROWS);

        if (maxScrollRows > 0) {
            if (verticalAmount > 0) {
                scrollOffset = Math.max(0, scrollOffset - 1);
                return true;
            } else if (verticalAmount < 0) {
                scrollOffset = Math.min(maxScrollRows, scrollOffset + 1);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

private String getTabLabel(ShopProfile prof, ShopCategory cat) {
        if (prof == ShopProfile.ALL) {
            switch (cat) {
                case ALL: return "Все";
                case AMMO: return "Патроны";
                case WEAPONS: return "Оружие";
                case ATTACHMENTS: return "Обвесы";
                case MEDICAL: return "Мед.";
                case FOOD: return "Еда";
                case SURVIVAL: return "Броня";
                case PARTS: return "Детали";
                case EXCHANGE: return "Обмен";
                default: return cat.name();
            }
        }
        switch (cat) {
            case ALL: return "Все товары";
            case AMMO: return "Патроны";
            case WEAPONS: return "Оружие";
            case ATTACHMENTS: return "Обвесы";
            case MEDICAL: return "Медикаменты";
            case FOOD: return "Провизия";
            case SURVIVAL: return "Снаряжение";
            case PARTS: return "Запчасти";
            case EXCHANGE: return "Обмен валют";
            default: return cat.name();
        }
    }

    private String getCoinName(CoinItem.Type type) {
        if (type == CoinItem.Type.IRON) return "железных";
        if (type == CoinItem.Type.SILVER) return "серебряных";
        if (type == CoinItem.Type.GOLD) return "золотых";
        return "";
    }

private static class SellableEntry {
        final ShopItem shopItem;
        int inventoryCount;

        SellableEntry(ShopItem shopItem, int inventoryCount) {
            this.shopItem = shopItem;
            this.inventoryCount = inventoryCount;
        }
    }
}
