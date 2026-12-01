package com.servercandy.dayzlogout.network;

import com.servercandy.dayzlogout.DayZLogoutMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SafeExitSyncPayload(int remainingTicks, int maxTicks, boolean damageReset, boolean active) implements CustomPayload {
    public static final CustomPayload.Id<SafeExitSyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(DayZLogoutMod.MOD_ID, "safe_exit_sync"));

    public static final PacketCodec<RegistryByteBuf, SafeExitSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, SafeExitSyncPayload::remainingTicks,
            PacketCodecs.INTEGER, SafeExitSyncPayload::maxTicks,
            PacketCodecs.BOOL, SafeExitSyncPayload::damageReset,
            PacketCodecs.BOOL, SafeExitSyncPayload::active,
            SafeExitSyncPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
