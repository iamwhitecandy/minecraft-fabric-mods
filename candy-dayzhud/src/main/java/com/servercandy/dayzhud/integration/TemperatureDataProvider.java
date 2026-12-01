package com.servercandy.dayzhud.integration;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerEntity;

public class TemperatureDataProvider {
    private static final boolean TAN_LOADED = FabricLoader.getInstance().isModLoaded("toughasnails");

    public static int getTemperature(PlayerEntity player) {
        if (TAN_LOADED) {
            return TanTemperatureAdapter.getPlayerTemperature(player);
        }
        return 0; // NEUTRAL
    }

    public static boolean isTanLoaded() {
        return TAN_LOADED;
    }
}
