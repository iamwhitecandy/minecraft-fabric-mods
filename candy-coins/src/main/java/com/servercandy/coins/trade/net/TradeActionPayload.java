package com.servercandy.coins.trade.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TradeActionPayload(int action, int coins, boolean ready) implements CustomPayload {
    public static final int ACTION_SET_COINS = 1;
    public static final int ACTION_SET_READY = 2;
    public static final int ACTION_CANCEL = 3;

    public static final Id<TradeActionPayload> ID = new Id<>(Identifier.of("candy_coins", "trade_action"));
    public static final PacketCodec<RegistryByteBuf, TradeActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, TradeActionPayload::action,
            PacketCodecs.INTEGER, TradeActionPayload::coins,
            PacketCodecs.BOOL, TradeActionPayload::ready,
            TradeActionPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
