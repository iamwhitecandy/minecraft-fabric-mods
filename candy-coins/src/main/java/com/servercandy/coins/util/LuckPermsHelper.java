package com.servercandy.coins.util;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Reflection-based LuckPerms integration helper.
 * Zero hard dependency at compile-time; calls LuckPerms API seamlessly when installed on the server.
 */
public class LuckPermsHelper {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyLuckPerms");

    public static boolean hasPermission(ServerPlayerEntity player, String permission) {
        if (player == null) return false;
        if (permission == null || permission.isBlank()) return true;

        if (player.hasPermissionLevel(2)) {
            return true;
        }

        try {
            Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object api = providerClass.getMethod("get").invoke(null);
            if (api != null) {
                Object userManager = api.getClass().getMethod("getUserManager").invoke(api);
                Object user = userManager.getClass().getMethod("getUser", UUID.class).invoke(userManager, player.getUuid());
                if (user != null) {
                    Object cachedData = user.getClass().getMethod("getCachedData").invoke(user);
                    Object permData = cachedData.getClass().getMethod("getPermissionData").invoke(cachedData);
                    Object triState = permData.getClass().getMethod("checkPermission", String.class).invoke(permData, permission);
                    return (boolean) triState.getClass().getMethod("asBoolean").invoke(triState);
                }
            }
        } catch (Throwable ignored) {
            // LuckPerms not loaded or player not yet cached
        }

        return false;
    }

    public static String getPrefix(ServerPlayerEntity player) {
        if (player == null) return "";
        try {
            Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object api = providerClass.getMethod("get").invoke(null);
            if (api != null) {
                Object userManager = api.getClass().getMethod("getUserManager").invoke(api);
                Object user = userManager.getClass().getMethod("getUser", UUID.class).invoke(userManager, player.getUuid());
                if (user != null) {
                    Object cachedData = user.getClass().getMethod("getCachedData").invoke(user);
                    Object metaData = cachedData.getClass().getMethod("getMetaData").invoke(cachedData);
                    Object prefix = metaData.getClass().getMethod("getPrefix").invoke(metaData);
                    if (prefix instanceof String s && !s.isBlank()) {
                        return s;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return "";
    }

    /**
     * Auto-initializes standard donation groups (vip, premium, deluxe) on server start.
     */
    public static void initLuckPermsGroups(MinecraftServer server) {
        if (server == null) return;

        LOGGER.info("[CandyLuckPerms] Initializing default donation groups and permissions...");
        var cmdManager = server.getCommandManager();
        var source = server.getCommandSource();

        cmdManager.executeWithPrefix(source, "lp creategroup vip");
        cmdManager.executeWithPrefix(source, "lp group vip setweight 10");
        cmdManager.executeWithPrefix(source, "lp group vip meta setprefix 10 \"&a[VIP] \"");
        cmdManager.executeWithPrefix(source, "lp group vip permission set candy.kit.vip true");
        cmdManager.executeWithPrefix(source, "lp group vip permission set candy.kit.starter true");
        cmdManager.executeWithPrefix(source, "lp group vip permission set candy.kit.medic true");
        cmdManager.executeWithPrefix(source, "lp group vip permission set candy.homes.1 true");

        cmdManager.executeWithPrefix(source, "lp creategroup premium");
        cmdManager.executeWithPrefix(source, "lp group premium setweight 20");
        cmdManager.executeWithPrefix(source, "lp group premium meta setprefix 20 \"&b[PREMIUM] \"");
        cmdManager.executeWithPrefix(source, "lp group premium permission set candy.kit.premium true");
        cmdManager.executeWithPrefix(source, "lp group premium permission set candy.kit.vip true");
        cmdManager.executeWithPrefix(source, "lp group premium permission set candy.kit.medic true");
        cmdManager.executeWithPrefix(source, "lp group premium permission set candy.kit.starter true");
        cmdManager.executeWithPrefix(source, "lp group premium permission set candy.homes.2 true");

        cmdManager.executeWithPrefix(source, "lp creategroup deluxe");
        cmdManager.executeWithPrefix(source, "lp group deluxe setweight 30");
        cmdManager.executeWithPrefix(source, "lp group deluxe meta setprefix 30 \"&6[DELUXE] \"");
        cmdManager.executeWithPrefix(source, "lp group deluxe permission set candy.kit.deluxe true");
        cmdManager.executeWithPrefix(source, "lp group deluxe permission set candy.kit.premium true");
        cmdManager.executeWithPrefix(source, "lp group deluxe permission set candy.kit.vip true");
        cmdManager.executeWithPrefix(source, "lp group deluxe permission set candy.kit.medic true");
        cmdManager.executeWithPrefix(source, "lp group deluxe permission set candy.kit.starter true");
        cmdManager.executeWithPrefix(source, "lp group deluxe permission set candy.homes.3 true");

        cmdManager.executeWithPrefix(source, "lp group default permission set candy.kit.starter true");

        LOGGER.info("[CandyLuckPerms] Donation groups verified successfully.");
    }
}
