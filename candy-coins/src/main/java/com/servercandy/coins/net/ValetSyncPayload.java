package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ValetSyncPayload(String garageDataJson) implements CustomPayload {
    public static final Id<ValetSyncPayload> ID = new Id<>(Identifier.of("candy_coins", "valet_sync"));

    public static final PacketCodec<RegistryByteBuf, ValetSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.string(65536), ValetSyncPayload::garageDataJson,
            ValetSyncPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
