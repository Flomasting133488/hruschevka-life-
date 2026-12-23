package com.example.khrushchevkalife;

import com.example.khrushchevkalife.entity.PoliceEntity;
import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.net.Net;
import com.example.khrushchevkalife.service.*;
import com.example.khrushchevkalife.state.KhState;
import com.example.khrushchevkalife.state.PlayerData;
import com.example.khrushchevkalife.world.QuarterGenerator;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

import java.util.Set;

/** Все серверные события мода. */
public final class GameEvents {
    private static int tickCounter = 0;

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player, server));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            WantedService.clear(handler.player);
            WantedService.forget(handler.player.getUuid());
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> WantedService.clear(newP));
        ServerTickEvents.END_SERVER_TICK.register(GameEvents::onTick);
        registerInteractions();
        registerPhoneProtection();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(CommandManager.literal("khphone").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (com.example.khrushchevkalife.net.ServerNet.hasPhone(p)) {
                        Msg.say(p, "kh.phone.have");
                    } else {
                        p.getInventory().offerOrDrop(new ItemStack(ModItems.PHONE));
                        Msg.say(p, "kh.phone.reissued");
                    }
                    return 1;
                })));
    }

    private static void onJoin(ServerPlayerEntity p, MinecraftServer server) {
        KhState st = KhState.get(server);
        PlayerData d = st.data(p.getUuid());
        if (!d.gotPhone) {
            d.gotPhone = true;
            p.getInventory().offerOrDrop(new ItemStack(ModItems.PHONE));
            Msg.say(p, "kh.welcome", PlayerData.START_BALANCE);
            st.markDirty();
        }
        if (!st.generated && p.getServerWorld() == server.getOverworld()) {
            QuarterGenerator.start(server, p);
        }
        Net.sync(p, null, false, null);
    }

    private static void onTick(MinecraftServer server) {
        QuarterGenerator.tick(server);
        tickCounter++;
        if (tickCounter % 20 == 0) {
            WantedService.tick(server);
            JobService.tick(server);
            IncidentService.tick(server);
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) WantedService.scanThefts(p);
            checkDay(server);
        }
        if (tickCounter % 100 == 0) MortgageService.tick(server);
    }

    private static void checkDay(MinecraftServer server) {
        KhState st = KhState.get(server);
        long day = server.getOverworld().getTimeOfDay() / 24000L;
        if (st.lastDay < 0) {
            st.lastDay = day;
            st.markDirty();
            return;
        }
        if (day <= st.lastDay) return;
        st.lastDay = day;
        st.markDirty();
        MortgageService.dailyTick(server, st);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (st.data(p.getUuid()).hasFlat()) IncidentService.dailyRoll(server, p, st);
        }
    }

    private static void registerInteractions() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Set<String> tags = entity.getCommandTags();
            if (!tags.contains("kh_npc")) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND || world.isClient || !(player instanceof ServerPlayerEntity sp)) return ActionResult.SUCCESS;
            Text name = entity.getDisplayName();
            if (tags.contains("kh_resident")) Msg.speak(sp, name, "resident", Msg.RESIDENT);
            else if (tags.contains("kh_seller")) Msg.speak(sp, name, "seller", Msg.SELLER);
            else if (tags.contains("kh_shaurma")) {
                Msg.speak(sp, name, "shaurma", Msg.SHAURMA);
                ShopService.buyShaurma(sp);
            } else if (tags.contains("kh_pawn")) {
                Msg.speak(sp, name, "pawn", Msg.PAWN);
                PawnService.sell(sp);
            } else if (tags.contains("kh_cop")) Msg.speak(sp, name, "cop", Msg.COP);
            return ActionResult.SUCCESS;
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity sp
                    && (entity.getCommandTags().contains("kh_npc") || entity instanceof PoliceEntity)) {
                WantedService.raise(sp, 1, "kh.reason.assault");
            }
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || hand != Hand.MAIN_HAND || !(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;
            return JobService.handleUse(sp, hit.getBlockPos()) ? ActionResult.SUCCESS : ActionResult.PASS;
        });
        AttackBlockCallback.EVENT.register((player, world, hand, pos, dir) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity sp) IncidentService.onAttackBlock(sp, pos, dir);
            return ActionResult.PASS;
        });
    }

    /** Телефон нельзя выбросить: выброшенный предмет сразу возвращается владельцу. */
    private static void registerPhoneProtection() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity ie && ie.getStack().isOf(ModItems.PHONE)) {
                world.getServer().execute(() -> {
                    PlayerEntity near = world.getClosestPlayer(ie, 4.0);
                    if (near == null || ie.isRemoved()) return;
                    if (near.getInventory().insertStack(ie.getStack().copy())) {
                        ie.discard();
                        if (near instanceof ServerPlayerEntity sp) Msg.bar(sp, "kh.phone.nodrop");
                    }
                });
            }
        });
    }

    private GameEvents() {}
}
