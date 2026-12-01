package com.servercandy.car.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CarScreenPayload(int entityId) implements CustomPayload {
    public static final CustomPayload.Id<CarScreenPayload> ID = new CustomPayload.Id<>(Identifier.of("candy_car", "screen_payload"));

    public static final PacketCodec<RegistryByteBuf, CarScreenPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, CarScreenPayload::entityId,
            CarScreenPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
