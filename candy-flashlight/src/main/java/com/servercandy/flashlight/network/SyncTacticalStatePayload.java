package com.servercandy.flashlight.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SyncTacticalStatePayload(boolean active, int charge, boolean isNvg) implements CustomPayload {
    public static final CustomPayload.Id<SyncTacticalStatePayload> ID = new CustomPayload.Id<>(Identifier.of("candy_flashlight", "sync_state"));
    public static final PacketCodec<RegistryByteBuf, SyncTacticalStatePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, SyncTacticalStatePayload::active,
            PacketCodecs.INTEGER, SyncTacticalStatePayload::charge,
            PacketCodecs.BOOL, SyncTacticalStatePayload::isNvg,
            SyncTacticalStatePayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
