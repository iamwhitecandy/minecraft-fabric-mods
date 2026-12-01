package com.servercandy.zones;

import com.servercandy.zones.command.ZoneCommand;
import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.notification.ZoneNotificationHandler;
import com.servercandy.zones.rule.BuildRuleHandler;
import com.servercandy.zones.rule.DamageRuleHandler;
import com.servercandy.zones.rule.SpawnRuleHandler;
import com.servercandy.zones.rule.VehicleRuleHandler;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CandyZonesMod implements ModInitializer {
    public static final String MOD_ID = "candy_zones";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[{}] Initializing candy-zones mod...", MOD_ID);
        ZoneManager.getInstance().load();
        LOGGER.info("[{}] Loaded {} zones.", MOD_ID, ZoneManager.getInstance().getAllZones().size());

        DamageRuleHandler.register();
        VehicleRuleHandler.register();
        BuildRuleHandler.register();
        SpawnRuleHandler.register();

        ZoneCommand.register();
        ZoneNotificationHandler.register();

        LOGGER.info("[{}] candy-zones mod initialized successfully.", MOD_ID);
    }
}
