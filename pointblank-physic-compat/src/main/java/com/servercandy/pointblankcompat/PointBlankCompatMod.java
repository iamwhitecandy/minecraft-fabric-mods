package com.servercandy.pointblankcompat;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.class_2170; // CommandManager
import net.minecraft.class_3222; // ServerPlayerEntity
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PointBlankCompatMod implements ModInitializer {
    public static final String MOD_ID = "pointblank-physic-compat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[PointBlank Physic Compat] Registering firearm unload system (/unloadgun)...");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(class_2170.method_9247("unloadgun")
                .executes(context -> {
                    try {
                        class_3222 player = context.getSource().method_9207();
                        if (player != null) {
                            WeaponUnloadManager.tryUnloadGun(player);
                        }
                    } catch (Throwable t) {
                        LOGGER.error("Error executing unloadgun command", t);
                    }
                    return 1;
                })
            );
        });
    }
}
