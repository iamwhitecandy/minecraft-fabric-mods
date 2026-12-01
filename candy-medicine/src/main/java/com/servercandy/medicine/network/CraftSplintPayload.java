package com.servercandy.medicine.network;

import com.servercandy.medicine.CandyMedicineMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CraftSplintPayload() implements CustomPayload {
    public static final CustomPayload.Id<CraftSplintPayload> ID =
            new CustomPayload.Id<>(Identifier.of(CandyMedicineMod.MOD_ID, "craft_splint"));

    public static final PacketCodec<RegistryByteBuf, CraftSplintPayload> CODEC =
            PacketCodec.unit(new CraftSplintPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
