package com.servercandy.stacks;

import com.servercandy.stacks.config.StackLimitConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CandyStackLimitsMod implements ModInitializer {
    public static final String MOD_ID = "candy_stack_limits";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        StackLimitConfig.load();
        StackLimitManager.initialize();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            StackLimitManager.initialize();
            LOGGER.info("[CandyStackLimits] Initialized realistic DayZ stack limits: Food={}, Drinks={}, Resources={}",
                    StackLimitConfig.get().foodMaxStack,
                    StackLimitConfig.get().drinkMaxStack,
                    StackLimitConfig.get().resourceMaxStack);
        });
    }
}
