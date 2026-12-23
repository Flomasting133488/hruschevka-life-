package com.example.khrushchevkalife.service;

import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.random.Random;

import java.util.Set;

/** Казино: вся случайность и деньги — только на сервере. */
public final class CasinoService {
    public static final int MIN_BET = 50, MAX_BET = 10000;
    private static final String SYMBOLS = "ЯКБС7$";
    private static final int[] WEIGHT = {30, 25, 20, 12, 8, 5};
    private static final int[] MULT = {2, 3, 5, 10, 25, 60};
    private static final Set<Integer> RED = Set.of(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36);

    private static boolean checkBet(ServerPlayerEntity p, int bet) {
        if (bet < MIN_BET || bet > MAX_BET) {
            Net.sync(p, Msg.enc("kh.casino.badbet", MIN_BET, MAX_BET), false, null);
            return false;
        }
        if (Econ.balance(p) < bet) {
            Net.sync(p, Msg.enc("kh.casino.nomoney"), false, null);
            return false;
        }
        return true;
    }

    private static int pick(Random r) {
        int x = r.nextInt(100);
        for (int i = 0; i < WEIGHT.length; i++) {
            x -= WEIGHT[i];
            if (x < 0) return i;
        }
        return 0;
    }

    public static void slots(ServerPlayerEntity p, int bet) {
        if (!checkBet(p, bet)) return;
        Random r = p.getRandom();
        int[][] g = new int[3][3];
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                g[i][j] = pick(r);
                sb.append(SYMBOLS.charAt(g[i][j]));
            }
        }
        int payout = 0;
        for (int i = 0; i < 3; i++) if (g[i][0] == g[i][1] && g[i][1] == g[i][2]) payout += bet * MULT[g[i][0]];
        if (g[0][0] == g[1][1] && g[1][1] == g[2][2]) payout += bet * MULT[g[0][0]];
        if (g[0][2] == g[1][1] && g[1][1] == g[2][0]) payout += bet * MULT[g[0][2]];
        finish(p, bet, payout, sb.toString(), r);
    }

    /** arg: red / black / zero. */
    public static void roulette(ServerPlayerEntity p, String arg, int bet) {
        if (!checkBet(p, bet)) return;
        Random r = p.getRandom();
        int n = r.nextInt(37);
        int payout = 0;
        if (arg.equals("zero") && n == 0) payout = bet * 36;
        else if (arg.equals("red") && n != 0 && RED.contains(n)) payout = bet * 2;
        else if (arg.equals("black") && n != 0 && !RED.contains(n)) payout = bet * 2;
        finish(p, bet, payout, "R" + n, r);
    }

    private static void finish(ServerPlayerEntity p, int bet, int payout, String display, Random r) {
        Econ.take(p, bet);
        String key;
        if (payout > 0) {
            Econ.add(p, payout);
            key = "kh.casino.win." + (1 + r.nextInt(4));
            Net.sync(p, Msg.enc(key, payout - bet), false, display);
        } else {
            key = "kh.casino.lose." + (1 + r.nextInt(4));
            Net.sync(p, Msg.enc(key, bet), false, display);
        }
    }

    private CasinoService() {}
}
