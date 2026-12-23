package com.example.khrushchevkalife.entity;

import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.service.WantedService;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

/** Полицейский: гонится за игроком в розыске и задерживает. */
public class PoliceEntity extends ChaserEntity {
    private int yellCooldown = 0;

    public PoliceEntity(EntityType<? extends PoliceEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return baseAttributes(0.33);
    }

    @Override
    protected ServerPlayerEntity findTarget() {
        return WantedService.nearestWanted(this);
    }

    @Override
    protected void onReach(ServerPlayerEntity target) {
        WantedService.arrest(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && yellCooldown-- <= 0) {
            yellCooldown = 200 + random.nextInt(100);
            ServerPlayerEntity t = findTarget();
            if (t != null && squaredDistanceTo(t) < 30 * 30) {
                Msg.speak(t, getDisplayName(), "police", Msg.POLICE);
            }
        }
    }
}
