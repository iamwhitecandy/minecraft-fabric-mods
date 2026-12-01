package com.servercandy.flashlight.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record UnloadPayload() implements CustomPayload {
    public static final CustomPayload.Id<UnloadPayload> ID = new CustomPayload.Id<>(Identifier.of("candy_flashlight", "unload"));
    public static final PacketCodec<RegistryByteBuf, UnloadPayload> CODEC = PacketCodec.unit(new UnloadPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
