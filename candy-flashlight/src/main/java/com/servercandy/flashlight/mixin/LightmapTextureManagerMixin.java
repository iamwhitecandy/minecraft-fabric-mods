package com.servercandy.flashlight.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
public abstract class LightmapTextureManagerMixin {

    private static final float NIGHT_DARKNESS_LEVEL = 0.05F; // Dark DayZ style night

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getSkyBrightness(F)F"))
    private float candyFlashlight$modifySkyBrightness(ClientWorld world, float delta) {
        float original = world.getSkyBrightness(delta);
        // During day (original >= 0.25F), keep 100% natural vanilla daytime lighting and vivid colors
        if (original >= 0.25F) {
            return original;
        }

        float t = original / 0.25F; // 0.0 at midnight, 1.0 at transition
        return original * (NIGHT_DARKNESS_LEVEL + (1.0F - NIGHT_DARKNESS_LEVEL) * t);
    }

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;", ordinal = 1))
    private Object candyFlashlight$clampGammaAtNight(SimpleOption<?> option) {
        Object val = option.getValue();
        if (val instanceof Double d && d > 0.0) {
            ClientWorld world = MinecraftClient.getInstance().world;
            if (world == null) return val;

            float skyBrightness = world.getSkyBrightness(1.0F);
            // Day: skyBrightness >= 0.35F -> keep full user brightness!
            if (skyBrightness >= 0.35F) {
                return val;
            }

            float nightFactor = Math.clamp((0.35F - skyBrightness) / 0.35F, 0.0F, 1.0F);
            return d * (1.0 - (double) nightFactor);
        }
        return val;
    }
}
