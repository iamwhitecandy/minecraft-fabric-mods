package com.servercandy.car.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CarActionC2SPacket(int action) implements CustomPayload {
    public static final int ACTION_HORN = 0;
    public static final int ACTION_TOGGLE_LIGHTS = 1;
    public static final int ACTION_OPEN_TRUNK = 2;
    public static final int ACTION_TOGGLE_LOCK = 3;

    public static final CustomPayload.Id<CarActionC2SPacket> ID = new CustomPayload.Id<>(Identifier.of("candy_car", "action"));

    public static final PacketCodec<RegistryByteBuf, CarActionC2SPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, CarActionC2SPacket::action,
            CarActionC2SPacket::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
