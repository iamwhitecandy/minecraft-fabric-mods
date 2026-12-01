package com.servercandy.car.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record WorkshopScreenPayload(BlockPos pos, String configJson) implements CustomPayload {
    public static final CustomPayload.Id<WorkshopScreenPayload> ID = new CustomPayload.Id<>(Identifier.of("candy_car", "workshop_screen_payload"));

    public static final PacketCodec<RegistryByteBuf, WorkshopScreenPayload> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, WorkshopScreenPayload::pos,
            PacketCodecs.STRING, WorkshopScreenPayload::configJson,
            WorkshopScreenPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
