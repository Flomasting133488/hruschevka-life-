package com.example.khrushchevkalife.net;

import com.example.khrushchevkalife.service.WantedService;
import com.example.khrushchevkalife.state.Flat;
import com.example.khrushchevkalife.state.KhState;
import com.example.khrushchevkalife.state.PlayerData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;

/** Отправка состояния клиенту. */
public final class Net {
    /** message: null или Msg.enc(...); slots: null или 9 символов. */
    public static void sync(ServerPlayerEntity p, String message, boolean open, String slots) {
        KhState st = KhState.get(p.getServer());
        PlayerData d = st.data(p.getUuid());
        Flat f = st.flats.get(d.flatId);
        String label = f == null ? "" : f.building + "," + f.floor + "," + (f.left ? 1 : 0);
        ServerPlayNetworking.send(p, new Payloads.State(d.balance, WantedService.level(p.getUuid()),
                WantedService.escapeSecondsLeft(p.getUuid()), label, d.remaining, d.daily, d.due, d.overdueDays, open,
                message == null ? "" : message, slots == null ? "" : slots));
    }

    public static void sendFlats(ServerPlayerEntity p) {
        KhState st = KhState.get(p.getServer());
        List<Payloads.FlatEntry> list = new ArrayList<>();
        for (Flat f : st.flats.values()) {
            if (f.owner.isEmpty() && !f.resident) {
                list.add(new Payloads.FlatEntry(f.id, f.building, f.floor, f.left, f.price));
            }
        }
        ServerPlayNetworking.send(p, new Payloads.FlatList(list));
    }

    private Net() {}
}
