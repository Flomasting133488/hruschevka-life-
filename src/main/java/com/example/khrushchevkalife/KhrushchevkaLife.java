package com.example.khrushchevkalife;

import com.example.khrushchevkalife.net.Payloads;
import com.example.khrushchevkalife.net.ServerNet;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

public class KhrushchevkaLife implements ModInitializer {
    public static final String MOD_ID = "khrushchevka_life";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModComponents.register();
        ModItems.register();
        ModEntities.register();
        Payloads.registerAll();
        ServerNet.register();
        GameEvents.register();
    }
}
