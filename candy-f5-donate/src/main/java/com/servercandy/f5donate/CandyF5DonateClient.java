package com.servercandy.f5donate;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CandyF5DonateClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyF5Donate");

    @Override
    public void onInitializeClient() {
        LOGGER.info("[CandyF5Donate] F5 Donate Menu key shortcut active.");
    }
}
