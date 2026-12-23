package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.state.KhState;
import com.example.khrushchevkalife.state.PlayerData;
import net.minecraft.server.network.ServerPlayerEntity;

public final class Econ {
    public static PlayerData data(ServerPlayerEntity p) {
        return KhState.get(p.getServer()).data(p.getUuid());
    }

    public static int balance(ServerPlayerEntity p) {
        return data(p).balance;
    }

    public static void add(ServerPlayerEntity p, int amount) {
        PlayerData d = data(p);
        d.balance = (int) Math.max(0L, Math.min(1_000_000_000L, (long) d.balance + amount));
        KhState.get(p.getServer()).markDirty();
    }

    public static boolean take(ServerPlayerEntity p, int amount) {
        PlayerData d = data(p);
        if (amount < 0 || d.balance < amount) return false;
        d.balance -= amount;
        KhState.get(p.getServer()).markDirty();
        return true;
    }

    private Econ() {}
}
