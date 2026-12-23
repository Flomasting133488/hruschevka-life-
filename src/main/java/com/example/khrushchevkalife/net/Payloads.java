package com.example.khrushchevkalife.net;

import com.example.khrushchevkalife.KhrushchevkaLife;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.ArrayList;
import java.util.List;

/** Все сетевые пакеты мода (CustomPayload + PayloadTypeRegistry, API 1.21.x). */
public final class Payloads {

    /** C2S: действие игрока в телефоне / на велосипеде. */
    public record Action(String action, String arg, int amount) implements CustomPayload {
        public static final Id<Action> ID = new Id<>(KhrushchevkaLife.id("action"));
        public static final PacketCodec<RegistryByteBuf, Action> CODEC = PacketCodec.of(
                (v, buf) -> {
                    buf.writeString(v.action);
                    buf.writeString(v.arg);
                    buf.writeVarInt(v.amount);
                },
                buf -> new Action(buf.readString(), buf.readString(), buf.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** S2C: деньги, розыск, ипотека, сообщение и результат слотов. */
    public record State(int balance, int wanted, int escapeSeconds, String flatLabel, int remaining, int daily,
                        int due, int overdue, boolean open, String message, String slots) implements CustomPayload {
        public static final Id<State> ID = new Id<>(KhrushchevkaLife.id("state"));
        public static final PacketCodec<RegistryByteBuf, State> CODEC = PacketCodec.of(
                (v, buf) -> {
                    buf.writeVarInt(v.balance);
                    buf.writeVarInt(v.wanted);
                    buf.writeVarInt(v.escapeSeconds);
                    buf.writeString(v.flatLabel);
                    buf.writeVarInt(v.remaining);
                    buf.writeVarInt(v.daily);
                    buf.writeVarInt(v.due);
                    buf.writeVarInt(v.overdue);
                    buf.writeBoolean(v.open);
                    buf.writeString(v.message);
                    buf.writeString(v.slots);
                },
                buf -> new State(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readString(),
                        buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
                        buf.readString(), buf.readString()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record FlatEntry(String id, int building, int floor, boolean left, int price) {}

    /** S2C: список свободных квартир. */
    public record FlatList(List<FlatEntry> flats) implements CustomPayload {
        public static final Id<FlatList> ID = new Id<>(KhrushchevkaLife.id("flat_list"));
        public static final PacketCodec<RegistryByteBuf, FlatList> CODEC = PacketCodec.of(
                (v, buf) -> {
                    buf.writeVarInt(v.flats.size());
                    for (FlatEntry e : v.flats) {
                        buf.writeString(e.id);
                        buf.writeVarInt(e.building);
                        buf.writeVarInt(e.floor);
                        buf.writeBoolean(e.left);
                        buf.writeVarInt(e.price);
                    }
                },
                buf -> {
                    int n = buf.readVarInt();
                    List<FlatEntry> list = new ArrayList<>();
                    for (int i = 0; i < n; i++) {
                        list.add(new FlatEntry(buf.readString(), buf.readVarInt(), buf.readVarInt(),
                                buf.readBoolean(), buf.readVarInt()));
                    }
                    return new FlatList(list);
                });

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void registerAll() {
        PayloadTypeRegistry.playC2S().register(Action.ID, Action.CODEC);
        PayloadTypeRegistry.playS2C().register(State.ID, State.CODEC);
        PayloadTypeRegistry.playS2C().register(FlatList.ID, FlatList.CODEC);
    }

    private Payloads() {}
}
