package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.ModComponents;
import com.example.khrushchevkalife.ModEntities;
import com.example.khrushchevkalife.entity.PoliceEntity;
import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import com.example.khrushchevkalife.state.KhState;
import com.example.khrushchevkalife.state.PlayerData;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Розыск: уровень, погоня полиции, задержание и сброс розыска. */
public final class WantedService {
    public static final int ESCAPE_TICKS = 400; // 20 секунд вне поля зрения
    private static final Map<UUID, Integer> LEVEL = new HashMap<>();
    private static final Map<UUID, Integer> ESCAPE = new HashMap<>();
    private static final String[] NAMES = {"Петров", "Сидоров", "Иванов", "Кузнецов", "Смирнов", "Попов", "Лебедев", "Козлов"};

    public static int level(UUID id) {
        return LEVEL.getOrDefault(id, 0);
    }

    public static int escapeSecondsLeft(UUID id) {
        return level(id) > 0 ? Math.max(0, (ESCAPE_TICKS - ESCAPE.getOrDefault(id, 0)) / 20) : 0;
    }

    public static void raise(ServerPlayerEntity p, int amount, String reasonKey) {
        if (p.isCreative() || p.isSpectator()) return;
        int old = level(p.getUuid());
        int now = Math.min(5, old + amount);
        LEVEL.put(p.getUuid(), now);
        ESCAPE.put(p.getUuid(), 0);
        Msg.say(p, "kh.wanted.raise", "★".repeat(now), Text.translatable(reasonKey));
        int cops = policeCount(p.getServerWorld());
        if (old == 0 || cops < now * 2) spawnPolice(p, Math.max(2, now * 2 - cops));
        Net.sync(p, null, false, null);
    }

    public static int policeCount(ServerWorld w) {
        return w.getEntitiesByType(ModEntities.POLICE, e -> true).size();
    }

    public static ServerPlayerEntity nearestWanted(Entity e) {
        if (!(e.getWorld() instanceof ServerWorld w)) return null;
        ServerPlayerEntity best = null;
        double bd = 64 * 64;
        for (ServerPlayerEntity p : w.getPlayers()) {
            if (level(p.getUuid()) <= 0 || p.isSpectator()) continue;
            double d = e.squaredDistanceTo(p);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    public static void spawnPolice(ServerPlayerEntity p, int count) {
        ServerWorld w = p.getServerWorld();
        KhState st = KhState.get(p.getServer());
        BlockPos station = st.policePos;
        boolean fromStation = st.generated && station.getSquaredDistance(p.getBlockPos()) < 64 * 64;
        if (!fromStation) Msg.say(p, "kh.wanted.voronok");
        for (int i = 0; i < count; i++) {
            double ang = w.random.nextDouble() * Math.PI * 2;
            int x, z;
            if (fromStation) {
                x = station.getX() + w.random.nextInt(5) - 2;
                z = station.getZ() + w.random.nextInt(5) - 2;
            } else {
                x = p.getBlockX() + (int) (Math.cos(ang) * 26);
                z = p.getBlockZ() + (int) (Math.sin(ang) * 26);
            }
            int y = w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            PoliceEntity cop = ModEntities.POLICE.create(w);
            if (cop == null) continue;
            cop.refreshPositionAndAngles(x + 0.5, y, z + 0.5, w.random.nextFloat() * 360f, 0f);
            cop.setCustomName(Text.translatable("kh.police.rank", NAMES[w.random.nextInt(NAMES.length)]));
            w.spawnEntity(cop);
        }
    }

    /** Раз в секунду: сброс розыска при отрыве, подкрепление, синхронизация HUD. */
    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            int lv = level(p.getUuid());
            if (lv <= 0) continue;
            boolean seen = !p.getServerWorld()
                    .getEntitiesByType(ModEntities.POLICE, e -> e.squaredDistanceTo(p) < 28 * 28 && e.canSee(p)).isEmpty();
            int esc = seen ? 0 : ESCAPE.getOrDefault(p.getUuid(), 0) + 20;
            ESCAPE.put(p.getUuid(), esc);
            if (esc >= ESCAPE_TICKS) {
                clear(p);
                Msg.say(p, "kh.wanted.escaped");
                Net.sync(p, Msg.enc("kh.wanted.escaped"), false, null);
                continue;
            }
            if (policeCount(p.getServerWorld()) == 0) spawnPolice(p, lv * 2);
            Net.sync(p, null, false, null);
        }
    }

    /** Снимает розыск и убирает полицейских мира. */
    public static void clear(ServerPlayerEntity p) {
        LEVEL.remove(p.getUuid());
        ESCAPE.remove(p.getUuid());
        boolean othersWanted = false;
        for (ServerPlayerEntity o : p.getServer().getPlayerManager().getPlayerList()) {
            if (o != p && level(o.getUuid()) > 0) othersWanted = true;
        }
        if (!othersWanted) {
            for (ServerWorld w : p.getServer().getWorlds()) {
                w.getEntitiesByType(ModEntities.POLICE, e -> true).forEach(Entity::discard);
            }
        }
    }

    public static void arrest(ServerPlayerEntity p) {
        int lv = level(p.getUuid());
        if (lv <= 0) return;
        PlayerData d = Econ.data(p);
        int fine = Math.min(d.balance, 500 * lv);
        Econ.take(p, fine);
        int removed = 0;
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && s.getOrDefault(ModComponents.STOLEN, false)) {
                inv.setStack(i, ItemStack.EMPTY);
                removed++;
            }
        }
        KhState st = KhState.get(p.getServer());
        clear(p);
        if (st.generated) {
            BlockPos s = st.policePos;
            p.requestTeleport(s.getX() + 0.5, s.getY(), s.getZ() + 0.5);
        }
        Msg.say(p, "kh.wanted.arrested", fine, removed);
        Net.sync(p, Msg.enc("kh.wanted.arrested", fine, removed), false, null);
    }

    /** Ищет в инвентаре вещи жителей: при взятии помечает как краденые и включает розыск. */
    public static void scanThefts(ServerPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        int found = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty()) continue;
            if (s.contains(ModComponents.OWNER) && !s.getOrDefault(ModComponents.STOLEN, false)) {
                s.set(ModComponents.STOLEN, true);
                found++;
            }
        }
        if (found > 0) raise(p, 1, "kh.reason.theft");
    }

    public static void forget(UUID id) {
        LEVEL.remove(id);
        ESCAPE.remove(id);
    }

    public static List<UUID> wantedIds() {
        return List.copyOf(LEVEL.keySet());
    }

    private WantedService() {}
}
