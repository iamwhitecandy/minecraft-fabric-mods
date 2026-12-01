package com.dayz.zombies.spawner;

import com.adminlootspawner.block.entity.LootSpawnerBlockEntity;
import com.dayz.zombies.DayZZombieSpawnerMod;
import com.dayz.zombies.config.DayZZombiesConfig;
import com.dayz.zombies.config.ZombieConfigManager;
import com.dayz.zombies.config.ZombieProfileConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ZombieSpawnManager {

    private static final Map<Long, Long> SPAWNER_COOLDOWNS = new HashMap<>();

    public static void onZombieKilled(long spawnerPosLong, String profileId, long worldTime) {
        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        ZombieProfileConfig profile = ZombieConfigManager.getProfile(profileId);
        int cooldownSec = profile.getRespawnCooldownSeconds(config);
        long cooldownTicks = cooldownSec * 20L;
        SPAWNER_COOLDOWNS.put(spawnerPosLong, worldTime + cooldownTicks);
    }

    public static void onZombieKilled(long spawnerPosLong, long worldTime) {
        onZombieKilled(spawnerPosLong, null, worldTime);
    }

    public static boolean isOnCooldown(long spawnerPosLong, long worldTime) {
        Long nextSpawn = SPAWNER_COOLDOWNS.get(spawnerPosLong);
        return nextSpawn != null && worldTime < nextSpawn;
    }

    public static void onSpawnerTick(ServerWorld world, BlockPos pos, LootSpawnerBlockEntity be) {
        DayZZombiesConfig config = ZombieConfigManager.getConfig();
        if (!config.enabled) return;

        if (isOnCooldown(pos.asLong(), world.getTime())) {
            return;
        }

        // Distribute checks across ticks using spawner pos hash
        if ((world.getTime() + Math.abs(pos.hashCode())) % config.checkIntervalTicks != 0) {
            return;
        }

        Box playerSearchBox = new Box(pos).expand(config.playerActivationDistance);
        List<PlayerEntity> nearbyPlayers = world.getEntitiesByClass(PlayerEntity.class, playerSearchBox, LivingEntity::isAlive);
        if (nearbyPlayers.isEmpty()) {
            return;
        }

        String profileId = be.getProfileId();
        ZombieProfileConfig profile = ZombieConfigManager.getProfile(profileId);

        long spawnerPosLong = pos.asLong();
        double searchRadius = Math.max(config.maxSpawnRadius + 6.0, config.despawnDistance);
        Box spawnerBox = new Box(pos).expand(searchRadius);
        List<ZombieEntity> myZombies = world.getEntitiesByClass(ZombieEntity.class, spawnerBox,
                z -> z.isAlive() && z.getCommandTags().contains("DayZSpawner:" + spawnerPosLong));

        double effectiveLeashRadius = Math.max(config.spawnerLeashRadius, config.maxSpawnRadius + 6.0);
        double leashRadiusSq = effectiveLeashRadius * effectiveLeashRadius;
        for (ZombieEntity z : myZombies) {
            if (z.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > leashRadiusSq) {
                onZombieKilled(spawnerPosLong, profileId, world.getTime());
                return;
            }
        }

        if (myZombies.size() >= profile.getMaxZombies(config)) {
            return;
        }

        Box areaBox = new Box(pos).expand(28.0);
        List<ZombieEntity> areaZombies = world.getEntitiesByClass(ZombieEntity.class, areaBox,
                z -> z.isAlive() && z.getCommandTags().contains("DayZZombie"));

        if (areaZombies.size() >= config.areaZombieDensityCap) {
            return;
        }

        if (world.getRandom().nextDouble() > profile.getSpawnChance(config)) {
            return;
        }

        BlockPos spawnPos = StreetSpawnHelper.findStreetSpawnPos(world, pos, config, nearbyPlayers);
        if (spawnPos == null) {
            return;
        }

        spawnZombieAt(world, spawnPos, pos, profileId, profile);
    }

    private static void spawnZombieAt(ServerWorld world, BlockPos spawnPos, BlockPos spawnerPos, String profileId, ZombieProfileConfig profile) {
        ZombieEntity zombie = new ZombieEntity(EntityType.ZOMBIE, world);
        zombie.refreshPositionAndAngles(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, world.getRandom().nextFloat() * 360.0F, 0.0F);
        zombie.initialize(world, world.getLocalDifficulty(spawnPos), SpawnReason.MOB_SUMMONED, null);

        DayZZombiesConfig config = ZombieConfigManager.getConfig();

        // Baby or adult (strictly disable babies if allowBabyZombies is false or babyChance <= 0)
        double babyChance = profile.getBabyChance(config);
        if (!config.allowBabyZombies || babyChance <= 0.0 || world.getRandom().nextDouble() >= babyChance) {
            zombie.setBaby(false);
        } else {
            zombie.setBaby(true);
        }

        // Prevent picking up items from the ground
        zombie.setCanPickUpLoot(false);

        int xp = profile.getXpDrop(config);
        if (xp == 0 || (profile.isDisableExperienceDrop(config) && xp < 0)) {
            zombie.disableExperienceDropping();
        }

        EntityAttributeInstance maxHealth = zombie.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            double h = profile.getHealth(config);
            maxHealth.setBaseValue(h);
            zombie.setHealth((float) h);
        }

        EntityAttributeInstance speed = zombie.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) {
            double finalSpeed = profile.getMovementSpeed(config);
            if (world.getRandom().nextDouble() < profile.getRunnerChance(config)) {
                finalSpeed += 0.05; // Runner speed boost!
            }
            speed.setBaseValue(finalSpeed);
        }

        EntityAttributeInstance damage = zombie.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damage != null) {
            damage.setBaseValue(profile.getAttackDamage(config));
        }

        EntityAttributeInstance followRange = zombie.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
        if (followRange != null) {
            followRange.setBaseValue(profile.getFollowRange(config));
        }

        EntityAttributeInstance knockback = zombie.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.setBaseValue(profile.getKnockbackResistance(config));
        }

        float dropChance = profile.getEquipmentDropChance(config);
        equipItem(zombie, EquipmentSlot.HEAD, profile.getHelmet(), dropChance);
        equipItem(zombie, EquipmentSlot.CHEST, profile.getChestplate(), dropChance);
        equipItem(zombie, EquipmentSlot.LEGS, profile.getLeggings(), dropChance);
        equipItem(zombie, EquipmentSlot.FEET, profile.getBoots(), dropChance);
        equipItem(zombie, EquipmentSlot.MAINHAND, profile.getMainHand(), dropChance);
        equipItem(zombie, EquipmentSlot.OFFHAND, profile.getOffHand(), dropChance);

        zombie.addCommandTag("DayZZombie");
        zombie.addCommandTag("DayZSpawner:" + spawnerPos.asLong());
        zombie.addCommandTag("DayZOrigin:" + spawnPos.getX() + "," + spawnPos.getY() + "," + spawnPos.getZ());
        if (profileId != null && !profileId.isEmpty()) {
            zombie.addCommandTag("DayZProfile:" + profileId);
        }
        com.dayz.zombies.ai.DayZAIHelper.getMemory(zombie).spawnOrigin = spawnPos;

        world.spawnEntity(zombie);
    }

    private static void equipItem(ZombieEntity zombie, EquipmentSlot slot, String itemDesc, float dropChance) {
        if (itemDesc == null || itemDesc.isEmpty()) {
            // Explicitly clear slot to prevent vanilla initialize() from giving random weapons/tools
            zombie.equipStack(slot, ItemStack.EMPTY);
            zombie.setEquipmentDropChance(slot, 0.0f);
            return;
        }

        try {
            String[] parts = itemDesc.split(":");
            if (parts.length >= 2) {
                Identifier id = Identifier.of(parts[0], parts[1]);
                if (Registries.ITEM.containsId(id)) {
                    Item item = Registries.ITEM.get(id);
                    ItemStack stack = new ItemStack(item);

                    if (parts.length >= 3 && parts[2].startsWith("#")) {
                        int color = Integer.parseInt(parts[2].substring(1), 16);
                        stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(color, true));
                    }

                    zombie.equipStack(slot, stack);
                    zombie.setEquipmentDropChance(slot, dropChance);
                }
            }
        } catch (Exception e) {
            DayZZombieSpawnerMod.LOGGER.error("Failed to equip item: " + itemDesc, e);
        }
    }
}
