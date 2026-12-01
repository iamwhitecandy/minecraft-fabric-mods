package com.adminlootspawner.client.render;

import com.adminlootspawner.block.entity.LootSpawnerBlockEntity;
import com.adminlootspawner.data.LootProfile;
import com.adminlootspawner.data.LootProfileManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.*;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import org.joml.Matrix4f;

public class LootSpawnerBlockEntityRenderer implements BlockEntityRenderer<LootSpawnerBlockEntity> {

    private final TextRenderer textRenderer;

    public LootSpawnerBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
        this.textRenderer = ctx.getTextRenderer();
    }

    @Override
    public void render(LootSpawnerBlockEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.getAbilities().creativeMode) {
            return;
        }

        LootProfile profile = LootProfileManager.getProfile(entity.getProfileId());
        int color = profile.getColor();
        float r = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;

        matrices.push();
        VertexConsumer lineBuffer = vertexConsumers.getBuffer(RenderLayer.getLines());
        WorldRenderer.drawBox(matrices, lineBuffer, new Box(0.005, 0.005, 0.005, 0.995, 0.995, 0.995), r, g, b, 1.0f);
        matrices.pop();

        matrices.push();
        matrices.translate(0.5, 1.35, 0.5);
        matrices.multiply(client.getEntityRenderDispatcher().getRotation());
        matrices.scale(-0.025f, -0.025f, 0.025f);

        Matrix4f matrix4f = matrices.peek().getPositionMatrix();

        String title = "✦ " + profile.getDisplayName() + " ✦";
        float titleX = -textRenderer.getWidth(title) / 2.0f;
        textRenderer.draw(Text.literal(title), titleX, 0, color, false, matrix4f, vertexConsumers, TextRenderer.TextLayerType.SEE_THROUGH, 0x88000000, 15728880);

        long intervalTicks = profile.getCycleIntervalSeconds() * 20L;
        long elapsed = client.world != null && entity.getLastSpawnWorldTime() > 0
                ? client.world.getTime() - entity.getLastSpawnWorldTime()
                : 0;
        long remainingTicks = Math.max(0, intervalTicks - elapsed);
        long remainingSeconds = remainingTicks / 20;
        long minutes = remainingSeconds / 60;
        long seconds = remainingSeconds % 60;

        String timerText = String.format("Спавн: %02d:%02d", minutes, seconds);
        float timerX = -textRenderer.getWidth(timerText) / 2.0f;
        textRenderer.draw(Text.literal(timerText), timerX, 10, 0xFFFFFF, false, matrix4f, vertexConsumers, TextRenderer.TextLayerType.SEE_THROUGH, 0x88000000, 15728880);

        matrices.pop();
    }
}
