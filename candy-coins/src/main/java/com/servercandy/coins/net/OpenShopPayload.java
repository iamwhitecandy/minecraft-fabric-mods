package com.servercandy.coins.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record OpenShopPayload(String category, String title, String configJson) implements CustomPayload {
    public static final Id<OpenShopPayload> ID = new Id<>(Identifier.of("candy_coins", "open_shop"));
    public static final PacketCodec<RegistryByteBuf, OpenShopPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, OpenShopPayload::category,
            PacketCodecs.STRING, OpenShopPayload::title,
            PacketCodecs.string(262144), OpenShopPayload::configJson,
            OpenShopPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
