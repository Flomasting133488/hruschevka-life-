package com.example.khrushchevkalife;

import com.example.khrushchevkalife.item.*;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
    public static final Item PHONE = reg("phone", new PhoneItem(new Item.Settings().maxCount(1).fireproof()));
    public static final Item BICYCLE = reg("bicycle", new BicycleItem(new Item.Settings().maxCount(1)));
    public static final Item SHAURMA = reg("shaurma", new Item(new Item.Settings().food(new FoodComponent.Builder()
            .nutrition(10).saturationModifier(1.0f)
            .statusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1200, 1), 1.0f)
            .statusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 0), 1.0f)
            .statusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 200, 0), 0.15f)
            .build())));
    public static final Item KVAS = reg("kvas", new Item(new Item.Settings().food(new FoodComponent.Builder()
            .nutrition(2).saturationModifier(0.3f).alwaysEdible()
            .statusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 600, 1), 1.0f)
            .build())));
    public static final Item LOTTERY_TICKET = reg("lottery_ticket", new LotteryTicketItem(new Item.Settings().maxCount(16)));
    public static final Item REPAIR_KIT = reg("repair_kit", new RepairKitItem(new Item.Settings().maxCount(8)));
    public static final Item EXTINGUISHER = reg("extinguisher", new ExtinguisherItem(new Item.Settings().maxCount(4)));
    public static final Item BOX = reg("box", new Item(new Item.Settings().maxCount(1)));

    private static Item reg(String name, Item item) {
        return Registry.register(Registries.ITEM, KhrushchevkaLife.id(name), item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
            e.add(PHONE); e.add(BICYCLE); e.add(REPAIR_KIT); e.add(EXTINGUISHER); e.add(BOX); e.add(LOTTERY_TICKET);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(e -> {
            e.add(SHAURMA); e.add(KVAS);
        });
    }

    private ModItems() {}
}
