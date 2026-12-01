package com.servercandy.stamina;

import com.servercandy.stamina.data.PlayerStaminaAccess;
import com.servercandy.stamina.network.StaminaSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class CandyStaminaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(StaminaSyncPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                if (context.player() instanceof PlayerStaminaAccess access) {
                    access.candyStamina$setStamina(payload.stamina());
                    access.candyStamina$setExhausted(payload.exhausted());
                }
            });
        });
    }
}
