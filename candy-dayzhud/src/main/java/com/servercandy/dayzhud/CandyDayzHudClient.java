package com.servercandy.dayzhud;

import com.servercandy.dayzhud.config.DayzHudConfig;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CandyDayzHudClient implements ClientModInitializer {
    public static final String MOD_ID = "candy_dayzhud";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        DayzHudConfig.load();
        LOGGER.info("Candy DayZ HUD initialized successfully!");
    }
}
