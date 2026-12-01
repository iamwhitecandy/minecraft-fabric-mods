package com.servercandy.flashlight.mixin;

import com.servercandy.flashlight.client.NvgOverlayRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderMiscOverlays", at = @At("TAIL"))
    private void candyFlashlight$renderNvgOptics(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        NvgOverlayRenderer.renderOptics(context, tickCounter);
    }
}
