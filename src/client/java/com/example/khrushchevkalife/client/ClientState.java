package com.example.khrushchevkalife.client;

import com.example.khrushchevkalife.net.Payloads;
import com.example.khrushchevkalife.state.Flat;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Клиентский слепок серверного состояния игрока. */
public final class ClientState {
    public static boolean known = false;
    public static int balance, wanted, escapeSeconds, remaining, daily, due, overdue;
    public static String flatLabel = "";
    public static String slots = "";
    public static Text message = Text.empty();
    public static List<Payloads.FlatEntry> flats = new ArrayList<>();

    public static void apply(Payloads.State s) {
        known = true;
        balance = s.balance();
        wanted = s.wanted();
        escapeSeconds = s.escapeSeconds();
        flatLabel = s.flatLabel();
        remaining = s.remaining();
        daily = s.daily();
        due = s.due();
        overdue = s.overdue();
        if (!s.message().isEmpty()) {
            message = decode(s.message());
            slots = s.slots();
        } else if (!s.slots().isEmpty()) {
            slots = s.slots();
        }
    }

    /** "key|a|b" -> Text.translatable(key, a, b) */
    public static Text decode(String enc) {
        String[] parts = enc.split("\\|");
        Object[] args = new Object[Math.max(0, parts.length - 1)];
        for (int i = 1; i < parts.length; i++) args[i - 1] = parts[i];
        return Text.translatable(parts[0], args);
    }

    public static Text flatText() {
        if (flatLabel.isEmpty()) return Text.translatable("kh.ui.noflat");
        String[] p = flatLabel.split(",");
        int b = Integer.parseInt(p[0]);
        return Text.translatable("kh.flat.label", Text.translatable(Flat.BUILDING_KEYS[b]), p[1],
                Text.translatable(p[2].equals("1") ? "kh.flat.left" : "kh.flat.right"));
    }

    private ClientState() {}
}
