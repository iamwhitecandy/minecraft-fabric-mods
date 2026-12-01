package com.servercandy.flashlight.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ReloadTacticalPayload() implements CustomPayload {
    public static final CustomPayload.Id<ReloadTacticalPayload> ID = new CustomPayload.Id<>(Identifier.of("candy_flashlight", "reload"));
    public static final PacketCodec<RegistryByteBuf, ReloadTacticalPayload> CODEC = PacketCodec.unit(new ReloadTacticalPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
