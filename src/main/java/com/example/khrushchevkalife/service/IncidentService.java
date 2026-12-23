package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import com.example.khrushchevkalife.state.Flat;
import com.example.khrushchevkalife.state.KhState;
import com.example.khrushchevkalife.state.PlayerData;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.*;

/** ЧП в собственной квартире: потоп сверху или пожар. */
public final class IncidentService {
    public static final int RESOLVE_BONUS = 400;
    public static final int FAIL_PENALTY = 600;

    private static final class Incident {
        boolean fire;
        Flat flat;
        final List<BlockPos> cells = new ArrayList<>();
        final Set<BlockPos> done = new HashSet<>();
    }

    private static final Map<UUID, Incident> ACTIVE = new HashMap<>();

    public static boolean has(UUID id) {
        return ACTIVE.containsKey(id);
    }

    /** Раз в игровой день для игрока с квартирой. */
    public static void dailyRoll(MinecraftServer server, ServerPlayerEntity p, KhState st) {
        Incident old = ACTIVE.remove(p.getUuid());
        if (old != null) {
            ServerWorld w = server.getOverworld();
            cleanup(w, old);
            int fine = Math.min(FAIL_PENALTY, Econ.balance(p));
            Econ.take(p, fine);
            Msg.say(p, "kh.incident.failed", fine);
        }
        PlayerData d = st.data(p.getUuid());
        Flat f = st.flats.get(d.flatId);
        if (f == null || p.getWorld().random.nextFloat() > 0.45f) return;
        start(server.getOverworld(), p, f);
    }

    private static void start(ServerWorld w, ServerPlayerEntity p, Flat f) {
        Incident inc = new Incident();
        inc.flat = f;
        inc.fire = w.random.nextBoolean();
        int y = f.min.getY();
        for (int i = 0; i < 6; i++) {
            int x = f.min.getX() + 1 + w.random.nextInt(Math.max(1, f.max.getX() - f.min.getX() - 1));
            int z = f.min.getZ() + 1 + w.random.nextInt(Math.max(1, f.max.getZ() - f.min.getZ() - 1));
            BlockPos cell = new BlockPos(x, y, z);
            if (inc.cells.contains(cell) || !w.getBlockState(cell).isAir()) continue;
            w.setBlockState(cell, inc.fire ? Blocks.FIRE.getDefaultState() : Blocks.WATER.getDefaultState(), 3);
            inc.cells.add(cell);
        }
        if (inc.cells.isEmpty()) return;
        ACTIVE.put(p.getUuid(), inc);
        BlockPos c = f.center();
        Msg.say(p, inc.fire ? "kh.incident.fire" : "kh.incident.flood", c.getX(), c.getY(), c.getZ());
        Net.sync(p, Msg.enc(inc.fire ? "kh.incident.fire_short" : "kh.incident.flood_short"), false, null);
    }

    /** Раз в секунду: частицы, повторное возгорание, проверка ликвидации. */
    public static void tick(MinecraftServer server) {
        ServerWorld w = server.getOverworld();
        for (Map.Entry<UUID, Incident> e : new ArrayList<>(ACTIVE.entrySet())) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            Incident inc = e.getValue();
            if (p == null || p.getWorld() != w || p.squaredDistanceTo(inc.flat.center().toCenterPos()) > 80 * 80) continue;
            for (BlockPos cell : inc.cells) {
                if (inc.done.contains(cell)) continue;
                if (inc.fire) {
                    if (w.getBlockState(cell).isAir()) w.setBlockState(cell, Blocks.FIRE.getDefaultState(), 3);
                    w.spawnParticles(ParticleTypes.LARGE_SMOKE, cell.getX() + 0.5, cell.getY() + 1.2, cell.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.01);
                } else {
                    if (!w.getBlockState(cell).isOf(Blocks.WATER)) {
                        inc.done.add(cell);
                        continue;
                    }
                    w.spawnParticles(ParticleTypes.FALLING_WATER, cell.getX() + 0.5, inc.flat.max.getY() + 0.9, cell.getZ() + 0.5, 8, 0.4, 0.0, 0.4, 0.0);
                }
            }
            if (inc.done.size() >= inc.cells.size()) resolve(p, inc);
        }
    }

    private static void resolve(ServerPlayerEntity p, Incident inc) {
        ACTIVE.remove(p.getUuid());
        cleanup(p.getServerWorld(), inc);
        Econ.add(p, RESOLVE_BONUS);
        Msg.say(p, "kh.incident.resolved", RESOLVE_BONUS);
        Net.sync(p, Msg.enc("kh.incident.resolved", RESOLVE_BONUS), false, null);
    }

    /** Убирает воду и огонь из объёма квартиры. */
    private static void cleanup(ServerWorld w, Incident inc) {
        for (BlockPos pos : BlockPos.iterate(inc.flat.min, inc.flat.max)) {
            BlockState s = w.getBlockState(pos);
            if (s.isOf(Blocks.WATER) || s.isOf(Blocks.FIRE)) w.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        }
    }

    public static boolean useRepairKit(ServerPlayerEntity p) {
        Incident inc = ACTIVE.get(p.getUuid());
        if (inc == null || inc.fire) {
            Msg.bar(p, "kh.incident.nothing_flood");
            return false;
        }
        if (p.squaredDistanceTo(inc.flat.center().toCenterPos()) > 20 * 20) {
            Msg.bar(p, "kh.incident.too_far");
            return false;
        }
        p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ITEM_BUCKET_FILL, SoundCategory.PLAYERS, 1f, 1f);
        inc.done.addAll(inc.cells);
        resolve(p, inc);
        return true;
    }

    public static boolean useExtinguisher(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        boolean any = false;
        BlockPos o = p.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(o.add(-6, -3, -6), o.add(6, 3, 6))) {
            if (w.getBlockState(pos).isOf(Blocks.FIRE)) {
                w.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
                w.spawnParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.05);
                any = true;
            }
        }
        Incident inc = ACTIVE.get(p.getUuid());
        if (inc != null && inc.fire && p.squaredDistanceTo(inc.flat.center().toCenterPos()) <= 20 * 20) {
            for (BlockPos cell : inc.cells) {
                if (!w.getBlockState(cell).isOf(Blocks.FIRE)) inc.done.add(cell);
            }
            if (inc.done.size() >= inc.cells.size()) resolve(p, inc);
        }
        if (any) w.playSound(null, o, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1f, 1f);
        else Msg.bar(p, "kh.incident.nothing_fire");
        return any;
    }

    /** Игрок бьёт по блоку: если это очаг пожара — считаем потушенным. */
    public static void onAttackBlock(ServerPlayerEntity p, BlockPos pos, Direction dir) {
        Incident inc = ACTIVE.get(p.getUuid());
        if (inc == null || !inc.fire) return;
        for (BlockPos cell : inc.cells) {
            if (cell.equals(pos) || cell.equals(pos.offset(dir))) inc.done.add(cell);
        }
    }

    public static void forget(UUID id) {
        ACTIVE.remove(id);
    }

    private IncidentService() {}
}
