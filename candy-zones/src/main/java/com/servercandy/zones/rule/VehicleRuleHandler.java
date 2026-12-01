package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.ZoneFlags;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;

import java.lang.reflect.Method;

/**
 * Handles vehicle anti-theft and mounting protection in safezones.
 * If vehicle_theft is false, non-owners cannot enter or mount vehicles.
 * Admins with OP permission level >= 2 or creative mode bypass this restriction.
 */
public class VehicleRuleHandler {

    public static final String OWNER_TAG_PREFIX = "CandyZones_Owner:";

    public static void register() {
        UseEntityCallback.EVENT.register(VehicleRuleHandler::onUseEntity);
    }

    public static ActionResult onUseEntity(PlayerEntity player, World world, Hand hand, Entity target, EntityHitResult hitResult) {
        if (world.isClient() || target == null || player == null) {
            return ActionResult.PASS;
        }

        if (isVehicle(target)) {
            if (ZoneManager.getInstance().isFlagFalse(world, target.getPos(), ZoneFlags.VEHICLE_THEFT)) {
                if (!isAuthorized(target, player)) {
                    player.sendMessage(Text.literal("§c[CandyZones] Vehicle theft is disabled in this safezone!"), true);
                    return ActionResult.FAIL;
                }
            }
        }

        return ActionResult.PASS;
    }

    /**
     * Identifies if an entity is a DayZ vehicle (e.g., DayzCarEntity from candy-car).
     */
    public static boolean isVehicle(Entity entity) {
        if (entity == null) {
            return false;
        }
        try {
            net.minecraft.util.Identifier id = net.minecraft.entity.EntityType.getId(entity.getType());
            if (id != null) {
                String typeId = id.toString();
                if ("candy_car:dayz_car".equals(typeId) || typeId.contains("car")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        String className = entity.getClass().getSimpleName();
        return className.endsWith("DayzCarEntity") || className.contains("CarEntity");
    }

    /**
     * Checks if a player is authorized to access or mount the vehicle.
     * Admin OP level >= 2 and creative mode bypass.
     * Otherwise, checks vehicle owner UUID and persistent zone ownership tags.
     */
    public static boolean isAuthorized(Entity vehicle, PlayerEntity player) {
        if (player == null || vehicle == null) {
            return false;
        }

        if (player.hasPermissionLevel(2) || player.getAbilities().creativeMode) {
            return true;
        }

        String playerUuid = player.getUuidAsString();

        try {
            Method canAccess = vehicle.getClass().getMethod("canPlayerAccess", PlayerEntity.class);
            Object res = canAccess.invoke(vehicle, player);
            if (res instanceof Boolean b && !b) {
                return false;
            }
        } catch (Throwable ignored) {
        }

        try {
            Method getOwner = vehicle.getClass().getMethod("getOwnerUuid");
            Object res = getOwner.invoke(vehicle);
            if (res instanceof String ownerUuid && !ownerUuid.isEmpty()) {
                if (ownerUuid.equals(playerUuid)) {
                    vehicle.addCommandTag(OWNER_TAG_PREFIX + ownerUuid);
                    return true;
                }
                return false;
            }
        } catch (Throwable ignored) {
        }

        for (String tag : vehicle.getCommandTags()) {
            if (tag.startsWith(OWNER_TAG_PREFIX)) {
                String taggedOwner = tag.substring(OWNER_TAG_PREFIX.length());
                return taggedOwner.equals(playerUuid);
            }
        }

        // Unowned vehicle in safezone: allow access and tag as owned by this player
        vehicle.addCommandTag(OWNER_TAG_PREFIX + playerUuid);
        return true;
    }
}
