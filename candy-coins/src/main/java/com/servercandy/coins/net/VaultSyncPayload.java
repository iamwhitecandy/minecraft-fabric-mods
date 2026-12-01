package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record VaultSyncPayload(String syncDataJson) implements CustomPayload {
    public static final Id<VaultSyncPayload> ID = new Id<>(Identifier.of("candy_coins", "vault_sync"));

    public static final PacketCodec<RegistryByteBuf, VaultSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.string(65536), VaultSyncPayload::syncDataJson,
            VaultSyncPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
