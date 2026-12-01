package com.vicinity.looting.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VicinityLootingClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("vicinity_looting_client");

    @Override
    public void onInitializeClient() {
        LOGGER.info("[Vicinity Looting] Client initialized.");
    }
}
