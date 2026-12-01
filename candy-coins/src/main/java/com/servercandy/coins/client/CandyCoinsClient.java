package com.servercandy.coins.client;

import com.servercandy.coins.net.OpenShopPayload;
import com.servercandy.coins.net.OpenValetPayload;
import com.servercandy.coins.net.ValetSyncPayload;
import com.servercandy.coins.net.VaultSyncPayload;
import com.servercandy.coins.shop.ShopRegistry;
import com.servercandy.coins.storage.vault.CandyVaultScreenHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class CandyCoinsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(OpenShopPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                if (payload.configJson() != null && !payload.configJson().isEmpty()) {
                    ShopRegistry.loadFromJson(payload.configJson());
                }
                MinecraftClient.getInstance().setScreen(new CandyShopScreen(payload.category(), payload.title()));
            });
        });

        HandledScreens.register(CandyVaultScreenHandler.TYPE, CandyVaultScreen::new);

        // CandyVault Sync Receiver (for dynamic lease renewal updates in GUI)
        ClientPlayNetworking.registerGlobalReceiver(VaultSyncPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                if (MinecraftClient.getInstance().currentScreen instanceof CandyVaultScreen vaultScreen) {
                    vaultScreen.updateSyncData(payload.syncDataJson());
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(OpenValetPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                MinecraftClient.getInstance().setScreen(new ValetScreen(
                        payload.openX(), payload.openY(), payload.openZ(),
                        payload.isAdmin(), payload.targetPlayerName(), payload.garageDataJson()
                ));
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ValetSyncPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                if (MinecraftClient.getInstance().currentScreen instanceof ValetScreen valetScreen) {
                    valetScreen.updateGarageJson(payload.garageDataJson());
                }
            });
        });

        HandledScreens.register(com.servercandy.coins.trade.CandyTradeScreenHandler.TYPE, com.servercandy.coins.trade.client.CandyTradeScreen::new);

        ClientPlayNetworking.registerGlobalReceiver(com.servercandy.coins.trade.net.TradeSyncPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                if (MinecraftClient.getInstance().currentScreen instanceof com.servercandy.coins.trade.client.CandyTradeScreen tradeScreen) {
                    tradeScreen.updateSync(
                            payload.readySelf(),
                            payload.readyPartner(),
                            payload.coinsSelf(),
                            payload.coinsPartner(),
                            payload.countdownSeconds()
                    );
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(com.servercandy.coins.trade.net.TradePromptPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                com.servercandy.coins.trade.client.TradePromptHud.showPrompt(payload.senderName(), payload.durationMs());
            });
        });

        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(com.servercandy.coins.trade.client.TradePromptHud::render);
    }
}
