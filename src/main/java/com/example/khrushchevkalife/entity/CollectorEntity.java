package com.example.khrushchevkalife.entity;

import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.service.MortgageService;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

import java.util.UUID;

/** Коллектор: приходит к должнику, шутит в чате, требует оплатить долг в приложении «Ипотеки». */
public class CollectorEntity extends ChaserEntity {
    private UUID debtor;
    private int yellCooldown = 60;
    private int shakedownCooldown = 0;

    public CollectorEntity(EntityType<? extends CollectorEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return baseAttributes(0.30);
    }

    public void setDebtor(UUID id) {
        this.debtor = id;
    }

    public UUID getDebtor() {
        return debtor;
    }

    @Override
    protected double chaseSpeed() {
        return 1.15;
    }

    @Override
    protected ServerPlayerEntity findTarget() {
        if (debtor == null || getServer() == null) return null;
        ServerPlayerEntity p = getServer().getPlayerManager().getPlayer(debtor);
        if (p == null || p.getWorld() != getWorld()) return null;
        return MortgageService.isCollectorTarget(p) ? p : null;
    }

    @Override
    protected void onReach(ServerPlayerEntity target) {
        if (shakedownCooldown <= 0) {
            shakedownCooldown = 600;
            MortgageService.shakedown(target, this);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        if (shakedownCooldown > 0) shakedownCooldown--;
        if (yellCooldown-- <= 0) {
            yellCooldown = 160 + random.nextInt(80);
            ServerPlayerEntity t = findTarget();
            if (t != null && squaredDistanceTo(t) < 32 * 32) {
                Msg.speak(t, getDisplayName(), "collector", Msg.COLLECTOR, MortgageService.debtOf(t));
            }
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (debtor != null) nbt.putString("Debtor", debtor.toString());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Debtor")) {
            try {
                debtor = UUID.fromString(nbt.getString("Debtor"));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
