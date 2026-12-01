package com.customspawn;

import com.customspawn.command.CustomSpawnCommand;
import com.customspawn.config.ConfigManager;
import com.customspawn.config.ModConfig;
import com.customspawn.logic.SpawnManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CustomSpawnMod implements ModInitializer {
    public static final String MOD_ID = "customspawn";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final String FIRST_JOIN_TAG = "customspawn.joined";

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Custom Spawn Points mod...");

        ConfigManager.loadConfig();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            CustomSpawnCommand.register(dispatcher);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            if (!player.getCommandTags().contains(FIRST_JOIN_TAG)) {
                player.addCommandTag(FIRST_JOIN_TAG);
                ModConfig config = ConfigManager.getConfig();
                if (config.enabled && config.firstJoinEnabled) {
                    LOGGER.info("Player {} joined for the first time. Teleporting to custom spawn...", player.getName().getString());
                    SpawnManager.teleportToCustomSpawn(player);
                }
                giveStarterKit(player);
            }
        });

        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (!alive) {
                giveStarterKit(newPlayer);
            }
        });

        LOGGER.info("Custom Spawn Points mod initialized successfully!");
    }

    public static void giveStarterKit(ServerPlayerEntity player) {
        net.minecraft.item.Item flashlight = net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of("candy_flashlight", "flashlight"));
        net.minecraft.item.Item rag = net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of("candy_medicine", "rag"));

        if (flashlight != net.minecraft.item.Items.AIR) {
            player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(flashlight, 1));
        }
        if (rag != net.minecraft.item.Items.AIR) {
            player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(rag, 2));
        }
    }
}
