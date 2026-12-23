package com.example.khrushchevkalife.client;

import com.example.khrushchevkalife.entity.BicycleEntity;
import net.minecraft.client.model.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;

/** Простая модель велосипеда из кубов: рама, два колеса, руль, седло. Перед модели — в сторону -Z. */
public class BikeModel extends EntityModel<BicycleEntity> {
    private final ModelPart root;

    public BikeModel(ModelPart root) {
        this.root = root;
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData r = data.getRoot();
        ModelTransform at = ModelTransform.pivot(0f, 24f, 0f);
        r.addChild("rear_wheel", ModelPartBuilder.create().uv(0, 0).cuboid(-1f, -12f, 2f, 2f, 12f, 12f), at);
        r.addChild("front_wheel", ModelPartBuilder.create().uv(0, 0).cuboid(-1f, -12f, -14f, 2f, 12f, 12f), at);
        r.addChild("frame", ModelPartBuilder.create().uv(64, 0).cuboid(-1f, -14f, -8f, 2f, 2f, 16f), at);
        r.addChild("post", ModelPartBuilder.create().uv(64, 20).cuboid(-1f, -17f, 5f, 2f, 5f, 2f), at);
        r.addChild("seat", ModelPartBuilder.create().uv(64, 28).cuboid(-2f, -18f, 3f, 4f, 2f, 6f), at);
        r.addChild("fork", ModelPartBuilder.create().uv(64, 38).cuboid(-1f, -17f, -9f, 2f, 17f, 2f), at);
        r.addChild("handlebar", ModelPartBuilder.create().uv(64, 46).cuboid(-5f, -19f, -9f, 10f, 2f, 2f), at);
        return TexturedModelData.of(data, 128, 64);
    }

    @Override
    public void setAngles(BicycleEntity entity, float limbAngle, float limbDistance, float animationProgress,
                          float headYaw, float headPitch) {
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        root.render(matrices, vertices, light, overlay, color);
    }
}
