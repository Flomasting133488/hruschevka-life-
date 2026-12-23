package com.example.khrushchevkalife;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Каталог онлайн-магазина (общий для клиента и сервера). */
public final class ShopCatalog {
    public record Entry(String id, int price) {}

    public static final Entry[] ENTRIES = {
            new Entry("baton", 40),
            new Entry("semechki", 30),
            new Entry("tushonka", 120),
            new Entry("kvas", 90),
            new Entry("ticket", 100),
            new Entry("repair", 450),
            new Entry("extinguisher", 700)
    };

    public static Entry find(String id) {
        for (Entry e : ENTRIES) if (e.id.equals(id)) return e;
        return null;
    }

    public static ItemStack create(String id) {
        ItemStack s = switch (id) {
            case "baton" -> new ItemStack(Items.BREAD, 3);
            case "semechki" -> new ItemStack(Items.DRIED_KELP, 16);
            case "tushonka" -> new ItemStack(Items.COOKED_BEEF, 4);
            case "kvas" -> new ItemStack(ModItems.KVAS, 2);
            case "ticket" -> new ItemStack(ModItems.LOTTERY_TICKET, 1);
            case "repair" -> new ItemStack(ModItems.REPAIR_KIT, 1);
            case "extinguisher" -> new ItemStack(ModItems.EXTINGUISHER, 1);
            default -> ItemStack.EMPTY;
        };
        if (s.isOf(Items.BREAD) || s.isOf(Items.DRIED_KELP) || s.isOf(Items.COOKED_BEEF)) {
            s.set(DataComponentTypes.CUSTOM_NAME, Text.translatable("kh.shop." + id));
        }
        return s;
    }

    private ShopCatalog() {}
}
