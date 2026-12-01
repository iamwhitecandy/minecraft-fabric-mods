package com.servercandy.coins.util;

import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

import java.util.List;

public class NpcCheckHelper {
    public static final double DEFAULT_NPC_RADIUS = 6.0;

    public static boolean isNearNpc(ServerPlayerEntity player, double radius) {
        if (player.isCreative()) {
            return true;
        }

        Box box = Box.of(player.getPos(), radius * 2, radius * 2, radius * 2);
        List<Entity> nearby = player.getServerWorld().getOtherEntities(player, box, entity -> {
            Identifier id = Registries.ENTITY_TYPE.getId(entity.getType());
            if (id != null && "easy_npc".equalsIgnoreCase(id.getNamespace())) {
                return true;
            }
            return entity.getCommandTags().contains("trader") || entity.getCommandTags().contains("npc");
        });

        return !nearby.isEmpty();
    }
}