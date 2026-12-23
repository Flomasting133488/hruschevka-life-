package com.example.khrushchevkalife.client;

import com.example.khrushchevkalife.ShopCatalog;
import com.example.khrushchevkalife.net.Payloads;
import com.example.khrushchevkalife.service.CasinoService;
import com.example.khrushchevkalife.state.Flat;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Экран телефона: Казино, Онлайн-магазин, Ипотеки. Вся логика — на сервере. */
public class PhoneScreen extends Screen {
    private enum Page {HOME, CASINO, SHOP, MORTGAGE}

    private static final int W = 220, H = 300, ROWS = 5;
    private static final int[] BETS = {100, 250, 500, 1000, 2500, 5000};

    private Page page = Page.HOME;
    private int betIdx = 2;
    private int flatPage = 0;
    private int fx, fy;

    public PhoneScreen() {
        super(Text.translatable("kh.ui.phone"));
    }

    public void refresh() {
        clearChildren();
        init();
    }

    private void send(String action, String arg, int amount) {
        ClientPlayNetworking.send(new Payloads.Action(action, arg, amount));
    }

    private void go(Page p) {
        page = p;
        flatPage = 0;
        if (p == Page.MORTGAGE) send("flats", "", 0);
        else send("sync", "", 0);
        ClientState.message = Text.empty();
        ClientState.slots = "";
        refresh();
    }

    private ButtonWidget btn(Text label, int x, int y, int w, ButtonWidget.PressAction action) {
        return addDrawableChild(ButtonWidget.builder(label, action).dimensions(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        fx = (width - W) / 2;
        fy = (height - H) / 2;
        int x = fx + 20, w = W - 40;
        switch (page) {
            case HOME -> {
                btn(Text.translatable("kh.app.casino"), x, fy + 50, w, b -> go(Page.CASINO));
                btn(Text.translatable("kh.app.shop"), x, fy + 80, w, b -> go(Page.SHOP));
                btn(Text.translatable("kh.app.mortgage"), x, fy + 110, w, b -> go(Page.MORTGAGE));
                btn(Text.translatable("kh.ui.close"), x, fy + H - 28, w, b -> close());
            }
            case CASINO -> {
                btn(Text.translatable("kh.casino.bet", BETS[betIdx]), x, fy + 40, w, b -> {
                    betIdx = (betIdx + 1) % BETS.length;
                    refresh();
                });
                btn(Text.translatable("kh.casino.slots"), x, fy + 66, w, b -> send("slots", "", BETS[betIdx]));
                btn(Text.translatable("kh.casino.red"), x, fy + 92, 56, b -> send("roulette", "red", BETS[betIdx]));
                btn(Text.translatable("kh.casino.black"), x + 62, fy + 92, 56, b -> send("roulette", "black", BETS[betIdx]));
                btn(Text.translatable("kh.casino.zero"), x + 124, fy + 92, 56, b -> send("roulette", "zero", BETS[betIdx]));
                btn(Text.translatable("kh.ui.back"), x, fy + H - 28, w, b -> go(Page.HOME));
            }
            case SHOP -> {
                int y = fy + 36;
                for (ShopCatalog.Entry e : ShopCatalog.ENTRIES) {
                    btn(Text.translatable("kh.shop.line", Text.translatable("kh.shop." + e.id()), e.price()),
                            x, y, w, b -> send("buy", e.id(), 0));
                    y += 24;
                }
                btn(Text.translatable("kh.ui.back"), x, fy + H - 28, w, b -> go(Page.HOME));
            }
            case MORTGAGE -> {
                boolean hasFlat = !ClientState.flatLabel.isEmpty();
                if (ClientState.due > 0) {
                    btn(Text.translatable("kh.mortgage.paybtn", ClientState.due), x, fy + 84, w, b -> send("pay", "", 0));
                }
                List<Payloads.FlatEntry> flats = ClientState.flats;
                int pages = Math.max(1, (flats.size() + ROWS - 1) / ROWS);
                flatPage = Math.min(flatPage, pages - 1);
                if (!hasFlat) {
                    for (int i = 0; i < ROWS; i++) {
                        int idx = flatPage * ROWS + i;
                        if (idx >= flats.size()) break;
                        Payloads.FlatEntry f = flats.get(idx);
                        Text label = Text.translatable("kh.mortgage.row", Text.translatable(Flat.BUILDING_KEYS[f.building()]),
                                f.floor(), Text.translatable(f.left() ? "kh.flat.left" : "kh.flat.right"), f.price());
                        btn(label, fx + 8, fy + 126 + i * 22, W - 16, b -> send("mortgage", f.id(), 0));
                    }
                    btn(Text.literal("<"), x, fy + 238, 40, b -> {
                        flatPage = Math.max(0, flatPage - 1);
                        refresh();
                    });
                    btn(Text.literal(">"), x + w - 40, fy + 238, 40, b -> {
                        flatPage = Math.min(pages - 1, flatPage + 1);
                        refresh();
                    });
                }
                btn(Text.translatable("kh.ui.back"), x, fy + H - 28, w, b -> go(Page.HOME));
            }
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(fx - 4, fy - 4, fx + W + 4, fy + H + 4, 0xFF101010);
        ctx.fill(fx, fy, fx + W, fy + H, 0xFF1E2B3A);
        ctx.fill(fx, fy, fx + W, fy + 26, 0xFF2E4A66);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.ui.balance", ClientState.balance), fx + 8, fy + 4, 0xFFFFD34D);
        if (ClientState.wanted > 0) {
            ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.ui.wanted", "★".repeat(ClientState.wanted),
                    ClientState.escapeSeconds), fx + 8, fy + 15, 0xFFFF5555);
        } else {
            ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.ui.clean"), fx + 8, fy + 15, 0xFF88DD88);
        }
        switch (page) {
            case HOME -> ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("kh.ui.home_hint"), fx + W / 2, fy + 150, 0xFFAAAAAA);
            case CASINO -> drawCasino(ctx);
            case SHOP -> ctx.drawTextWrapped(textRenderer, ClientState.message, fx + 12, fy + 36 + 24 * ShopCatalog.ENTRIES.length + 2, W - 24, 0xFFFFFFFF);
            case MORTGAGE -> drawMortgage(ctx);
        }
    }

    private void drawCasino(DrawContext ctx) {
        int cx = fx + W / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("kh.casino.limits", CasinoService.MIN_BET, CasinoService.MAX_BET), cx, fy + 118, 0xFF888888);
        String s = ClientState.slots;
        if (s.startsWith("R")) {
            int n = Integer.parseInt(s.substring(1));
            int color = n == 0 ? 0xFF55FF55 : isRed(n) ? 0xFFFF5555 : 0xFFCCCCCC;
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("kh.casino.rolled", n), cx, fy + 140, color);
        } else if (s.length() == 9) {
            for (int row = 0; row < 3; row++) {
                String line = s.charAt(row * 3) + "   " + s.charAt(row * 3 + 1) + "   " + s.charAt(row * 3 + 2);
                ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(line), cx, fy + 134 + row * 14, 0xFFFFD34D);
            }
        }
        ctx.drawTextWrapped(textRenderer, ClientState.message, fx + 12, fy + 184, W - 24, 0xFFFFFFFF);
    }

    private void drawMortgage(DrawContext ctx) {
        int x = fx + 12;
        ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.mortgage.flat", ClientState.flatText()), x, fy + 34, 0xFFFFFFFF);
        if (!ClientState.flatLabel.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.mortgage.left", ClientState.remaining, ClientState.daily), x, fy + 46, 0xFFCCCCCC);
            ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.mortgage.due", ClientState.due), x, fy + 58,
                    ClientState.due > 0 ? 0xFFFF8888 : 0xFF88DD88);
            if (ClientState.overdue > 0) {
                ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.mortgage.overdue", ClientState.overdue), x, fy + 70, 0xFFFF5555);
            }
        } else {
            ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.mortgage.free", ClientState.flats.size()), x, fy + 46, 0xFFCCCCCC);
            ctx.drawTextWithShadow(textRenderer, Text.translatable("kh.mortgage.terms"), x, fy + 58, 0xFF999999);
        }
        ctx.drawTextWrapped(textRenderer, ClientState.message, x, fy + 262, W - 24, 0xFFFFFFFF);
    }

    private static boolean isRed(int n) {
        return java.util.Set.of(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36).contains(n);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
