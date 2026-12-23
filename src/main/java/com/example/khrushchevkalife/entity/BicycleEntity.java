package com.example.khrushchevkalife.entity;

import com.example.khrushchevkalife.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Ездовой велосипед: едет быстрее бега (~8 блоков/с), забирается Shift+ПКМ. */
public class BicycleEntity extends Entity {
    public BicycleEntity(EntityType<? extends BicycleEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
    }

    @Override
    public boolean canHit() {
        return !isRemoved();
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (player.shouldCancelInteraction()) {
            if (!getWorld().isClient) {
                giveBack(player);
            }
            return ActionResult.SUCCESS;
        }
        if (getWorld().isClient) return ActionResult.SUCCESS;
        return player.startRiding(this) ? ActionResult.CONSUME : ActionResult.PASS;
    }

    private void giveBack(PlayerEntity player) {
        ItemStack stack = new ItemStack(ModItems.BICYCLE);
        if (!player.getInventory().insertStack(stack)) player.dropItem(stack, false);
        discard();
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (getWorld().isClient || isRemoved()) return true;
        if (source.getAttacker() instanceof PlayerEntity) {
            dropStack(new ItemStack(ModItems.BICYCLE));
            discard();
            return true;
        }
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengerList().isEmpty();
    }

    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isLogicalSideForUpdatingMovement()) return;
        Vec3d v = getVelocity();
        double vx = v.x * 0.85, vz = v.z * 0.85;
        double vy = isOnGround() ? -0.05 : v.y - 0.06;
        LivingEntity rider = getControllingPassenger();
        if (rider instanceof PlayerEntity player) {
            setYaw(player.getYaw());
            float fwd = player.forwardSpeed;
            double rad = Math.toRadians(getYaw());
            if (fwd > 0) {
                vx += -MathHelper.sin((float) rad) * 0.06;
                vz += MathHelper.cos((float) rad) * 0.06;
            } else if (fwd < 0) {
                vx *= 0.7;
                vz *= 0.7;
            }
            if (horizontalCollision && isOnGround()) vy = 0.42; // запрыгивание на блок
        } else {
            vx *= 0.8;
            vz *= 0.8;
        }
        setVelocity(vx, vy, vz);
        move(MovementType.SELF, getVelocity());
    }
}
