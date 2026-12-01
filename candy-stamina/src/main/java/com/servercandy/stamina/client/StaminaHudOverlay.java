package com.servercandy.stamina.client;

import com.servercandy.stamina.config.StaminaConfig;
import com.servercandy.stamina.data.PlayerStaminaAccess;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public class StaminaHudOverlay {
    private static float displayStamina = 100.0f;
    private static float alpha = 0.0f;

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        if (client.player.isCreative() || client.player.isSpectator()) {
            return;
        }

        if (!(client.player instanceof PlayerStaminaAccess access)) {
            return;
        }

        StaminaConfig config = StaminaConfig.get();
        float currentStamina = access.candyStamina$getStamina();
        float maxStamina = config.maxStamina;
        boolean exhausted = access.candyStamina$isExhausted();

        displayStamina += (currentStamina - displayStamina) * 0.25f;

        boolean shouldShow = !config.hudAutoHide || currentStamina < (maxStamina - 0.5f) || exhausted;
        if (shouldShow) {
            alpha = Math.min(1.0f, alpha + 0.2f);
        } else {
            alpha = Math.max(0.0f, alpha - 0.03f);
        }

        if (alpha <= 0.01f) {
            return;
        }

        int screenHeight = context.getScaledWindowHeight();

        // Vertical bar placed on the left side of the screen
        int barWidth = 4;
        int barHeight = 60;
        int x = 12 + config.hudXOffset;
        int y = (screenHeight / 2) - (barHeight / 2) + config.hudYOffset;

        int alphaInt = (int) (alpha * 255) & 0xFF;
        int alphaMask = alphaInt << 24;

        int borderColor = alphaMask | 0x1A1A1A;
        context.fill(x - 1, y - 1, x + barWidth + 1, y + barHeight + 1, borderColor);

        int bgColor = alphaMask | 0x333333;
        context.fill(x, y, x + barWidth, y + barHeight, bgColor);

        // Filled progress (grows upwards from bottom)
        float progress = Math.clamp(displayStamina / maxStamina, 0.0f, 1.0f);
        int filledHeight = (int) (barHeight * progress);

        if (filledHeight > 0) {
            int fillColor;
            if (exhausted || currentStamina <= config.minStaminaToJump) {
                long time = System.currentTimeMillis();
                boolean flash = (time / 200) % 2 == 0;
                fillColor = alphaMask | (flash ? 0xFF2222 : 0xAA0000);
            } else if (currentStamina <= config.minStaminaToSprint) {
                // Amber/Orange warning
                fillColor = alphaMask | 0xFF8800;
            } else {
                fillColor = alphaMask | 0xFFBB00;
            }

            int fillY = y + barHeight - filledHeight;
            context.fill(x, fillY, x + barWidth, y + barHeight, fillColor);

            // Highlight top pixel row of filled vertical bar
            int highlightColor = alphaMask | 0xFFE066;
            if (exhausted) {
                highlightColor = alphaMask | 0xFF7777;
            }
            context.fill(x, fillY, x + barWidth, fillY + 1, highlightColor);
        }

        // Segment notches for reference (e.g. at 20% sprint threshold and 50%)
        int notchColor = alphaMask | 0x222222;
        int notch20Y = y + barHeight - (int) (barHeight * 0.2f);
        int notch50Y = y + barHeight - (int) (barHeight * 0.5f);
        context.fill(x, notch20Y, x + barWidth, notch20Y + 1, notchColor);
        context.fill(x, notch50Y, x + barWidth, notch50Y + 1, notchColor);

        int iconColor = exhausted ? (alphaMask | 0xFF2222) : (alphaMask | 0xFFCC00);
        int iconX = x;
        int iconY = y - 9;
        context.fill(iconX + 1, iconY, iconX + 3, iconY + 2, iconColor);
        context.fill(iconX, iconY + 2, iconX + 4, iconY + 3, iconColor);
        context.fill(iconX + 1, iconY + 3, iconX + 3, iconY + 5, iconColor);
        context.fill(iconX + 1, iconY + 5, iconX + 2, iconY + 7, iconColor);
    }
}
