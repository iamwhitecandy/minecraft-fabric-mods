package com.servercandy.coins.trade.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TradeSyncPayload(
        boolean readySelf,
        boolean readyPartner,
        int coinsSelf,
        int coinsPartner,
        int countdownSeconds
) implements CustomPayload {
    public static final Id<TradeSyncPayload> ID = new Id<>(Identifier.of("candy_coins", "trade_sync"));
    public static final PacketCodec<RegistryByteBuf, TradeSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, TradeSyncPayload::readySelf,
            PacketCodecs.BOOL, TradeSyncPayload::readyPartner,
            PacketCodecs.INTEGER, TradeSyncPayload::coinsSelf,
            PacketCodecs.INTEGER, TradeSyncPayload::coinsPartner,
            PacketCodecs.INTEGER, TradeSyncPayload::countdownSeconds,
            TradeSyncPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
