package com.servercandy.coins.trade.client;

import com.servercandy.coins.trade.CandyTradeScreenHandler;
import com.servercandy.coins.trade.net.TradeActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class CandyTradeScreen extends HandledScreen<CandyTradeScreenHandler> {
    private static final int WINDOW_WIDTH = 256;
    private static final int WINDOW_HEIGHT = 216;

    private TextFieldWidget coinsInputField;
    private ButtonWidget okButton;
    private ButtonWidget readyButton;
    private ButtonWidget cancelButton;

    private boolean localReady = false;
    private int localCountdown = -1;

    public CandyTradeScreen(CandyTradeScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = WINDOW_WIDTH;
        this.backgroundHeight = WINDOW_HEIGHT;
        this.playerInventoryTitleY = 114;
        this.playerInventoryTitleX = 47;
    }

    @Override
    protected void init() {
        super.init();
        this.x = (this.width - WINDOW_WIDTH) / 2;
        this.y = (this.height - WINDOW_HEIGHT) / 2;

        coinsInputField = new TextFieldWidget(this.textRenderer, this.x + 10, this.y + 96, 52, 16, Text.literal("0"));
        coinsInputField.setMaxLength(6);
        coinsInputField.setTextPredicate(s -> s.matches("\\d*"));
        coinsInputField.setText(String.valueOf(this.handler.getMyCoins()));
        this.addDrawableChild(coinsInputField);

        okButton = ButtonWidget.builder(Text.literal("ОК"), btn -> submitCoins())
                .dimensions(this.x + 64, this.y + 96, 26, 16)
                .build();
        this.addDrawableChild(okButton);

        readyButton = ButtonWidget.builder(Text.literal("§cНЕ ГОТОВ"), btn -> toggleReady())
                .dimensions(this.x + 102, this.y + 44, 52, 20)
                .build();
        this.addDrawableChild(readyButton);

        cancelButton = ButtonWidget.builder(Text.literal("§7Отмена"), btn -> cancelTrade())
                .dimensions(this.x + 102, this.y + 68, 52, 16)
                .build();
        this.addDrawableChild(cancelButton);
    }

    private void submitCoins() {
        String txt = coinsInputField.getText().trim();
        int val = 0;
        if (!txt.isEmpty()) {
            try {
                val = Integer.parseInt(txt);
            } catch (NumberFormatException ignored) {}
        }
        ClientPlayNetworking.send(new TradeActionPayload(TradeActionPayload.ACTION_SET_COINS, val, false));
    }

    private void toggleReady() {
        localReady = !localReady;
        ClientPlayNetworking.send(new TradeActionPayload(TradeActionPayload.ACTION_SET_READY, 0, localReady));
    }

    private void cancelTrade() {
        ClientPlayNetworking.send(new TradeActionPayload(TradeActionPayload.ACTION_CANCEL, 0, false));
        this.close();
    }

    public void updateSync(boolean myReady, boolean partnerReady, int myCoins, int partnerCoins, int countdownSeconds) {
        this.localReady = myReady;
        this.localCountdown = countdownSeconds;

        if (this.handler != null) {
            this.handler.updateSync(myReady, partnerReady, myCoins, partnerCoins, countdownSeconds);
        }

        if (readyButton != null) {
            readyButton.setMessage(Text.literal(myReady ? "§a[✔ ГОТОВ]" : "§c[ НЕ ГОТОВ ]"));
        }

        if (coinsInputField != null && !coinsInputField.isFocused()) {
            coinsInputField.setText(String.valueOf(myCoins));
        }
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();

        if (readyButton != null && handler != null) {
            boolean isReady = handler.isMyReady();
            readyButton.setMessage(Text.literal(isReady ? "§a[✔ ГОТОВ]" : "§c[ НЕ ГОТОВ ]"));
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (coinsInputField != null && coinsInputField.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                submitCoins();
                coinsInputField.setFocused(false);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                coinsInputField.setFocused(false);
                return true;
            }
            return coinsInputField.keyPressed(keyCode, scanCode, modifiers);
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            cancelTrade();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (coinsInputField != null && coinsInputField.isFocused()) {
            return coinsInputField.charTyped(chr, modifiers);
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int left = this.x;
        int top = this.y;

        context.fill(left, top, left + backgroundWidth, top + backgroundHeight, 0xFA141714);

        context.drawBorder(left, top, backgroundWidth, backgroundHeight, 0xFF2C382E);

        context.fill(left + 1, top + 1, left + backgroundWidth - 1, top + 17, 0xFF1A221C);
        context.fill(left + 1, top + 17, left + backgroundWidth - 1, top + 18, 0xFF273529);

        context.fill(left + 8, top + 18, left + 102, top + 94, 0x500C100D);
        context.drawBorder(left + 8, top + 18, 94, 76, handler.isMyReady() ? 0xFF2E7D32 : 0xFF334537);

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 5; c++) {
                drawSlotBg(context, left + 9 + c * 18, top + 19 + r * 18);
            }
        }

        context.fill(left + 154, top + 18, left + 248, top + 94, 0x500C100D);
        context.drawBorder(left + 154, top + 18, 94, 76, handler.isPartnerReady() ? 0xFF2E7D32 : 0xFF543030);

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 5; c++) {
                drawSlotBg(context, left + 155 + c * 18, top + 19 + r * 18);
            }
        }

        context.fill(left + 101, top + 18, left + 155, top + 114, 0x40101411);
        context.drawBorder(left + 101, top + 18, 54, 96, 0xFF253327);

        int invStartX = left + 47;
        int invStartY = top + 126;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                drawSlotBg(context, invStartX + c * 18, invStartY + r * 18);
            }
        }
        for (int c = 0; c < 9; c++) {
            drawSlotBg(context, invStartX + c * 18, top + 186);
        }

        context.fill(left + 154, top + 98, left + 248, top + 114, 0x60101411);
        context.drawBorder(left + 154, top + 98, 94, 16, 0xFF334537);
    }

    private void drawSlotBg(DrawContext context, int x, int y) {
        context.fill(x, y, x + 18, y + 18, 0x80131814);
        context.drawBorder(x, y, 18, 18, 0xFF253327);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer, Text.literal("§7[ВЫ] §fОТДАЁТЕ (20)"), 10, 5, 0xCCCCCC, false);

        String partnerTitle = "§f" + handler.getPartnerName().toUpperCase() + " §7(20)";
        int partnerTitleW = this.textRenderer.getWidth(partnerTitle);
        context.drawText(this.textRenderer, Text.literal(partnerTitle), 246 - partnerTitleW, 5, 0xCCCCCC, false);

        int countdown = handler.getCountdownSeconds();
        if (countdown > 0) {
            String countText = "§6§l" + countdown + " с";
            int countW = this.textRenderer.getWidth(countText);
            context.drawText(this.textRenderer, Text.literal(countText), (backgroundWidth - countW) / 2, 28, 0xFFFFFF, false);
        } else if (handler.isMyReady() && handler.isPartnerReady()) {
            String readyText = "§2§lГОТОВО";
            int w = this.textRenderer.getWidth(readyText);
            context.drawText(this.textRenderer, Text.literal(readyText), (backgroundWidth - w) / 2, 28, 0xFFFFFF, false);
        } else {
            String status = handler.isPartnerReady() ? "§2НАПАРНИК ✔" : "§8ОЖИДАНИЕ";
            int w = this.textRenderer.getWidth(status);
            context.drawText(this.textRenderer, Text.literal(status), (backgroundWidth - w) / 2, 28, 0xFFFFFF, false);
        }

        // Partner coins value inside the right box (X: 154..248, Y: 98..114)
        String partCoinsText = "§8ДОПЛАТА: §6🍬 §f" + handler.getPartnerCoins();
        int pcW = this.textRenderer.getWidth(partCoinsText);
        context.drawText(this.textRenderer, Text.literal(partCoinsText), 154 + (94 - pcW) / 2, 102, 0xFFFFFF, false);

        context.drawText(this.textRenderer, Text.literal("§8РЮКЗАК ВЫЖИВШЕГО"), this.playerInventoryTitleX, this.playerInventoryTitleY, 0x8FA092, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
