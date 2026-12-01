package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ValetActionPayload(int action, int slotIndex, int entityId) implements CustomPayload {
    public static final Id<ValetActionPayload> ID = new Id<>(Identifier.of("candy_coins", "valet_action"));

    public static final int ACTION_PARK = 1;
    public static final int ACTION_UNPARK = 2;
    public static final int ACTION_RENT_SLOT = 3;

    public static final PacketCodec<RegistryByteBuf, ValetActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ValetActionPayload::action,
            PacketCodecs.VAR_INT, ValetActionPayload::slotIndex,
            PacketCodecs.VAR_INT, ValetActionPayload::entityId,
            ValetActionPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
