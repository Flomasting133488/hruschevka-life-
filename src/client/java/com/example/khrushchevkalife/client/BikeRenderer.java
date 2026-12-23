package com.example.khrushchevkalife.client;

import com.example.khrushchevkalife.KhrushchevkaLife;
import com.example.khrushchevkalife.entity.BicycleEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class BikeRenderer extends EntityRenderer<BicycleEntity> {
    private static final Identifier TEXTURE = KhrushchevkaLife.id("textures/entity/bicycle.png");
    private final BikeModel model;

    public BikeRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.model = new BikeModel(ctx.getPart(ModModelLayers.BIKE));
        this.shadowRadius = 0.5f;
    }

    @Override
    public void render(BicycleEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();
        matrices.translate(0.0, 1.5, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - yaw));
        matrices.scale(-1.0f, -1.0f, 1.0f);
        model.render(matrices, vertexConsumers.getBuffer(model.getLayer(TEXTURE)), light, OverlayTexture.DEFAULT_UV, -1);
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(BicycleEntity entity) {
        return TEXTURE;
    }
}
