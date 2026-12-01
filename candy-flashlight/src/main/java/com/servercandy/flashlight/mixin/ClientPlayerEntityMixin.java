package com.servercandy.flashlight.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EntityPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientPlayerEntity.class, priority = 2000)
public class ClientPlayerEntityMixin {

    @Inject(
        method = "tickMovement",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;tickMovement()V")
    )
    private void candyFlashlight$allowCrawlingJump(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.options.jumpKey.isPressed() && candyFlashlight$isCrawling(self)) {
            self.input.jumping = true;
        }
    }

    @Unique
    private static boolean candyFlashlight$isCrawling(ClientPlayerEntity player) {
        if (player.isTouchingWater() || player.isInLava()) return false;
        EntityPose pose = player.getPose();
        return pose == EntityPose.SWIMMING || "CRAWLING".equals(pose.name());
    }
}
