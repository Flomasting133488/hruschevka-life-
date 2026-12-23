package com.example.khrushchevkalife.state;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

/** Одна квартира в хрущёвке. min/max — внутренний объём (min.y — уровень, на котором стоит игрок). */
public class Flat {
    public String id;
    public int building;      // 0 Хромая Коза, 1 Кросовок, 2 Дом
    public int floor;         // 1..5
    public boolean left;
    public BlockPos min = BlockPos.ORIGIN;
    public BlockPos max = BlockPos.ORIGIN;
    public int price;
    public String owner = ""; // UUID строкой или ""
    public boolean resident;

    public static final String[] BUILDING_KEYS = {"kh.building.koza", "kh.building.krosovok", "kh.building.dom"};

    public BlockPos center() {
        return new BlockPos((min.getX() + max.getX()) / 2, min.getY(), (min.getZ() + max.getZ()) / 2);
    }

    public boolean contains(BlockPos p) {
        return p.getX() >= min.getX() && p.getX() <= max.getX() && p.getY() >= min.getY() && p.getY() <= max.getY()
                && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
    }

    public NbtCompound toNbt() {
        NbtCompound n = new NbtCompound();
        n.putString("id", id);
        n.putInt("building", building);
        n.putInt("floor", floor);
        n.putBoolean("left", left);
        n.putLong("min", min.asLong());
        n.putLong("max", max.asLong());
        n.putInt("price", price);
        n.putString("owner", owner);
        n.putBoolean("resident", resident);
        return n;
    }

    public static Flat fromNbt(NbtCompound n) {
        Flat f = new Flat();
        f.id = n.getString("id");
        f.building = n.getInt("building");
        f.floor = n.getInt("floor");
        f.left = n.getBoolean("left");
        f.min = BlockPos.fromLong(n.getLong("min"));
        f.max = BlockPos.fromLong(n.getLong("max"));
        f.price = n.getInt("price");
        f.owner = n.getString("owner");
        f.resident = n.getBoolean("resident");
        return f;
    }
}
