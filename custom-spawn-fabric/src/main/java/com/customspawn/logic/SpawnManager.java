package com.customspawn.logic;

import com.customspawn.config.ConfigManager;
import com.customspawn.config.ModConfig;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Random;

public class SpawnManager {
    public static final Logger LOGGER = LoggerFactory.getLogger("CustomSpawnManager");
    private static final Random RANDOM = new Random();

    public static class SpawnResult {
        public final ServerWorld world;
        public final Vec3d pos;
        public final float yaw;
        public final float pitch;

        public SpawnResult(ServerWorld world, Vec3d pos, float yaw, float pitch) {
            this.world = world;
            this.pos = pos;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    public static SpawnResult calculateSpawnLocation(MinecraftServer server) {
        ModConfig config = ConfigManager.getConfig();
        if (!config.enabled) {
            return null;
        }

        List<ModConfig.SpawnPoint> activePoints = config.spawnPoints.stream()
                .filter(p -> p.enabled)
                .toList();

        if (activePoints.isEmpty()) {
            return null;
        }

        ModConfig.SpawnPoint point = activePoints.get(RANDOM.nextInt(activePoints.size()));

        Identifier dimId = Identifier.tryParse(point.dimension);
        if (dimId == null) {
            dimId = Identifier.of("minecraft", "overworld");
        }
        RegistryKey<World> worldKey = RegistryKey.of(RegistryKeys.WORLD, dimId);
        ServerWorld world = server.getWorld(worldKey);
        if (world == null) {
            world = server.getOverworld();
        }

        double targetX = point.x;
        double targetZ = point.z;

        if (point.radius > 0) {
            double angle = RANDOM.nextDouble() * 2 * Math.PI;
            double dist = Math.sqrt(RANDOM.nextDouble()) * point.radius;
            targetX += dist * Math.cos(angle);
            targetZ += dist * Math.sin(angle);
        }

        targetX = Math.floor(targetX) + 0.5;
        targetZ = Math.floor(targetZ) + 0.5;

        int chunkX = ((int) Math.floor(targetX)) >> 4;
        int chunkZ = ((int) Math.floor(targetZ)) >> 4;
        world.getChunk(chunkX, chunkZ);

        double targetY = point.y;
        if (config.safeSpawnCheck) {
            targetY = findSafeY(world, targetX, targetZ, (int) Math.round(point.y));
        }

        Vec3d finalPos = new Vec3d(targetX, targetY, targetZ);
        return new SpawnResult(world, finalPos, point.yaw, point.pitch);
    }

    public static TeleportTarget getCustomRespawnTarget(ServerPlayerEntity player, TeleportTarget.PostDimensionTransition transition) {
        SpawnResult result = calculateSpawnLocation(player.getServer());
        if (result == null) {
            return null;
        }
        return new TeleportTarget(result.world, result.pos, Vec3d.ZERO, result.yaw, result.pitch, false, transition);
    }

    public static boolean teleportToCustomSpawn(ServerPlayerEntity player) {
        SpawnResult result = calculateSpawnLocation(player.getServer());
        if (result == null) {
            return false;
        }

        player.teleport(result.world, result.pos.x, result.pos.y, result.pos.z, result.yaw, result.pitch);
        LOGGER.info("Teleported player {} to custom spawn at ({}, {}, {}) in {}",
                player.getName().getString(),
                String.format("%.1f", result.pos.x),
                String.format("%.1f", result.pos.y),
                String.format("%.1f", result.pos.z),
                result.world.getRegistryKey().getValue());
        return true;
    }

    private static double findSafeY(ServerWorld world, double x, double z, int centerConfigY) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);

        int minSearchY = Math.max(world.getBottomY() + 1, centerConfigY - 12);
        int maxSearchY = Math.min(world.getTopY() - 2, centerConfigY + 12);

        for (int y = maxSearchY; y >= minSearchY; y--) {
            if (isSafePosition(world, blockX, y, blockZ)) {
                return y;
            }
        }

        int surfaceY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
        for (int y = surfaceY; y >= world.getBottomY() + 1; y--) {
            if (isSafePosition(world, blockX, y, blockZ)) {
                return y;
            }
        }

        return centerConfigY;
    }

    private static boolean isSafePosition(ServerWorld world, int x, int y, int z) {
        BlockPos floorPos = new BlockPos(x, y - 1, z);
        BlockPos feetPos = new BlockPos(x, y, z);
        BlockPos headPos = new BlockPos(x, y + 1, z);

        BlockState floorState = world.getBlockState(floorPos);
        BlockState feetState = world.getBlockState(feetPos);
        BlockState headState = world.getBlockState(headPos);

        if (floorState.isAir() || !floorState.getFluidState().isEmpty()) {
            return false;
        }

        if (floorState.isOf(Blocks.LAVA) || floorState.isOf(Blocks.FIRE) ||
            floorState.isOf(Blocks.SOUL_FIRE) || floorState.isOf(Blocks.MAGMA_BLOCK) ||
            floorState.isOf(Blocks.CACTUS) || floorState.isOf(Blocks.SWEET_BERRY_BUSH) ||
            floorState.isOf(Blocks.WITHER_ROSE) || floorState.isOf(Blocks.CAMPFIRE) ||
            floorState.isOf(Blocks.SOUL_CAMPFIRE)) {
            return false;
        }

        if (floorState.getCollisionShape(world, floorPos).isEmpty()) {
            return false;
        }

        if (!feetState.getCollisionShape(world, feetPos).isEmpty() || !feetState.getFluidState().isEmpty()) {
            return false;
        }
        if (feetState.isOf(Blocks.FIRE) || feetState.isOf(Blocks.SOUL_FIRE) ||
            feetState.isOf(Blocks.LAVA) || feetState.isOf(Blocks.SWEET_BERRY_BUSH)) {
            return false;
        }

        if (!headState.getCollisionShape(world, headPos).isEmpty() || !headState.getFluidState().isEmpty()) {
            return false;
        }
        if (headState.isOf(Blocks.FIRE) || headState.isOf(Blocks.SOUL_FIRE) || headState.isOf(Blocks.LAVA)) {
            return false;
        }

        return true;
    }
}
