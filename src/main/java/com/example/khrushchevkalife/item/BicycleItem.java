package com.example.khrushchevkalife.item;

import com.example.khrushchevkalife.ModEntities;
import com.example.khrushchevkalife.entity.BicycleEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BicycleItem extends Item {
    public BicycleItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        if (world.isClient) return ActionResult.SUCCESS;
        BlockPos pos = ctx.getBlockPos().offset(ctx.getSide());
        BicycleEntity bike = ModEntities.BICYCLE.create(world);
        if (bike == null) return ActionResult.FAIL;
        bike.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ctx.getPlayerYaw(), 0);
        world.spawnEntity(bike);
        if (ctx.getPlayer() == null || !ctx.getPlayer().isCreative()) ctx.getStack().decrement(1);
        return ActionResult.CONSUME;
    }
}
