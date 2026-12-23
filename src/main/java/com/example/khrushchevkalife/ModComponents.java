package com.example.khrushchevkalife;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.network.codec.PacketCodecs;

/** Кастомные Data Components вместо старого NBT у предметов. */
public final class ModComponents {
    /** Предмет помечен как краденый (после того как игрок вынес его из чужой квартиры). */
    public static ComponentType<Boolean> STOLEN;
    /** Имя жителя, которому предмет принадлежит. */
    public static ComponentType<String> OWNER;

    public static void register() {
        STOLEN = Registry.register(Registries.DATA_COMPONENT_TYPE, KhrushchevkaLife.id("stolen"),
                ComponentType.<Boolean>builder().codec(Codec.BOOL).packetCodec(PacketCodecs.BOOL).build());
        OWNER = Registry.register(Registries.DATA_COMPONENT_TYPE, KhrushchevkaLife.id("owner"),
                ComponentType.<String>builder().codec(Codec.STRING).packetCodec(PacketCodecs.STRING).build());
    }

    private ModComponents() {}
}
