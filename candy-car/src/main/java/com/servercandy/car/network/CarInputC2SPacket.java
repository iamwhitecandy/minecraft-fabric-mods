package com.servercandy.car.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CarInputC2SPacket(boolean left, boolean right, boolean forward, boolean back, boolean handbrake) implements CustomPayload {
    public static final CustomPayload.Id<CarInputC2SPacket> ID = new CustomPayload.Id<>(Identifier.of("candy_car", "input"));

    public static final PacketCodec<RegistryByteBuf, CarInputC2SPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, CarInputC2SPacket::left,
            PacketCodecs.BOOL, CarInputC2SPacket::right,
            PacketCodecs.BOOL, CarInputC2SPacket::forward,
            PacketCodecs.BOOL, CarInputC2SPacket::back,
            PacketCodecs.BOOL, CarInputC2SPacket::handbrake,
            CarInputC2SPacket::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
