package com.example.khrushchevkalife.state;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Единое сохраняемое состояние мода (хранится в Overworld). */
public class KhState extends PersistentState {
    public static final String KEY = "khrushchevka_life";
    private static final PersistentState.Type<KhState> TYPE = new PersistentState.Type<>(KhState::new, KhState::fromNbt, null);

    public boolean generated = false;
    public BlockPos origin = BlockPos.ORIGIN;
    public BlockPos policePos = BlockPos.ORIGIN;
    public BlockPos storageMin = BlockPos.ORIGIN, storageMax = BlockPos.ORIGIN;
    public BlockPos dropMin = BlockPos.ORIGIN, dropMax = BlockPos.ORIGIN;
    public long lastDay = -1;
    public final Map<String, Flat> flats = new LinkedHashMap<>();
    public final Map<UUID, PlayerData> players = new HashMap<>();

    public static KhState get(MinecraftServer server) {
        PersistentStateManager m = server.getOverworld().getPersistentStateManager();
        return m.getOrCreate(TYPE, KEY);
    }

    public PlayerData data(UUID id) {
        return players.computeIfAbsent(id, k -> {
            markDirty();
            return new PlayerData();
        });
    }

    public static boolean inBox(BlockPos p, BlockPos a, BlockPos b) {
        return p.getX() >= Math.min(a.getX(), b.getX()) && p.getX() <= Math.max(a.getX(), b.getX())
                && p.getY() >= Math.min(a.getY(), b.getY()) && p.getY() <= Math.max(a.getY(), b.getY())
                && p.getZ() >= Math.min(a.getZ(), b.getZ()) && p.getZ() <= Math.max(a.getZ(), b.getZ());
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        nbt.putBoolean("generated", generated);
        nbt.putLong("origin", origin.asLong());
        nbt.putLong("policePos", policePos.asLong());
        nbt.putLong("storageMin", storageMin.asLong());
        nbt.putLong("storageMax", storageMax.asLong());
        nbt.putLong("dropMin", dropMin.asLong());
        nbt.putLong("dropMax", dropMax.asLong());
        nbt.putLong("lastDay", lastDay);
        NbtCompound f = new NbtCompound();
        for (Flat flat : flats.values()) f.put(flat.id, flat.toNbt());
        nbt.put("flats", f);
        NbtCompound p = new NbtCompound();
        for (Map.Entry<UUID, PlayerData> e : players.entrySet()) p.put(e.getKey().toString(), e.getValue().toNbt());
        nbt.put("players", p);
        return nbt;
    }

    public static KhState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        KhState s = new KhState();
        s.generated = nbt.getBoolean("generated");
        s.origin = BlockPos.fromLong(nbt.getLong("origin"));
        s.policePos = BlockPos.fromLong(nbt.getLong("policePos"));
        s.storageMin = BlockPos.fromLong(nbt.getLong("storageMin"));
        s.storageMax = BlockPos.fromLong(nbt.getLong("storageMax"));
        s.dropMin = BlockPos.fromLong(nbt.getLong("dropMin"));
        s.dropMax = BlockPos.fromLong(nbt.getLong("dropMax"));
        s.lastDay = nbt.contains("lastDay") ? nbt.getLong("lastDay") : -1;
        NbtCompound f = nbt.getCompound("flats");
        for (String k : f.getKeys()) s.flats.put(k, Flat.fromNbt(f.getCompound(k)));
        NbtCompound p = nbt.getCompound("players");
        for (String k : p.getKeys()) {
            try {
                s.players.put(UUID.fromString(k), PlayerData.fromNbt(p.getCompound(k)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return s;
    }
}
