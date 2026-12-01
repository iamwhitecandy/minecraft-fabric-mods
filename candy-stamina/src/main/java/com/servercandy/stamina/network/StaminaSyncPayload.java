package com.servercandy.stamina.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record StaminaSyncPayload(float stamina, float maxStamina, boolean exhausted) implements CustomPayload {
    public static final CustomPayload.Id<StaminaSyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of("candy_stamina", "sync"));

    public static final PacketCodec<RegistryByteBuf, StaminaSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, StaminaSyncPayload::stamina,
            PacketCodecs.FLOAT, StaminaSyncPayload::maxStamina,
            PacketCodecs.BOOL, StaminaSyncPayload::exhausted,
            StaminaSyncPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
