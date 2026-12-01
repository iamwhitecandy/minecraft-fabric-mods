package com.servercandy.stamina.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record StaminaPunchPayload() implements CustomPayload {
    public static final CustomPayload.Id<StaminaPunchPayload> ID =
            new CustomPayload.Id<>(Identifier.of("candy_stamina", "punch"));

    public static final PacketCodec<RegistryByteBuf, StaminaPunchPayload> CODEC =
            PacketCodec.unit(new StaminaPunchPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
