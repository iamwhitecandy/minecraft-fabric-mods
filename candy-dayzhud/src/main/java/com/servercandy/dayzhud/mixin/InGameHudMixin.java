package com.servercandy.dayzhud.mixin;

import com.servercandy.dayzhud.client.DayzHudOverlay;
import com.servercandy.dayzhud.config.DayzHudConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void candyDayzHud$cancelExperienceBar(DrawContext context, int x, CallbackInfo ci) {
        if (DayzHudConfig.get().hideVanillaXp) {
            ci.cancel();
        }
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void candyDayzHud$cancelExperienceLevel(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (DayzHudConfig.get().hideVanillaXp) {
            ci.cancel();
        }
    }

    @Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
    private static void candyDayzHud$cancelArmor(DrawContext context, PlayerEntity player, int i, int j, int k, int x, CallbackInfo ci) {
        if (DayzHudConfig.get().hideVanillaStatusBars) {
            ci.cancel();
        }
    }

    @Inject(method = "renderHealthBar", at = @At("HEAD"), cancellable = true)
    private void candyDayzHud$cancelHealthBar(DrawContext context, PlayerEntity player, int x, int y, int lines, int regeneratingHeartIndex, float maxHealth, int lastHealth, int health, int absorption, boolean blinking, CallbackInfo ci) {
        if (DayzHudConfig.get().hideVanillaStatusBars) {
            ci.cancel();
        }
    }

    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void candyDayzHud$cancelFood(DrawContext context, PlayerEntity player, int top, int right, CallbackInfo ci) {
        if (DayzHudConfig.get().hideVanillaStatusBars) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void candyDayzHud$onRender(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        DayzHudOverlay.render(context, tickCounter);
    }
}
