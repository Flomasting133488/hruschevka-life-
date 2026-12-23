package com.example.khrushchevkalife.client;

import com.example.khrushchevkalife.ModEntities;
import com.example.khrushchevkalife.entity.BicycleEntity;
import com.example.khrushchevkalife.net.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import org.lwjgl.glfw.GLFW;

/** Клиентская часть: рендер сущностей, приёмники пакетов, HUD, клавиша звонка. */
public class KhrushchevkaLifeClient implements ClientModInitializer {
    private static KeyBinding bellKey;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(ModModelLayers.BIKE, BikeModel::getTexturedModelData);
        EntityRendererRegistry.register(ModEntities.BICYCLE, BikeRenderer::new);
        EntityRendererRegistry.register(ModEntities.POLICE, ctx -> new HumanoidRenderer<>(ctx, "police"));
        EntityRendererRegistry.register(ModEntities.COLLECTOR, ctx -> new HumanoidRenderer<>(ctx, "collector"));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.State.ID, (payload, context) -> {
            ClientState.apply(payload);
            MinecraftClient mc = context.client();
            if (payload.open() && !(mc.currentScreen instanceof PhoneScreen)) {
                mc.setScreen(new PhoneScreen());
            } else if (mc.currentScreen instanceof PhoneScreen screen) {
                screen.refresh();
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Payloads.FlatList.ID, (payload, context) -> {
            ClientState.flats = payload.flats();
            if (context.client().currentScreen instanceof PhoneScreen screen) screen.refresh();
        });

        bellKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.khrushchevka_life.bell",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.khrushchevka_life"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (bellKey.wasPressed()) {
                if (mc.player != null && mc.player.getVehicle() instanceof BicycleEntity) {
                    ClientPlayNetworking.send(new Payloads.Action("bell", "", 0));
                }
            }
        });
        // ПКМ пустой рукой на велосипеде — тоже звонок
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient && hand == Hand.MAIN_HAND && player.getVehicle() instanceof BicycleEntity
                    && player.getMainHandStack().isEmpty()) {
                ClientPlayNetworking.send(new Payloads.Action("bell", "", 0));
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!ClientState.known || mc.options.hudHidden || mc.currentScreen instanceof PhoneScreen) return;
            ctx.drawTextWithShadow(mc.textRenderer, Text.translatable("kh.ui.balance", ClientState.balance), 6, 6, 0xFFFFD34D);
            if (ClientState.wanted > 0) {
                ctx.drawTextWithShadow(mc.textRenderer, Text.translatable("kh.ui.wanted", "★".repeat(ClientState.wanted),
                        ClientState.escapeSeconds), 6, 18, 0xFFFF5555);
            }
            if (ClientState.due > 0) {
                ctx.drawTextWithShadow(mc.textRenderer, Text.translatable("kh.ui.hud_due", ClientState.due), 6,
                        ClientState.wanted > 0 ? 30 : 18, ClientState.overdue > 0 ? 0xFFFF5555 : 0xFFFFAA55);
            }
        });
    }
}
