package com.servercandy.zones.notification;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ZoneNotificationHandler {

    private static final Map<UUID, String> playerCurrentZone = new ConcurrentHashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ZoneNotificationHandler::onServerTick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (handler.getPlayer() != null) {
                playerCurrentZone.remove(handler.getPlayer().getUuid());
            }
        });
    }

    public static void onServerTick(MinecraftServer server) {
        if (server == null || server.getPlayerManager() == null) {
            return;
        }

        ZoneManager zoneManager = ZoneManager.getInstance();

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player == null || player.isDisconnected()) {
                continue;
            }

            World world = player.getWorld();
            Vec3d pos = player.getPos();
            Zone currentZone = zoneManager.getHighestPriorityZone(world, pos);
            String currentZoneId = (currentZone != null && currentZone.isEnabled()) ? currentZone.getId() : null;

            UUID uuid = player.getUuid();
            String previousZoneId = playerCurrentZone.get(uuid);

            if (!Objects.equals(currentZoneId, previousZoneId)) {

                if (previousZoneId != null) {
                    Zone prevZone = zoneManager.getZoneById(previousZoneId);
                    if (prevZone != null) {
                        sendExitNotification(player, prevZone);
                    }
                }

                if (currentZoneId != null && currentZone != null) {
                    sendEnterNotification(player, currentZone);
                }

                if (currentZoneId == null) {
                    playerCurrentZone.remove(uuid);
                } else {
                    playerCurrentZone.put(uuid, currentZoneId);
                }
            }
        }
    }

    private static void sendEnterNotification(ServerPlayerEntity player, Zone zone) {
        String actionbar = zone.getEnterActionBar();
        if (actionbar != null && !actionbar.isEmpty()) {
            player.sendMessage(Text.literal(actionbar), true);
        }

        String title = zone.getEnterTitle();
        String subtitle = zone.getEnterSubtitle();
        if ((title != null && !title.isEmpty()) || (subtitle != null && !subtitle.isEmpty())) {
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 40, 10));
            if (title != null && !title.isEmpty()) {
                player.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(title)));
            }
            if (subtitle != null && !subtitle.isEmpty()) {
                player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(subtitle)));
            }
        }
    }

    private static void sendExitNotification(ServerPlayerEntity player, Zone zone) {
        String actionbar = zone.getExitActionBar();
        if (actionbar != null && !actionbar.isEmpty()) {
            player.sendMessage(Text.literal(actionbar), true);
        }

        String title = zone.getExitTitle();
        String subtitle = zone.getExitSubtitle();
        if ((title != null && !title.isEmpty()) || (subtitle != null && !subtitle.isEmpty())) {
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 40, 10));
            if (title != null && !title.isEmpty()) {
                player.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(title)));
            }
            if (subtitle != null && !subtitle.isEmpty()) {
                player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(subtitle)));
            }
        }
    }

    public static void clearTracking() {
        playerCurrentZone.clear();
    }

    public static String getTrackedZoneId(UUID uuid) {
        return playerCurrentZone.get(uuid);
    }
}
