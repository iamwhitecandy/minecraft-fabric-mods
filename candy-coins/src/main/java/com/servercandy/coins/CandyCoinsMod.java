package com.servercandy.coins;

import com.servercandy.coins.command.CandyGarageCommand;
import com.servercandy.coins.command.CandyShopCommand;
import com.servercandy.coins.command.CandyVaultCommand;
import com.servercandy.coins.net.ShopNetworking;
import com.servercandy.coins.net.StorageNetworking;
import com.servercandy.coins.net.VaultScreenPayload;
import com.servercandy.coins.shop.ShopRegistry;
import com.servercandy.coins.storage.config.CandyStorageConfigLoader;
import com.servercandy.coins.storage.valet.ValetStorageManager;
import com.servercandy.coins.storage.vault.CandyVaultScreenHandler;
import com.servercandy.coins.storage.vault.VaultStorageManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CandyCoinsMod implements ModInitializer {
    public static final String MOD_ID = "candy_coins";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Item IRON_COIN = new CoinItem(
            new Item.Settings().maxCount(64),
            CoinItem.Type.IRON
    );

    public static final Item SILVER_COIN = new CoinItem(
            new Item.Settings().maxCount(64),
            CoinItem.Type.SILVER
    );

    public static final Item GOLD_COIN = new CoinItem(
            new Item.Settings().maxCount(64),
            CoinItem.Type.GOLD
    );

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Candy Coins Mod (by CandyServer)");

        Registry.register(Registries.ITEM, Identifier.of(MOD_ID, "iron_coin"), IRON_COIN);
        Registry.register(Registries.ITEM, Identifier.of(MOD_ID, "silver_coin"), SILVER_COIN);
        Registry.register(Registries.ITEM, Identifier.of(MOD_ID, "gold_coin"), GOLD_COIN);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(IRON_COIN);
            entries.add(SILVER_COIN);
            entries.add(GOLD_COIN);
        });

        ShopRegistry.init(FabricLoader.getInstance().getConfigDir());
        ShopNetworking.initCommon();
        ShopNetworking.initServer();

        CandyStorageConfigLoader.setConfigDir(FabricLoader.getInstance().getConfigDir());
        CandyStorageConfigLoader.loadFromConfig();
        StorageNetworking.initCommon();
        StorageNetworking.initServer();

        CandyVaultScreenHandler.TYPE = Registry.register(
                Registries.SCREEN_HANDLER,
                Identifier.of(MOD_ID, "candy_vault"),
                new ExtendedScreenHandlerType<>(CandyVaultScreenHandler::new, VaultScreenPayload.CODEC)
        );

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            VaultStorageManager.init(server);
            ValetStorageManager.init(server);
            com.servercandy.coins.database.CandyDatabaseManager.getInstance().initOnServer();
            com.servercandy.coins.util.LuckPermsHelper.initLuckPermsGroups(server);
            com.servercandy.coins.kit.CandyKitManager.getInstance().registerDefaultKits();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            VaultStorageManager.saveAll(server.getRegistryManager());
            ValetStorageManager.saveAll();
            com.servercandy.coins.database.CandyDatabaseManager.getInstance().shutdown();
        });

com.servercandy.coins.kit.CandyKitManager.getInstance().init();

        com.servercandy.coins.teleport.CandyTeleportManager.getInstance().init();

        com.servercandy.coins.database.CandyDatabaseConfigLoader.setConfigDir(FabricLoader.getInstance().getConfigDir());
        com.servercandy.coins.database.CandyDatabaseConfigLoader.loadFromConfig();
        com.servercandy.coins.api.CandyApiConfigLoader.setConfigDir(FabricLoader.getInstance().getConfigDir());
        com.servercandy.coins.api.CandyApiConfigLoader.loadFromConfig();

        com.servercandy.coins.trade.TradeManager.getInstance().init();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            CandyShopCommand.register(dispatcher);
            CandyVaultCommand.register(dispatcher);
            CandyGarageCommand.register(dispatcher);
            com.servercandy.coins.command.CandyBalanceCommand.register(dispatcher);
            com.servercandy.coins.command.CandyDonateCommand.register(dispatcher);
            com.servercandy.coins.command.CandyKitCommand.register(dispatcher);
            com.servercandy.coins.command.CandyTradeCommand.register(dispatcher);
            com.servercandy.coins.teleport.CandyTeleportCommand.register(dispatcher);
        });

        // Intercept world ItemEntities (e.g. from zombies/mobs) to ensure clean guns without attachments + loaded ammo
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof net.minecraft.entity.ItemEntity itemEntity) {
                com.servercandy.coins.util.PointBlankGunHelper.processWorldItemEntity(itemEntity);
            }
        });

        LOGGER.info("Candy Coins Mod initialized with CandyShop, CandyVault, and CandyGarage.");
    }
}
