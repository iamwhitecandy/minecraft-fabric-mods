package com.servercandy.dayzlogout.client.render;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.servercandy.dayzlogout.entity.CombatDummyEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Environment(EnvType.CLIENT)
public class CombatDummyRenderer extends BipedEntityRenderer<CombatDummyEntity, PlayerEntityModel<CombatDummyEntity>> {

    private final PlayerEntityModel<CombatDummyEntity> wideModel;
    private final PlayerEntityModel<CombatDummyEntity> slimModel;
    private final Map<UUID, SkinSupplierEntry> skinCache = new ConcurrentHashMap<>();

    private static class SkinSupplierEntry {
        final String skinValue;
        final Supplier<SkinTextures> supplier;

        SkinSupplierEntry(String skinValue, Supplier<SkinTextures> supplier) {
            this.skinValue = skinValue;
            this.supplier = supplier;
        }
    }

    public CombatDummyRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.5f);
        this.wideModel = this.model;
        this.slimModel = new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM), true);

        this.addFeature(new ArmorFeatureRenderer<>(this,
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_INNER_ARMOR)),
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getModelManager()));
        this.addFeature(new HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer()));
    }

    public SkinTextures getSkin(CombatDummyEntity entity) {
        UUID uuid = entity.getOwnerUuid();
        if (uuid == null) {
            uuid = entity.getUuid();
        }

        String skinValue = entity.getSkinValue();
        SkinSupplierEntry entry = skinCache.get(uuid);

        if (entry == null || !Objects.equals(entry.skinValue, skinValue)) {
            GameProfile profile = new GameProfile(uuid, entity.getOwnerName());
            if (skinValue != null && !skinValue.isEmpty()) {
                String sig = entity.getSkinSignature();
                profile.getProperties().put("textures", new Property("textures", skinValue, (sig != null && !sig.isEmpty()) ? sig : null));
            }
            Supplier<SkinTextures> supplier = MinecraftClient.getInstance().getSkinProvider().getSkinTexturesSupplier(profile);
            entry = new SkinSupplierEntry(skinValue, supplier);
            skinCache.put(uuid, entry);
        }

        return entry.supplier.get();
    }

    @Override
    public Identifier getTexture(CombatDummyEntity entity) {
        SkinTextures textures = getSkin(entity);
        if (textures != null && textures.texture() != null) {
            return textures.texture();
        }
        UUID uuid = entity.getOwnerUuid();
        return DefaultSkinHelper.getSkinTextures(uuid != null ? uuid : entity.getUuid()).texture();
    }

    @Override
    public void render(CombatDummyEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        SkinTextures textures = getSkin(entity);
        if (textures != null && textures.model() == SkinTextures.Model.SLIM) {
            this.model = this.slimModel;
        } else {
            this.model = this.wideModel;
        }
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    protected void renderLabelIfPresent(CombatDummyEntity entity, Text text, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, float tickDelta) {
        double d = this.dispatcher.getSquaredDistanceToCamera(entity);
        if (d > 4096.0) {
            return;
        }

        int remainingSeconds = (entity.getRemainingTicks() + 19) / 20;
        Formatting color = entity.hasRecentDamage() ? Formatting.RED : (remainingSeconds > 15 ? Formatting.GREEN : (remainingSeconds > 5 ? Formatting.YELLOW : Formatting.RED));
        Text customLabel = Text.translatable("dayzlogout.dummy.nametag", entity.getOwnerName(), remainingSeconds).formatted(color, Formatting.BOLD);

        matrices.push();
        matrices.translate(0.0f, entity.getHeight() + 0.3f, 0.0f);
        matrices.multiply(this.dispatcher.getRotation());
        matrices.scale(-0.025f, -0.025f, 0.025f);

        float x = -this.getTextRenderer().getWidth(customLabel) / 2.0f;
        this.getTextRenderer().draw(
                customLabel,
                x,
                0,
                0xFFFFFFFF,
                false,
                matrices.peek().getPositionMatrix(),
                vertexConsumers,
                net.minecraft.client.font.TextRenderer.TextLayerType.NORMAL,
                0x80000000,
                light
        );

        matrices.pop();
    }
}
