package com.servercandy.car.client;

import com.servercandy.car.entity.DayzCarEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class DayzCarEntityRenderer extends EntityRenderer<DayzCarEntity> {
    private static final Identifier TEXTURE = Identifier.of("candy_car", "textures/entity/dayz_car.png");
    private final DayzCarModel model;

    public DayzCarEntityRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 1.4f;
        this.model = new DayzCarModel(context.getPart(DayzCarModel.LAYER_LOCATION));
    }

    @Override
    public Identifier getTexture(DayzCarEntity entity) {
        return entity.getCarType().getTexture();
    }

    @Override
    public void render(DayzCarEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();

        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - yaw));

        // Tilt when mounting/descending blocks and slopes (pitch)
        float pitch = MathHelper.lerp(tickDelta, entity.getPrevCarPitch(), entity.getCarPitch());
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));

        // Tilt on uneven lateral ground (roll) + damage wobble
        float roll = MathHelper.lerp(tickDelta, entity.getPrevCarRoll(), entity.getCarRoll());
        int wobbleTicks = entity.getDamageWobbleTicks();
        float wobbleStrength = entity.getDamageWobbleStrength();
        if (wobbleTicks > 0 && wobbleStrength > 0.0f) {
            roll += MathHelper.sin(wobbleTicks - tickDelta) * wobbleStrength;
        }
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));

        float scale = 1.35f;
        matrices.scale(-scale, -scale, scale);

        this.model.setAngles(entity, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        Identifier texture = this.getTexture(entity);
        VertexConsumer vertexConsumer = vertexConsumers.getBuffer(this.model.getLayer(texture));
        this.model.render(matrices, vertexConsumer, light, OverlayTexture.DEFAULT_UV, -1);

        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }
}
