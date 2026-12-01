package com.servercandy.dayzlogout.server;

import com.servercandy.dayzlogout.config.ModConfig;
import com.servercandy.dayzlogout.network.SafeExitSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SafeExitManager {
    private static final SafeExitManager INSTANCE = new SafeExitManager();

    public static class Session {
        public final UUID playerUuid;
        public final Vec3d startPos;
        public int remainingTicks;
        public final int maxTicks;

        public Session(UUID playerUuid, Vec3d startPos, int ticks) {
            this.playerUuid = playerUuid;
            this.startPos = startPos;
            this.remainingTicks = ticks;
            this.maxTicks = ticks;
        }
    }

    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Set<UUID> cleanLogouts = Collections.synchronizedSet(new HashSet<>());

    public static SafeExitManager getInstance() {
        return INSTANCE;
    }

    public void startSafeExit(ServerPlayerEntity player) {
        int seconds = ModConfig.get().safeExitSeconds;
        int ticks = seconds * 20;
        Session session = new Session(player.getUuid(), player.getPos(), ticks);
        sessions.put(player.getUuid(), session);

        ServerPlayNetworking.send(player, new SafeExitSyncPayload(ticks, ticks, false, true));
    }

    public void cancelSafeExit(ServerPlayerEntity player, String reason) {
        Session session = sessions.remove(player.getUuid());
        if (session != null) {
            ServerPlayNetworking.send(player, new SafeExitSyncPayload(0, session.maxTicks, false, false));
            if (reason != null && !reason.isEmpty()) {
                player.sendMessage(Text.literal(reason), false);
            }
        }
    }

    public boolean isInSafeExit(ServerPlayerEntity player) {
        return sessions.containsKey(player.getUuid());
    }

    public void onPlayerDamaged(ServerPlayerEntity player) {
        Session session = sessions.get(player.getUuid());
        if (session != null) {
            if (ModConfig.get().resetTimerOnDamage) {
                session.remainingTicks = session.maxTicks;
            }
            ServerPlayNetworking.send(player, new SafeExitSyncPayload(session.remainingTicks, session.maxTicks, true, true));
        }
    }

    public void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Session>> it = sessions.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Session> entry = it.next();
            Session session = entry.getValue();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(session.playerUuid);

            if (player == null || player.isRemoved() || player.isDead()) {
                it.remove();
                continue;
            }

            if (ModConfig.get().cancelSafeExitOnMovement) {
                if (player.getPos().squaredDistanceTo(session.startPos) > 0.3) {
                    cancelSafeExit(player, "Р’С‹ СЃРґРІРёРЅСѓР»РёСЃСЊ СЃ РјРµСЃС‚Р°! Р‘РµР·РѕРїР°СЃРЅС‹Р№ РІС‹С…РѕРґ РѕС‚РјРµРЅС‘РЅ.");
                    it.remove();
                    continue;
                }
            }

            session.remainingTicks--;

            if (session.remainingTicks % 10 == 0 && session.remainingTicks > 0) {
                ServerPlayNetworking.send(player, new SafeExitSyncPayload(session.remainingTicks, session.maxTicks, false, true));
            }

            if (session.remainingTicks <= 0) {
                it.remove();
                cleanLogouts.add(session.playerUuid);
                player.networkHandler.disconnect(Text.translatable("dayzlogout.disconnect.safe_success"));
            }
        }
    }

    public boolean isCleanLogout(UUID uuid) {
        return cleanLogouts.remove(uuid);
    }
}
