package com.servercandy.medicine.network;

import com.servercandy.medicine.CandyMedicineMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CraftActionPayload(String recipeId) implements CustomPayload {
    public static final CustomPayload.Id<CraftActionPayload> ID =
            new CustomPayload.Id<>(Identifier.of(CandyMedicineMod.MOD_ID, "craft_action"));

    public static final PacketCodec<RegistryByteBuf, CraftActionPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, CraftActionPayload::recipeId, CraftActionPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
