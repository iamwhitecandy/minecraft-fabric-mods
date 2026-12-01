package com.servercandy.dayzlogout.client.gui;

import com.servercandy.dayzlogout.network.SafeExitCancelPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

@Environment(EnvType.CLIENT)
public class SafeExitScreen extends Screen {
    private static SafeExitScreen currentScreen = null;

    private int remainingTicks = 20 * 20;
    private int maxTicks = 20 * 20;
    private int damageFlashTicks = 0;
    private boolean safeExitActive = true;
    private boolean isDisconnecting = false;

    public SafeExitScreen() {
        super(Text.translatable("dayzlogout.screen.safe_exit_title"));
        currentScreen = this;
    }

    public static SafeExitScreen getCurrent() {
        return currentScreen;
    }

    public void updateStatus(int remainingTicks, int maxTicks, boolean damageReset, boolean active) {
        this.remainingTicks = remainingTicks;
        this.maxTicks = maxTicks;
        this.safeExitActive = active;

        if (damageReset) {
            this.damageFlashTicks = 40;
            if (this.client != null) {
                this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_HURT, 1.0f));
            }
        }

        if (!active) {
            this.isDisconnecting = true;
        }
    }

    @Override
    protected void init() {
        super.init();
        currentScreen = this;

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("dayzlogout.button.cancel").formatted(Formatting.YELLOW),
                button -> onCancelClicked()
        ).dimensions(this.width / 2 - 60, this.height / 2 + 55, 120, 24).build());
    }

    private void onCancelClicked() {
        if (safeExitActive && !isDisconnecting) {
            safeExitActive = false;
            ClientPlayNetworking.send(new SafeExitCancelPayload());
        }
        if (this.client != null && this.client.world != null) {
            this.client.setScreen(null);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (damageFlashTicks > 0) {
            damageFlashTicks--;
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x66000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title.copy().formatted(Formatting.BOLD, Formatting.WHITE), centerX, centerY - 65, 0xFFFFFF);

        int remainingSec = (remainingTicks + 19) / 20;
        Formatting timerColor = (damageFlashTicks > 0) ? Formatting.RED : (remainingSec > 10 ? Formatting.GREEN : (remainingSec > 5 ? Formatting.YELLOW : Formatting.GOLD));
        Text timerText = Text.translatable("dayzlogout.screen.remaining_time", remainingSec).formatted(timerColor, Formatting.BOLD);

        context.getMatrices().push();
        context.getMatrices().translate(centerX, centerY - 35, 0);
        context.getMatrices().scale(1.8f, 1.8f, 1.8f);
        context.drawCenteredTextWithShadow(this.textRenderer, timerText, 0, 0, 0xFFFFFF);
        context.getMatrices().pop();

        if (damageFlashTicks > 0) {
            boolean blink = (damageFlashTicks / 5) % 2 == 0;
            if (blink) {
                Text warningText = Text.translatable("dayzlogout.screen.damage_warning").formatted(Formatting.RED, Formatting.BOLD);
                context.drawCenteredTextWithShadow(this.textRenderer, warningText, centerX, centerY + 10, 0xFF5555);
            }
        } else {
            Text infoText = Text.translatable("dayzlogout.screen.info").formatted(Formatting.GRAY);
            context.drawCenteredTextWithShadow(this.textRenderer, infoText, centerX, centerY + 15, 0xAAAAAA);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (safeExitActive && !isDisconnecting) {
            safeExitActive = false;
            ClientPlayNetworking.send(new SafeExitCancelPayload());
        }
        super.close();
        currentScreen = null;
    }

    @Override
    public void removed() {
        super.removed();
        if (safeExitActive && !isDisconnecting) {
            safeExitActive = false;
            ClientPlayNetworking.send(new SafeExitCancelPayload());
        }
        currentScreen = null;
    }
}
