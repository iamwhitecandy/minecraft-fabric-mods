package com.servercandy.dayzhud.mixin;

import com.servercandy.dayzhud.config.DayzHudConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {

    @Inject(
        method = "renderLabelIfPresent(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cancelLabelIfOccluded(
        AbstractClientPlayerEntity entity,
        Text text,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        float tickDelta,
        CallbackInfo ci
    ) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        if (entity == client.player) return;

        DayzHudConfig config = DayzHudConfig.get();
        if (config == null || !config.hideNametagsThroughBlocks) return;

        Vec3d cameraPos = client.gameRenderer.getCamera().getPos();
        Vec3d eyePos = entity.getEyePos();

        double maxDist = config.maxNametagDistance;
        if (maxDist > 0) {
            double distSq = cameraPos.squaredDistanceTo(eyePos);
            if (distSq > maxDist * maxDist) {
                ci.cancel();
                return;
            }
        }

        RaycastContext eyeCtx = new RaycastContext(
            cameraPos,
            eyePos,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            client.player
        );
        if (client.world.raycast(eyeCtx).getType() == HitResult.Type.MISS) {
            return;
        }

        Vec3d headTop = entity.getPos().add(0.0, entity.getHeight(), 0.0);
        RaycastContext headCtx = new RaycastContext(
            cameraPos,
            headTop,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            client.player
        );
        if (client.world.raycast(headCtx).getType() == HitResult.Type.MISS) {
            return;
        }

        Vec3d chestPos = entity.getPos().add(0.0, entity.getHeight() * 0.55, 0.0);
        RaycastContext chestCtx = new RaycastContext(
            cameraPos,
            chestPos,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            client.player
        );
        if (client.world.raycast(chestCtx).getType() == HitResult.Type.MISS) {
            return;
        }

        ci.cancel();
    }
}
