package com.servercandy.flashlight.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ToggleTacticalPayload() implements CustomPayload {
    public static final CustomPayload.Id<ToggleTacticalPayload> ID = new CustomPayload.Id<>(Identifier.of("candy_flashlight", "toggle"));
    public static final PacketCodec<RegistryByteBuf, ToggleTacticalPayload> CODEC = PacketCodec.unit(new ToggleTacticalPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
