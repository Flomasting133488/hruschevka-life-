package com.example.khrushchevkalife.state;

import net.minecraft.nbt.NbtCompound;

/** Серверные данные игрока: деньги, ипотека, подработка. */
public class PlayerData {
    public static final int START_BALANCE = 3000;

    public int balance = START_BALANCE;
    public boolean gotPhone = false;
    public String flatId = "";   // квартира, купленная в ипотеку (или уже выплаченная)
    public int remaining = 0;    // остаток основного долга, который ещё не вынесен в платежи
    public int daily = 0;        // ежедневный платёж
    public int due = 0;          // сумма к оплате сейчас
    public int overdueDays = 0;  // сколько дней подряд платёж не закрыт
    public int deliveries = 0;   // сколько партий коробок отнесено

    public boolean hasMortgage() {
        return !flatId.isEmpty() && (remaining > 0 || due > 0);
    }

    public boolean hasFlat() {
        return !flatId.isEmpty();
    }

    public NbtCompound toNbt() {
        NbtCompound n = new NbtCompound();
        n.putInt("balance", balance);
        n.putBoolean("gotPhone", gotPhone);
        n.putString("flatId", flatId);
        n.putInt("remaining", remaining);
        n.putInt("daily", daily);
        n.putInt("due", due);
        n.putInt("overdue", overdueDays);
        n.putInt("deliveries", deliveries);
        return n;
    }

    public static PlayerData fromNbt(NbtCompound n) {
        PlayerData d = new PlayerData();
        d.balance = n.getInt("balance");
        d.gotPhone = n.getBoolean("gotPhone");
        d.flatId = n.getString("flatId");
        d.remaining = n.getInt("remaining");
        d.daily = n.getInt("daily");
        d.due = n.getInt("due");
        d.overdueDays = n.getInt("overdue");
        d.deliveries = n.getInt("deliveries");
        return d;
    }
}
