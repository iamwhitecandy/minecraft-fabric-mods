package com.servercandy.dayzlogout;

import com.servercandy.dayzlogout.config.ModConfig;
import com.servercandy.dayzlogout.entity.CombatDummyEntity;
import com.servercandy.dayzlogout.entity.ModEntities;
import com.servercandy.dayzlogout.network.ModPackets;
import com.servercandy.dayzlogout.network.SafeExitCancelPayload;
import com.servercandy.dayzlogout.network.SafeExitStartPayload;
import com.servercandy.dayzlogout.server.CombatDummyManager;
import com.servercandy.dayzlogout.server.SafeExitManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DayZLogoutMod implements ModInitializer {
    public static final String MOD_ID = "dayzlogout";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing DayZ Logout Mod (Fabric 1.21.1)...");

        ModConfig.load();
        ModPackets.registerCommon();
        ModEntities.register();
        FabricDefaultAttributeRegistry.register(ModEntities.COMBAT_DUMMY, CombatDummyEntity.createCombatDummyAttributes());

        ServerPlayNetworking.registerGlobalReceiver(SafeExitStartPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                SafeExitManager.getInstance().startSafeExit(context.player());
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(SafeExitCancelPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                SafeExitManager.getInstance().cancelSafeExit(context.player(), null);
            });
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            CombatDummyManager.getInstance().init(server);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            SafeExitManager.getInstance().tick(server);
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (entity instanceof ServerPlayerEntity player) {
                if (SafeExitManager.getInstance().isInSafeExit(player)) {
                    SafeExitManager.getInstance().onPlayerDamaged(player);
                }
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            CombatDummyManager.getInstance().onPlayerJoin(handler.getPlayer());
        });
    }
}
