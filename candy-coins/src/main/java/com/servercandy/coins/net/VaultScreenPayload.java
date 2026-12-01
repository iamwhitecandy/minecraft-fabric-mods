package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record VaultScreenPayload(
        double openX,
        double openY,
        double openZ,
        boolean isAdmin,
        String targetPlayerName,
        String syncDataJson
) implements CustomPayload {
    public static final Id<VaultScreenPayload> ID = new Id<>(Identifier.of("candy_coins", "open_vault"));
    public static final PacketCodec<RegistryByteBuf, VaultScreenPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.DOUBLE, VaultScreenPayload::openX,
            PacketCodecs.DOUBLE, VaultScreenPayload::openY,
            PacketCodecs.DOUBLE, VaultScreenPayload::openZ,
            PacketCodecs.BOOL, VaultScreenPayload::isAdmin,
            PacketCodecs.STRING, VaultScreenPayload::targetPlayerName,
            PacketCodecs.string(65536), VaultScreenPayload::syncDataJson,
            VaultScreenPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
