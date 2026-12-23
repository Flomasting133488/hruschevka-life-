package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.ShopCatalog;
import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ShopService {
    public static void buy(ServerPlayerEntity p, String id) {
        ShopCatalog.Entry e = ShopCatalog.find(id);
        if (e == null) return;
        if (!Econ.take(p, e.price())) {
            Net.sync(p, Msg.enc("kh.shop.nomoney", e.price()), false, null);
            return;
        }
        ItemStack stack = ShopCatalog.create(id);
        p.getInventory().offerOrDrop(stack);
        Net.sync(p, Msg.enc("kh.shop.bought", e.price()), false, null);
    }

    public static void buyShaurma(ServerPlayerEntity p) {
        int price = 250;
        if (!Econ.take(p, price)) {
            Msg.say(p, "kh.shaurma.nomoney", price);
            return;
        }
        p.getInventory().offerOrDrop(new ItemStack(com.example.khrushchevkalife.ModItems.SHAURMA));
        Msg.say(p, "kh.shaurma.bought", price);
        Net.sync(p, null, false, null);
    }

    private ShopService() {}
}
