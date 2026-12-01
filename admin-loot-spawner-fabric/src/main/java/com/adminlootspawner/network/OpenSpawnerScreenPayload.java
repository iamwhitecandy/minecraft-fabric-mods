package com.adminlootspawner.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record OpenSpawnerScreenPayload(
        BlockPos pos,
        String profileId,
        long lastSpawnWorldTime
) implements CustomPayload {

    public static final CustomPayload.Id<OpenSpawnerScreenPayload> ID =
            new CustomPayload.Id<>(Identifier.of("adminlootspawner", "open_screen"));

    public static final PacketCodec<RegistryByteBuf, OpenSpawnerScreenPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                BlockPos.PACKET_CODEC.encode(buf, value.pos());
                PacketCodecs.STRING.encode(buf, value.profileId());
                PacketCodecs.VAR_LONG.encode(buf, value.lastSpawnWorldTime());
            },
            buf -> new OpenSpawnerScreenPayload(
                    BlockPos.PACKET_CODEC.decode(buf),
                    PacketCodecs.STRING.decode(buf),
                    PacketCodecs.VAR_LONG.decode(buf)
            )
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
