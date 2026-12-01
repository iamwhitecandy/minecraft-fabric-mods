package com.adminlootspawner.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SaveProfilePayload(String profileJson) implements CustomPayload {

    public static final CustomPayload.Id<SaveProfilePayload> ID =
            new CustomPayload.Id<>(Identifier.of("adminlootspawner", "save_profile"));

    public static final PacketCodec<RegistryByteBuf, SaveProfilePayload> CODEC = PacketCodec.of(
            (value, buf) -> PacketCodecs.STRING.encode(buf, value.profileJson()),
            buf -> new SaveProfilePayload(PacketCodecs.STRING.decode(buf))
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
