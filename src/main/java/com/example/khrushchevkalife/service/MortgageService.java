package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.ModEntities;
import com.example.khrushchevkalife.ModItems;
import com.example.khrushchevkalife.entity.CollectorEntity;
import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import com.example.khrushchevkalife.state.Flat;
import com.example.khrushchevkalife.state.KhState;
import com.example.khrushchevkalife.state.PlayerData;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Ипотека: покупка квартиры, ежедневные платежи, просрочка, коллекторы. */
public final class MortgageService {
    public static final int TERM_DAYS = 10;
    public static final int FORECLOSE_DAYS = 6;
    private static final String[] NAMES = {"Серёга", "Макс", "Вован", "Борян", "Гоша", "Тимоха"};

    public static int downPayment(int price) {
        return price / 5;
    }

    public static void buy(ServerPlayerEntity p, String flatId) {
        KhState st = KhState.get(p.getServer());
        PlayerData d = st.data(p.getUuid());
        Flat f = st.flats.get(flatId);
        if (f == null || !f.owner.isEmpty() || f.resident) {
            Msg.say(p, "kh.mortgage.taken");
        } else if (d.hasFlat()) {
            Msg.say(p, "kh.mortgage.already");
        } else if (!Econ.take(p, downPayment(f.price))) {
            Msg.say(p, "kh.mortgage.nomoney", downPayment(f.price));
        } else {
            f.owner = p.getUuidAsString();
            d.flatId = f.id;
            d.remaining = f.price - downPayment(f.price);
            d.daily = (int) Math.ceil(d.remaining / (double) TERM_DAYS);
            d.due = 0;
            d.overdueDays = 0;
            st.markDirty();
            BlockPos c = f.center();
            Msg.say(p, "kh.mortgage.bought", f.price, d.daily, c.getX(), c.getY(), c.getZ());
            Net.sync(p, Msg.enc("kh.mortgage.bought_short", d.daily), false, null);
            Net.sendFlats(p);
            return;
        }
        Net.sync(p, null, false, null);
    }

    public static void pay(ServerPlayerEntity p) {
        KhState st = KhState.get(p.getServer());
        PlayerData d = st.data(p.getUuid());
        if (d.due <= 0) {
            Msg.say(p, "kh.mortgage.nothing");
            Net.sync(p, Msg.enc("kh.mortgage.nothing"), false, null);
            return;
        }
        int amount = Math.min(d.balance, d.due);
        if (amount <= 0) {
            Msg.say(p, "kh.mortgage.broke");
            Net.sync(p, Msg.enc("kh.mortgage.broke"), false, null);
            return;
        }
        Econ.take(p, amount);
        d.due -= amount;
        if (d.due == 0) {
            d.overdueDays = 0;
            clearCollectors(p.getServer(), p.getUuid(), true);
            if (d.remaining == 0) {
                Msg.say(p, "kh.mortgage.closed");
            } else {
                Msg.say(p, "kh.mortgage.paid");
            }
        } else {
            Msg.say(p, "kh.mortgage.partial", amount, d.due);
        }
        st.markDirty();
        Net.sync(p, Msg.enc(d.due == 0 ? "kh.mortgage.paid" : "kh.mortgage.partial", amount, d.due), false, null);
    }

    /** Раз в игровой день для всех игроков с ипотекой. */
    public static void dailyTick(MinecraftServer server, KhState st) {
        for (Map.Entry<UUID, PlayerData> e : new ArrayList<>(st.players.entrySet())) {
            PlayerData d = e.getValue();
            if (!d.hasMortgage()) continue;
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (d.due > 0) {
                d.overdueDays++;
                int penalty = Math.max(50, d.daily / 10);
                d.due += penalty;
                if (p != null) Msg.say(p, "kh.mortgage.penalty", penalty, d.due);
            }
            int amount = Math.min(d.daily, d.remaining);
            d.remaining -= amount;
            d.due += amount;
            if (p != null) Msg.say(p, "kh.mortgage.new_due", d.due);
            if (d.overdueDays >= FORECLOSE_DAYS) {
                foreclose(server, st, e.getKey(), d, p);
            }
            if (p != null) Net.sync(p, null, false, null);
        }
        st.markDirty();
    }

    private static void foreclose(MinecraftServer server, KhState st, UUID id, PlayerData d, ServerPlayerEntity p) {
        Flat f = st.flats.get(d.flatId);
        if (f != null) f.owner = "";
        d.flatId = "";
        d.remaining = 0;
        d.due = 0;
        d.daily = 0;
        d.overdueDays = 0;
        clearCollectors(server, id, true);
        if (p != null) Msg.say(p, "kh.mortgage.foreclosed");
    }

    public static boolean isCollectorTarget(ServerPlayerEntity p) {
        PlayerData d = Econ.data(p);
        return d.hasMortgage() && d.overdueDays >= 2 && d.due > 0;
    }

    public static int debtOf(ServerPlayerEntity p) {
        return Econ.data(p).due;
    }

    /** Раз в 5 секунд: если игрок должен 2+ дня, а коллекторов нет — присылаем. */
    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!isCollectorTarget(p)) continue;
            List<? extends CollectorEntity> mine = p.getServerWorld().getEntitiesByType(ModEntities.COLLECTOR,
                    c -> p.getUuid().equals(c.getDebtor()));
            if (mine.isEmpty()) spawnCollectors(p, 2);
        }
    }

    public static void spawnCollectors(ServerPlayerEntity p, int count) {
        ServerWorld w = p.getServerWorld();
        KhState st = KhState.get(p.getServer());
        Flat f = st.flats.get(Econ.data(p).flatId);
        BlockPos base = p.getBlockPos();
        boolean atFlat = f != null && f.center().getSquaredDistance(p.getBlockPos()) < 48 * 48;
        if (atFlat) base = f.center();
        Msg.say(p, "kh.collector.arrived");
        for (int i = 0; i < count; i++) {
            double ang = w.random.nextDouble() * Math.PI * 2;
            int radius = atFlat ? 6 : 22;
            int x = base.getX() + (int) (Math.cos(ang) * radius);
            int z = base.getZ() + (int) (Math.sin(ang) * radius);
            int y = atFlat ? base.getY() : w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            CollectorEntity c = ModEntities.COLLECTOR.create(w);
            if (c == null) continue;
            c.refreshPositionAndAngles(x + 0.5, y, z + 0.5, w.random.nextFloat() * 360f, 0f);
            c.setDebtor(p.getUuid());
            c.setCustomName(Text.translatable("kh.collector.name", NAMES[w.random.nextInt(NAMES.length)]));
            w.spawnEntity(c);
        }
    }

    /** Коллекторы забирают 20% денег и половину случайной стопки предметов (кроме телефона). */
    public static void shakedown(ServerPlayerEntity p, CollectorEntity c) {
        PlayerData d = Econ.data(p);
        int money = d.balance / 5;
        if (money > 0) Econ.take(p, money);
        PlayerInventory inv = p.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && !s.isOf(ModItems.PHONE)) slots.add(i);
        }
        Text itemText = Text.translatable("kh.collector.nothing");
        if (!slots.isEmpty()) {
            int slot = slots.get(p.getRandom().nextInt(slots.size()));
            ItemStack s = inv.getStack(slot);
            int take = Math.max(1, (s.getCount() + 1) / 2);
            itemText = Text.literal(take + " × ").append(s.getName());
            s.decrement(take);
        }
        Msg.say(p, "kh.collector.shakedown", money, itemText, d.due);
        Net.sync(p, Msg.enc("kh.collector.shakedown_short", money), false, null);
    }

    /** Убирает коллекторов игрока (после оплаты долга). */
    public static void clearCollectors(MinecraftServer server, UUID debtor, boolean message) {
        for (ServerWorld w : server.getWorlds()) {
            for (CollectorEntity c : w.getEntitiesByType(ModEntities.COLLECTOR, e -> debtor.equals(e.getDebtor()))) {
                w.spawnParticles(ParticleTypes.POOF, c.getX(), c.getY() + 1, c.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
                c.discard();
            }
        }
        ServerPlayerEntity p = server.getPlayerManager().getPlayer(debtor);
        if (message && p != null) Msg.say(p, "kh.collector.gone");
    }

    private MortgageService() {}
}
