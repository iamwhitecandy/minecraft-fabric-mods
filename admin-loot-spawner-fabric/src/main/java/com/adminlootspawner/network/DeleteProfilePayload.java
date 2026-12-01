package com.adminlootspawner.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record DeleteProfilePayload(String profileId) implements CustomPayload {

    public static final CustomPayload.Id<DeleteProfilePayload> ID =
            new CustomPayload.Id<>(Identifier.of("adminlootspawner", "delete_profile"));

    public static final PacketCodec<RegistryByteBuf, DeleteProfilePayload> CODEC = PacketCodec.of(
            (value, buf) -> PacketCodecs.STRING.encode(buf, value.profileId()),
            buf -> new DeleteProfilePayload(PacketCodecs.STRING.decode(buf))
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
