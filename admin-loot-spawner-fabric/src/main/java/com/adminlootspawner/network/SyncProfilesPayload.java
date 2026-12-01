package com.adminlootspawner.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SyncProfilesPayload(String json) implements CustomPayload {

    public static final CustomPayload.Id<SyncProfilesPayload> ID =
            new CustomPayload.Id<>(Identifier.of("adminlootspawner", "sync_profiles"));

    public static final PacketCodec<RegistryByteBuf, SyncProfilesPayload> CODEC = PacketCodec.of(
            (value, buf) -> PacketCodecs.STRING.encode(buf, value.json()),
            buf -> new SyncProfilesPayload(PacketCodecs.STRING.decode(buf))
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
