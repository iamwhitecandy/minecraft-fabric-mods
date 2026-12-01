package com.adminlootspawner.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record UpdateSpawnerConfigPayload(
        BlockPos pos,
        String lootTableId,
        long despawnInterval,
        long respawnDelay,
        double offsetY,
        int itemsCount,
        int action // 0 = save, 1 = force spawn, 2 = clear
) implements CustomPayload {

    public static final CustomPayload.Id<UpdateSpawnerConfigPayload> ID =
            new CustomPayload.Id<>(Identifier.of("adminlootspawner", "update_config"));

    public static final PacketCodec<RegistryByteBuf, UpdateSpawnerConfigPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                BlockPos.PACKET_CODEC.encode(buf, value.pos());
                PacketCodecs.STRING.encode(buf, value.lootTableId());
                PacketCodecs.VAR_LONG.encode(buf, value.despawnInterval());
                PacketCodecs.VAR_LONG.encode(buf, value.respawnDelay());
                PacketCodecs.DOUBLE.encode(buf, value.offsetY());
                PacketCodecs.VAR_INT.encode(buf, value.itemsCount());
                PacketCodecs.VAR_INT.encode(buf, value.action());
            },
            buf -> new UpdateSpawnerConfigPayload(
                    BlockPos.PACKET_CODEC.decode(buf),
                    PacketCodecs.STRING.decode(buf),
                    PacketCodecs.VAR_LONG.decode(buf),
                    PacketCodecs.VAR_LONG.decode(buf),
                    PacketCodecs.DOUBLE.decode(buf),
                    PacketCodecs.VAR_INT.decode(buf),
                    PacketCodecs.VAR_INT.decode(buf)
            )
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
