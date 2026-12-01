package com.servercandy.firstperson;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CandyFirstPersonClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyFirstPerson");

    @Override
    public void onInitializeClient() {
        LOGGER.info("[CandyFirstPerson] Strict First-Person perspective lock active.");
    }
}
