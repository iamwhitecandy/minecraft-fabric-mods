package com.adminlootspawner.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record SetSpawnerProfilePayload(
        BlockPos pos,
        String profileId,
        int action // 0 = save, 1 = force spawn, 2 = clear, 3 = give item
) implements CustomPayload {

    public static final CustomPayload.Id<SetSpawnerProfilePayload> ID =
            new CustomPayload.Id<>(Identifier.of("adminlootspawner", "set_spawner_profile"));

    public static final PacketCodec<RegistryByteBuf, SetSpawnerProfilePayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                BlockPos.PACKET_CODEC.encode(buf, value.pos());
                PacketCodecs.STRING.encode(buf, value.profileId());
                PacketCodecs.VAR_INT.encode(buf, value.action());
            },
            buf -> new SetSpawnerProfilePayload(
                    BlockPos.PACKET_CODEC.decode(buf),
                    PacketCodecs.STRING.decode(buf),
                    PacketCodecs.VAR_INT.decode(buf)
            )
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
