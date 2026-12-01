package com.servercandy.car.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record CraftCarC2SPacket(String carTypeId, BlockPos workshopPos) implements CustomPayload {
    public static final CustomPayload.Id<CraftCarC2SPacket> ID = new CustomPayload.Id<>(Identifier.of("candy_car", "craft_car"));

    public static final PacketCodec<RegistryByteBuf, CraftCarC2SPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, CraftCarC2SPacket::carTypeId,
            BlockPos.PACKET_CODEC, CraftCarC2SPacket::workshopPos,
            CraftCarC2SPacket::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
