package com.servercandy.coins.trade.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TradePromptPayload(String senderName, int durationMs) implements CustomPayload {
    public static final Id<TradePromptPayload> ID = new Id<>(Identifier.of("candy_coins", "trade_prompt"));
    public static final PacketCodec<RegistryByteBuf, TradePromptPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, TradePromptPayload::senderName,
            PacketCodecs.INTEGER, TradePromptPayload::durationMs,
            TradePromptPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
