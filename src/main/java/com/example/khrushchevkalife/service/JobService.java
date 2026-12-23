package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.ModItems;
import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import com.example.khrushchevkalife.state.KhState;
import com.example.khrushchevkalife.state.PlayerData;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Подработка в магазине: коробка со склада -> точка разгрузки у полки. */
public final class JobService {
    public static final int PAY = 150, BONUS = 100, FAST_TICKS = 500;
    private static final Map<UUID, Long> START = new HashMap<>();

    private static int boxSlot(ServerPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(ModItems.BOX)) return i;
        return -1;
    }

    /** true, если клик обработан (чтобы не открывался бочонок). */
    public static boolean handleUse(ServerPlayerEntity p, BlockPos pos) {
        KhState st = KhState.get(p.getServer());
        if (!st.generated) return false;
        if (KhState.inBox(pos, st.storageMin, st.storageMax)) {
            if (boxSlot(p) >= 0) {
                Msg.bar(p, "kh.job.already");
            } else {
                p.getInventory().offerOrDrop(new ItemStack(ModItems.BOX));
                START.put(p.getUuid(), p.getServerWorld().getTime());
                Msg.say(p, "kh.job.taken");
            }
            return true;
        }
        if (KhState.inBox(pos, st.dropMin, st.dropMax)) {
            int slot = boxSlot(p);
            if (slot < 0) {
                Msg.bar(p, "kh.job.nobox");
            } else {
                long elapsed = p.getServerWorld().getTime() - START.getOrDefault(p.getUuid(), 0L);
                int pay = PAY + (elapsed <= FAST_TICKS ? BONUS : 0);
                p.getInventory().setStack(slot, ItemStack.EMPTY);
                START.remove(p.getUuid());
                PlayerData d = st.data(p.getUuid());
                d.deliveries++;
                st.markDirty();
                Econ.add(p, pay);
                Msg.say(p, elapsed <= FAST_TICKS ? "kh.job.fast" : "kh.job.done", pay, d.deliveries);
                Net.sync(p, null, false, null);
            }
            return true;
        }
        return false;
    }

    /** Раз в секунду: замедление с коробкой и таймер на панели действий. */
    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (boxSlot(p) < 0) {
                START.remove(p.getUuid());
                continue;
            }
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 0, false, false, false));
            long sec = (p.getServerWorld().getTime() - START.getOrDefault(p.getUuid(), p.getServerWorld().getTime())) / 20;
            Msg.bar(p, "kh.job.timer", sec);
        }
    }

    private JobService() {}
}
