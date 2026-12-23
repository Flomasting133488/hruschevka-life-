package com.example.khrushchevkalife.item;

import com.example.khrushchevkalife.service.IncidentService;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Огнетушитель: тушит пожар в квартире и огонь вокруг. */
public class ExtinguisherItem extends Item {
    public ExtinguisherItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient || !(user instanceof ServerPlayerEntity sp)) return TypedActionResult.success(stack, true);
        if (IncidentService.useExtinguisher(sp) && !user.isCreative()) stack.decrement(1);
        return TypedActionResult.consume(stack);
    }
}
