package com.example.khrushchevkalife.client;

import com.example.khrushchevkalife.KhrushchevkaLife;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/** Рендер гуманоидов (полицейские, коллекторы) на модели игрока с собственной текстурой. */
public class HumanoidRenderer<T extends MobEntity> extends BipedEntityRenderer<T, BipedEntityModel<T>> {
    private final Identifier texture;

    public HumanoidRenderer(EntityRendererFactory.Context ctx, String textureName) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER)), 0.5f);
        this.texture = KhrushchevkaLife.id("textures/entity/" + textureName + ".png");
    }

    @Override
    public Identifier getTexture(T entity) {
        return texture;
    }
}
