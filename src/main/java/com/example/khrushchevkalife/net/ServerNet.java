package com.example.khrushchevkalife.net;

import com.example.khrushchevkalife.ModItems;
import com.example.khrushchevkalife.entity.BicycleEntity;
import com.example.khrushchevkalife.service.CasinoService;
import com.example.khrushchevkalife.service.MortgageService;
import com.example.khrushchevkalife.service.ShopService;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Серверные приёмники пакетов клиента. */
public final class ServerNet {
    private static final Map<UUID, Long> BELL_COOLDOWN = new HashMap<>();

    public static boolean hasPhone(ServerPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(ModItems.PHONE)) return true;
        return false;
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.ID, (payload, context) -> {
            ServerPlayerEntity p = context.player();
            String a = payload.action();
            if (a.equals("bell")) {
                bell(p);
                return;
            }
            if (!hasPhone(p)) return;
            switch (a) {
                case "sync" -> Net.sync(p, null, false, null);
                case "flats" -> {
                    Net.sendFlats(p);
                    Net.sync(p, null, false, null);
                }
                case "slots" -> CasinoService.slots(p, payload.amount());
                case "roulette" -> CasinoService.roulette(p, payload.arg(), payload.amount());
                case "buy" -> ShopService.buy(p, payload.arg());
                case "mortgage" -> MortgageService.buy(p, payload.arg());
                case "pay" -> MortgageService.pay(p);
                default -> {
                }
            }
        });
    }

    private static void bell(ServerPlayerEntity p) {
        if (!(p.getVehicle() instanceof BicycleEntity)) return;
        long now = p.getServerWorld().getTime();
        if (BELL_COOLDOWN.getOrDefault(p.getUuid(), 0L) > now) return;
        BELL_COOLDOWN.put(p.getUuid(), now + 10);
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_BELL_USE,
                SoundCategory.PLAYERS, 1.0f, 1.6f);
    }

    private ServerNet() {}
}
