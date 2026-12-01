package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ShopActionPayload(String entryId, boolean isBuy, int quantity) implements CustomPayload {
    public static final Id<ShopActionPayload> ID = new Id<>(Identifier.of("candy_coins", "shop_action"));
    public static final PacketCodec<RegistryByteBuf, ShopActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, ShopActionPayload::entryId,
            PacketCodecs.BOOL, ShopActionPayload::isBuy,
            PacketCodecs.INTEGER, ShopActionPayload::quantity,
            ShopActionPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
