package com.servercandy.dayzhud.integration;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerEntity;

public class ThirstDataProvider {
    private static final boolean TAN_LOADED = FabricLoader.getInstance().isModLoaded("toughasnails");

    public static float getThirst(PlayerEntity player) {
        if (TAN_LOADED) {
            return TanThirstAdapter.getThirstLevel(player);
        }
        return 1.0f;
    }

    public static boolean isTanLoaded() {
        return TAN_LOADED;
    }
}
