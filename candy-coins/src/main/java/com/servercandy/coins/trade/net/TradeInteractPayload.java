package com.servercandy.coins.trade.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TradeInteractPayload(int targetEntityId) implements CustomPayload {
    public static final Id<TradeInteractPayload> ID = new Id<>(Identifier.of("candy_coins", "trade_interact"));
    public static final PacketCodec<RegistryByteBuf, TradeInteractPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, TradeInteractPayload::targetEntityId,
            TradeInteractPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
