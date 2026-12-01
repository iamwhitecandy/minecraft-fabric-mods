package com.example.backpack.client;

import com.example.backpack.BackpackMod;
import com.example.backpack.item.BackpackItem;
import com.example.backpack.player.BackpackPlayerAccess;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 3D слой рюкзака на спине игрока.
 */
public class BackpackRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private final ModelPart backpackModel;

    private static final ResourceLocation TEXTURE_SMALL =
            ResourceLocation.fromNamespaceAndPath(BackpackMod.MOD_ID, "textures/entity/backpack_small.png");
    private static final ResourceLocation TEXTURE_MEDIUM =
            ResourceLocation.fromNamespaceAndPath(BackpackMod.MOD_ID, "textures/entity/backpack_medium.png");
    private static final ResourceLocation TEXTURE_LARGE =
            ResourceLocation.fromNamespaceAndPath(BackpackMod.MOD_ID, "textures/entity/backpack_large.png");

    public BackpackRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Основной корпус рюкзака: 8 шир, 10 выс, 4 глуб (на спине игрока, z=2..6)
        root.addOrReplaceChild("main",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, 1.0F, 2.0F, 8.0F, 10.0F, 4.0F),
                PartPose.ZERO
        );

        // Внешний карман: 6 шир, 5 выс, 1 глуб (z=6..7)
        root.addOrReplaceChild("pocket",
                CubeListBuilder.create()
                        .texOffs(0, 15)
                        .addBox(-3.0F, 5.0F, 6.0F, 6.0F, 5.0F, 1.0F),
                PartPose.ZERO
        );

        this.backpackModel = LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;

        ItemStack equipped = ((BackpackPlayerAccess) player).backpack_getSlotInventory().getItem(0);
        if (equipped.isEmpty() || !(equipped.getItem() instanceof BackpackItem bpItem)) return;

        ResourceLocation texture = switch (bpItem.getTier()) {
            case SMALL -> TEXTURE_SMALL;
            case MEDIUM -> TEXTURE_MEDIUM;
            case LARGE -> TEXTURE_LARGE;
        };

        poseStack.pushPose();
        // Привязываем к телу игрока (следует за наклоном туловища)
        this.getParentModel().body.translateAndRotate(poseStack);

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        this.backpackModel.render(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY);

        poseStack.popPose();
    }
}
