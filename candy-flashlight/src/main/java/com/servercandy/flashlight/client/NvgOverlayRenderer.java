package com.servercandy.flashlight.client;

import com.servercandy.flashlight.item.TacticalDeviceItem;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;

public class NvgOverlayRenderer {
    public static boolean isDeviceActive = false;
    public static int deviceCharge = TacticalDeviceItem.MAX_CHARGE;
    public static boolean isNvgActive = false;

    private static final Identifier NVG_VIGNETTE = Identifier.of("candy_flashlight", "textures/gui/nvg_vignette.png");

    /**
     * Renders tactical NVG optics (phosphor green tint + optic vignette mask)
     * inside InGameHud.renderMiscOverlays at z = -90.
     * 
     * This guarantees that the 3D world view is rendered with the NVG optical effect,
     * while the player's entire HUD (hotbar, health hearts, armor, water, thirst,
     * hunger, crosshair) is rendered ON TOP and NEVER obscured or blocked!
     */
    public static void renderOptics(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        if (!client.options.getPerspective().isFirstPerson()) return;
        if (!isNvgActive) return;

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        context.fill(0, 0, width, height, -90, 0x2211FF44);

        context.setShaderColor(0.1F, 0.9F, 0.3F, 0.85F);
        context.drawTexture(NVG_VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    public static void renderHudBadge(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        if (isDeviceActive) {
            int width = context.getScaledWindowWidth();
            float ratio = (float) deviceCharge / (float) TacticalDeviceItem.MAX_CHARGE;
            int percent = Math.round(ratio * 100.0f);

            int color = percent > 50 ? 0xFF55FF55 : (percent > 20 ? 0xFFFFFF55 : 0xFFFF5555);
            String label = (isNvgActive ? "NVG" : "FLASHLIGHT") + " " + percent + "%";

            int textWidth = client.textRenderer.getWidth(label);
            int x = width - textWidth - 12;
            int y = 10;

            context.fill(x - 4, y - 2, x + textWidth + 4, y + 10, 0x90000000);
            context.drawText(client.textRenderer, label, x, y, color, true);
        }
    }
}
