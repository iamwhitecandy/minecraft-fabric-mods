package com.servercandy.medicine.network;

import com.servercandy.medicine.CandyMedicineMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TearClothingPayload(int handSlot) implements CustomPayload {
    public static final CustomPayload.Id<TearClothingPayload> ID =
            new CustomPayload.Id<>(Identifier.of(CandyMedicineMod.MOD_ID, "tear_clothing"));

    public static final PacketCodec<RegistryByteBuf, TearClothingPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.INTEGER, TearClothingPayload::handSlot, TearClothingPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
