package com.vicinity.looting.network;

import com.vicinity.looting.VicinityLootingMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record PickupVicinityItemPayload(int entityId, boolean shiftClick, boolean rightClick) implements CustomPayload {
    public static final CustomPayload.Id<PickupVicinityItemPayload> ID =
            new CustomPayload.Id<>(Identifier.of(VicinityLootingMod.MOD_ID, "pickup_item"));

    public static final PacketCodec<RegistryByteBuf, PickupVicinityItemPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, PickupVicinityItemPayload::entityId,
            PacketCodecs.BOOL, PickupVicinityItemPayload::shiftClick,
            PacketCodecs.BOOL, PickupVicinityItemPayload::rightClick,
            PickupVicinityItemPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
