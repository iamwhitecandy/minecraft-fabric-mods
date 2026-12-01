package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record VaultActionPayload(int action, int rowIndex) implements CustomPayload {
    public static final Id<VaultActionPayload> ID = new Id<>(Identifier.of("candy_coins", "vault_action"));

    public static final int ACTION_RENT_ROW = 1;

    public static final PacketCodec<RegistryByteBuf, VaultActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, VaultActionPayload::action,
            PacketCodecs.VAR_INT, VaultActionPayload::rowIndex,
            VaultActionPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
