package com.servercandy.coins.trade.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TradeScreenPayload(
        String sessionUuid,
        String partnerName,
        int initialSelfCoins,
        int initialPartnerCoins
) implements CustomPayload {
    public static final Id<TradeScreenPayload> ID = new Id<>(Identifier.of("candy_coins", "trade_screen"));
    public static final PacketCodec<RegistryByteBuf, TradeScreenPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, TradeScreenPayload::sessionUuid,
            PacketCodecs.STRING, TradeScreenPayload::partnerName,
            PacketCodecs.INTEGER, TradeScreenPayload::initialSelfCoins,
            PacketCodecs.INTEGER, TradeScreenPayload::initialPartnerCoins,
            TradeScreenPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
