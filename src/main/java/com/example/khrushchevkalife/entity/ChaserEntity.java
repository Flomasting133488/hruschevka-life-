package com.example.khrushchevkalife.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

import java.util.EnumSet;

/** Общая база для мобов, которые гонятся за конкретным игроком (полиция, коллекторы). */
public abstract class ChaserEntity extends PathAwareEntity {
    private int idleTicks = 0;

    protected ChaserEntity(EntityType<? extends ChaserEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder baseAttributes(double speed) {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0);
    }

    /** Кого сейчас преследует моб (или null). */
    protected abstract ServerPlayerEntity findTarget();

    /** Моб добежал до цели. */
    protected abstract void onReach(ServerPlayerEntity target);

    protected double chaseSpeed() {
        return 1.3;
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new ChaseGoal(this));
        goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        goalSelector.add(4, new LookAroundGoal(this));
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient) {
            if (age % 20 == 0) {
                if (findTarget() == null) idleTicks += 20;
                else idleTicks = 0;
                if (idleTicks >= 600) discard();
            }
        }
    }

    private static class ChaseGoal extends Goal {
        private final ChaserEntity mob;
        private ServerPlayerEntity target;
        private int cooldown;

        ChaseGoal(ChaserEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (mob.getWorld().isClient) return false;
            target = mob.findTarget();
            return target != null;
        }

        @Override
        public boolean shouldContinue() {
            return target != null && target.isAlive() && mob.findTarget() == target;
        }

        @Override
        public void start() {
            cooldown = 0;
        }

        @Override
        public void tick() {
            mob.getLookControl().lookAt(target, 30.0f, 30.0f);
            if (--cooldown <= 0) {
                cooldown = 8;
                if (!mob.getNavigation().startMovingTo(target, mob.chaseSpeed())) {
                    mob.getMoveControl().moveTo(target.getX(), target.getY(), target.getZ(), mob.chaseSpeed());
                }
            }
            if (mob.squaredDistanceTo(target) < 3.5) mob.onReach(target);
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
            target = null;
        }
    }
}
