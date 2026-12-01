package com.servercandy.dayzlogout.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class ModPackets {
    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(SafeExitStartPayload.ID, SafeExitStartPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SafeExitCancelPayload.ID, SafeExitCancelPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SafeExitSyncPayload.ID, SafeExitSyncPayload.CODEC);
    }
}
