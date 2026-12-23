package com.example.khrushchevkalife.net;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Random;

/** Сообщения игроку через ключи языковых файлов. */
public final class Msg {
    private static final Random RAND = new Random();
    public static final int RESIDENT = 10, POLICE = 6, COLLECTOR = 8, SELLER = 4, SHAURMA = 5, PAWN = 5, COP = 4;

    public static void say(ServerPlayerEntity p, String key, Object... args) {
        p.sendMessage(Text.translatable(key, args), false);
    }

    public static void bar(ServerPlayerEntity p, String key, Object... args) {
        p.sendMessage(Text.translatable(key, args), true);
    }

    /** Случайная реплика группы: kh.line.<group>.N */
    public static Text line(String group, int count) {
        return Text.translatable("kh.line." + group + "." + (1 + RAND.nextInt(count)));
    }

    /** Реплика персонажа: [Имя] текст. */
    public static void speak(ServerPlayerEntity p, Text name, String group, int count, Object... args) {
        Text line = args.length == 0 ? line(group, count)
                : Text.translatable("kh.line." + group + "." + (1 + RAND.nextInt(count)), args);
        p.sendMessage(Text.literal("§e[").append(name).append("§e] §f").append(line), false);
    }

    /** Кодирует ключ и аргументы в строку для State-пакета: key|a|b */
    public static String enc(String key, Object... args) {
        StringBuilder sb = new StringBuilder(key);
        for (Object a : args) sb.append('|').append(a);
        return sb.toString();
    }

    private Msg() {}
}
