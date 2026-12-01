package com.servercandy.dayzlogout.network;

import com.servercandy.dayzlogout.DayZLogoutMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SafeExitCancelPayload() implements CustomPayload {
    public static final CustomPayload.Id<SafeExitCancelPayload> ID =
            new CustomPayload.Id<>(Identifier.of(DayZLogoutMod.MOD_ID, "safe_exit_cancel"));

    public static final PacketCodec<RegistryByteBuf, SafeExitCancelPayload> CODEC =
            PacketCodec.unit(new SafeExitCancelPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
