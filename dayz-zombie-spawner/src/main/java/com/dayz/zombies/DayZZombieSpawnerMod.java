package com.dayz.zombies;

import com.dayz.zombies.ai.DayZAIHelper;
import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.DropConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import com.dayz.zombies.config.ZombieProfileConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class DayZZombieSpawnerMod implements ModInitializer {

    public static final String MOD_ID = "dayz-zombie-spawner";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing DayZ Zombie Spawner Mod...");

        ZombieConfigManager.load();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("dayzzombies")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("reload")
                            .executes(ctx -> {
                                ZombieConfigManager.load();
                                ctx.getSource().sendFeedback(() ->
                                        Text.literal("DayZ Zombie Spawner configuration reloaded!").formatted(Formatting.GREEN), true);
                                return 1;
                            }))
            );
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ZombieEntity zombie && zombie.getCommandTags().contains("DayZZombie")) {
                long spawnerPosLong = 0L;
                boolean hasSpawner = false;
                String profileId = null;

                for (String tag : zombie.getCommandTags()) {
                    if (tag.startsWith("DayZSpawner:")) {
                        try {
                            spawnerPosLong = Long.parseLong(tag.substring("DayZSpawner:".length()));
                            hasSpawner = true;
                        } catch (Exception ignored) {}
                    } else if (tag.startsWith("DayZProfile:")) {
                        profileId = tag.substring("DayZProfile:".length());
                    }
                }

                if (hasSpawner) {
                    com.dayz.zombies.spawner.ZombieSpawnManager.onZombieKilled(spawnerPosLong, profileId, zombie.getWorld().getTime());
                }

                DayZZombiesConfig config = ZombieConfigManager.getConfig();
                ZombieProfileConfig profile = DayZAIHelper.getProfileForZombie(zombie);
                if (profile != null) {
                    List<DropConfig> drops = profile.getCustomDrops(config);
                    if (drops != null) {
                        for (DropConfig drop : drops) {
                            if (drop.chance <= 0 || drop.itemId == null || drop.itemId.isEmpty()) continue;
                            if (zombie.getRandom().nextDouble() < drop.chance) {
                                Identifier id = Identifier.tryParse(drop.itemId);
                                if (id != null && Registries.ITEM.containsId(id)) {
                                    Item item = Registries.ITEM.get(id);
                                    int count = drop.minCount >= drop.maxCount
                                            ? drop.minCount
                                            : drop.minCount + zombie.getRandom().nextInt(drop.maxCount - drop.minCount + 1);
                                    if (count > 0) {
                                        ItemEntity itemEntity = new ItemEntity(
                                                zombie.getWorld(),
                                                zombie.getX(),
                                                zombie.getY() + 0.5,
                                                zombie.getZ(),
                                                new ItemStack(item, count)
                                        );
                                        zombie.getWorld().spawnEntity(itemEntity);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        });

        LOGGER.info("DayZ Zombie Spawner Mod initialized successfully.");
    }
}
