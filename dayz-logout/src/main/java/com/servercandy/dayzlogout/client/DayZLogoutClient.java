package com.servercandy.dayzlogout.client;

import com.servercandy.dayzlogout.client.gui.SafeExitScreen;
import com.servercandy.dayzlogout.client.render.CombatDummyRenderer;
import com.servercandy.dayzlogout.entity.ModEntities;
import com.servercandy.dayzlogout.network.SafeExitSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

@Environment(EnvType.CLIENT)
public class DayZLogoutClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.COMBAT_DUMMY, CombatDummyRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(SafeExitSyncPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                SafeExitScreen screen = SafeExitScreen.getCurrent();
                if (screen != null) {
                    screen.updateStatus(payload.remainingTicks(), payload.maxTicks(), payload.damageReset(), payload.active());
                }
            });
        });
    }
}
