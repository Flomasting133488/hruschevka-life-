package com.example.khrushchevkalife.item;

import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import com.example.khrushchevkalife.service.Econ;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class LotteryTicketItem extends Item {
    public LotteryTicketItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient || !(user instanceof ServerPlayerEntity sp)) return TypedActionResult.success(stack, true);
        int roll = world.random.nextInt(1000);
        int prize;
        String key;
        if (roll < 600) { prize = 0; key = "kh.lottery.lose"; }
        else if (roll < 850) { prize = 200; key = "kh.lottery.small"; }
        else if (roll < 950) { prize = 1000; key = "kh.lottery.medium"; }
        else if (roll < 990) { prize = 5000; key = "kh.lottery.big"; }
        else { prize = 20000; key = "kh.lottery.jackpot"; }
        if (!user.isCreative()) stack.decrement(1);
        if (prize > 0) Econ.add(sp, prize);
        Msg.say(sp, key, prize);
        Net.sync(sp, Msg.enc(key, prize), false, null);
        return TypedActionResult.consume(stack);
    }
}
