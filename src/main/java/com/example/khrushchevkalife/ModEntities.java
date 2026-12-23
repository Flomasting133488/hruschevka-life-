package com.example.khrushchevkalife;

import com.example.khrushchevkalife.entity.BicycleEntity;
import com.example.khrushchevkalife.entity.CollectorEntity;
import com.example.khrushchevkalife.entity.PoliceEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    public static final EntityType<BicycleEntity> BICYCLE = Registry.register(Registries.ENTITY_TYPE,
            KhrushchevkaLife.id("bicycle"),
            EntityType.Builder.create(BicycleEntity::new, SpawnGroup.MISC).dimensions(0.9f, 0.9f)
                    .maxTrackingRange(10).trackingTickInterval(2).build("bicycle"));
    public static final EntityType<PoliceEntity> POLICE = Registry.register(Registries.ENTITY_TYPE,
            KhrushchevkaLife.id("police"),
            EntityType.Builder.create(PoliceEntity::new, SpawnGroup.MISC).dimensions(0.6f, 1.95f)
                    .maxTrackingRange(10).build("police"));
    public static final EntityType<CollectorEntity> COLLECTOR = Registry.register(Registries.ENTITY_TYPE,
            KhrushchevkaLife.id("collector"),
            EntityType.Builder.create(CollectorEntity::new, SpawnGroup.MISC).dimensions(0.6f, 1.95f)
                    .maxTrackingRange(10).build("collector"));

    public static void register() {
        FabricDefaultAttributeRegistry.register(POLICE, PoliceEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(COLLECTOR, CollectorEntity.createAttributes());
    }

    private ModEntities() {}
}
