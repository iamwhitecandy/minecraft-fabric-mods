package com.servercandy.dayzlogout.network;

import com.servercandy.dayzlogout.DayZLogoutMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SafeExitStartPayload() implements CustomPayload {
    public static final CustomPayload.Id<SafeExitStartPayload> ID =
            new CustomPayload.Id<>(Identifier.of(DayZLogoutMod.MOD_ID, "safe_exit_start"));

    public static final PacketCodec<RegistryByteBuf, SafeExitStartPayload> CODEC =
            PacketCodec.unit(new SafeExitStartPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
