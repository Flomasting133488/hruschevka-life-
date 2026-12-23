package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.ModComponents;
import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;

/** Ломбард: выкупает краденое и снимает его из инвентаря. */
public final class PawnService {
    private static final Map<Item, Integer> VALUE = Map.of(
            Items.DIAMOND, 900, Items.EMERALD, 500, Items.GOLD_INGOT, 300, Items.IRON_INGOT, 120,
            Items.CLOCK, 400, Items.COMPASS, 250, Items.GOLDEN_APPLE, 600);

    public static void sell(ServerPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        int total = 0, count = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty() || !s.getOrDefault(ModComponents.STOLEN, false)) continue;
            total += VALUE.getOrDefault(s.getItem(), 100) * s.getCount();
            count += s.getCount();
            inv.setStack(i, ItemStack.EMPTY);
        }
        if (count == 0) {
            Msg.speak(p, net.minecraft.text.Text.translatable("kh.npc.pawn"), "pawn", Msg.PAWN);
            Msg.say(p, "kh.pawn.nothing");
            return;
        }
        Econ.add(p, total);
        Msg.say(p, "kh.pawn.sold", count, total);
        Net.sync(p, null, false, null);
    }

    private PawnService() {}
}
