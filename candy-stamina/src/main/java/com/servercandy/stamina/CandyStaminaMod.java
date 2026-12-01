package com.servercandy.stamina;

import com.servercandy.stamina.config.StaminaConfig;
import com.servercandy.stamina.data.PlayerStaminaAccess;
import com.servercandy.stamina.network.StaminaPunchPayload;
import com.servercandy.stamina.network.StaminaSyncPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CandyStaminaMod implements ModInitializer {
    public static final String MOD_ID = "candy_stamina";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Candy Stamina by ServerCandy...");
        StaminaConfig.load();

        PayloadTypeRegistry.playS2C().register(StaminaSyncPayload.ID, StaminaSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(StaminaPunchPayload.ID, StaminaPunchPayload.CODEC);

        // Receive punch notification packet from client
        ServerPlayNetworking.registerGlobalReceiver(StaminaPunchPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                if (player instanceof PlayerStaminaAccess access) {
                    access.candyStamina$consumeStamina(StaminaConfig.get().punchCost);
                }
            });
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (handler.player instanceof PlayerStaminaAccess access) {
                sender.sendPacket(new StaminaSyncPayload(
                        access.candyStamina$getStamina(),
                        StaminaConfig.get().maxStamina,
                        access.candyStamina$isExhausted()
                ));
            }
        });

        LOGGER.info("Candy Stamina initialized successfully.");
    }
}
