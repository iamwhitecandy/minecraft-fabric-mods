package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record OpenValetPayload(
        double openX,
        double openY,
        double openZ,
        boolean isAdmin,
        String targetPlayerName,
        String garageDataJson
) implements CustomPayload {
    public static final Id<OpenValetPayload> ID = new Id<>(Identifier.of("candy_coins", "open_valet"));
    public static final PacketCodec<RegistryByteBuf, OpenValetPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.DOUBLE, OpenValetPayload::openX,
            PacketCodecs.DOUBLE, OpenValetPayload::openY,
            PacketCodecs.DOUBLE, OpenValetPayload::openZ,
            PacketCodecs.BOOL, OpenValetPayload::isAdmin,
            PacketCodecs.STRING, OpenValetPayload::targetPlayerName,
            PacketCodecs.string(65536), OpenValetPayload::garageDataJson,
            OpenValetPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
