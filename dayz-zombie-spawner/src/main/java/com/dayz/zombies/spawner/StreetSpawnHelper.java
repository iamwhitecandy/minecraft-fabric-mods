package com.dayz.zombies.spawner;

import com.dayz.zombies.config.DayZZombiesConfig;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.Random;

public class StreetSpawnHelper {

    private static final Random RANDOM = new Random();

    public static BlockPos findStreetSpawnPos(ServerWorld world, BlockPos spawnerPos, DayZZombiesConfig config, List<PlayerEntity> players) {
        int sx = spawnerPos.getX();
        int sy = spawnerPos.getY();
        int sz = spawnerPos.getZ();

        double minR = config.minSpawnRadius;
        double maxR = config.maxSpawnRadius;
        int maxElevDiff = config.maxElevationDifference;

        BlockPos bestFallback = null;

        for (int attempt = 0; attempt < 60; attempt++) {
            double angle = RANDOM.nextDouble() * 2.0 * Math.PI;
            double dist = minR + RANDOM.nextDouble() * (maxR - minR);

            int cx = sx + (int) Math.round(dist * Math.cos(angle));
            int cz = sz + (int) Math.round(dist * Math.sin(angle));

            int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, cx, cz);

            BlockPos groundPos = new BlockPos(cx, topY - 1, cz);
            BlockPos spawnPos = new BlockPos(cx, topY, cz);

            if (!world.isSkyVisible(spawnPos)) {
                continue;
            }

            int deltaY = topY - sy;
            if (deltaY < -3 || deltaY > maxElevDiff) {
                continue;
            }

            BlockState groundState = world.getBlockState(groundPos);
            if (!groundState.isSolid() || !groundState.isOpaque()) {
                continue;
            }
            if (!groundState.isSideSolidFullSquare(world, groundPos, Direction.UP)) {
                continue;
            }

            FluidState groundFluid = world.getFluidState(groundPos);
            FluidState spawnFluid = world.getFluidState(spawnPos);
            if (!groundFluid.isEmpty() || !spawnFluid.isEmpty()) {
                continue;
            }

            Block groundBlock = groundState.getBlock();
            if (groundBlock instanceof LeavesBlock || groundBlock instanceof FenceBlock
                    || groundBlock instanceof WallBlock || groundBlock instanceof PaneBlock
                    || groundBlock instanceof TrapdoorBlock || groundBlock instanceof CampfireBlock
                    || groundBlock instanceof CactusBlock || groundBlock instanceof PowderSnowBlock
                    || groundBlock instanceof BambooBlock || groundBlock instanceof BedBlock) {
                continue;
            }

            BlockState feet = world.getBlockState(spawnPos);
            BlockState head = world.getBlockState(spawnPos.up(1));
            BlockState above = world.getBlockState(spawnPos.up(2));

            if (!feet.getCollisionShape(world, spawnPos).isEmpty()) continue;
            if (!head.getCollisionShape(world, spawnPos.up(1)).isEmpty()) continue;
            if (!above.getCollisionShape(world, spawnPos.up(2)).isEmpty()) continue;

            int walkableExits = 0;
            for (Direction dir : Direction.Type.HORIZONTAL) {
                BlockPos adjGround = groundPos.offset(dir);
                int adjTopY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, adjGround.getX(), adjGround.getZ());
                if (Math.abs(adjTopY - topY) <= 1) {
                    BlockPos adjFeet = new BlockPos(adjGround.getX(), adjTopY, adjGround.getZ());
                    if (world.getBlockState(adjFeet).getCollisionShape(world, adjFeet).isEmpty()
                            && world.getBlockState(adjFeet.up()).getCollisionShape(world, adjFeet.up()).isEmpty()) {
                        walkableExits++;
                    }
                }
            }

            if (walkableExits < 2) {
                continue;
            }

            Vec3d spawnCenter = Vec3d.ofCenter(spawnPos);

            // Never spawn close to any player (especially directly behind their back)!
            if (players != null && !players.isEmpty()) {
                double minPlayerDistSq = config.minPlayerDistance * config.minPlayerDistance;
                boolean tooClose = false;
                for (PlayerEntity player : players) {
                    if (player.squaredDistanceTo(spawnCenter) < minPlayerDistSq) {
                        tooClose = true;
                        break;
                    }
                }
                if (tooClose) {
                    continue;
                }
            }

            if (players != null && !players.isEmpty()) {
                if (!isVisibleToAnyPlayer(world, spawnPos, players)) {
                    return spawnPos;
                } else {
                    if (bestFallback == null) {
                        bestFallback = spawnPos;
                    }
                    continue;
                }
            } else {
                return spawnPos;
            }
        }

        // If no strictly hidden position was found, use fallback only if outside player safety radius
        if (bestFallback != null && players != null && !players.isEmpty()) {
            PlayerEntity nearest = world.getClosestPlayer(bestFallback.getX() + 0.5, bestFallback.getY() + 0.5, bestFallback.getZ() + 0.5, 50.0, false);
            if (nearest != null && nearest.squaredDistanceTo(bestFallback.getX() + 0.5, bestFallback.getY() + 0.5, bestFallback.getZ() + 0.5) >= config.minPlayerDistance * config.minPlayerDistance) {
                return bestFallback;
            }
        }

        return null;
    }

    public static boolean isVisibleToAnyPlayer(ServerWorld world, BlockPos spawnPos, List<PlayerEntity> players) {
        Vec3d spawnCenter = Vec3d.ofCenter(spawnPos);
        for (PlayerEntity player : players) {
            if (isVisibleToPlayer(world, spawnCenter, player)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isVisibleToPlayer(ServerWorld world, Vec3d spawnCenter, PlayerEntity player) {
        Vec3d eyePos = player.getEyePos();
        Vec3d toSpawn = spawnCenter.subtract(eyePos);
        double distSq = toSpawn.lengthSquared();

        // Far distance - player cannot distinguish spawn pop-in (> 48 blocks)
        if (distSq > 48.0 * 48.0) {
            return false;
        }

        Vec3d targetTorso = spawnCenter.add(0, 0.5, 0);
        BlockHitResult hit = world.raycast(new RaycastContext(
                eyePos,
                targetTorso,
                RaycastContext.ShapeType.VISUAL,
                RaycastContext.FluidHandling.NONE,
                player
        ));

        if (hit.getType() == HitResult.Type.BLOCK) {
            return false;
        }

        Vec3d lookVec = player.getRotationVector().normalize();
        Vec3d dirToSpawn = toSpawn.normalize();
        double dot = lookVec.dotProduct(dirToSpawn);

        if (dot > -0.15) {
            return true;
        }

        // If behind player's back on an open street: DO NOT allow materializing out of thin air!
        // Only allow open-air spawns if far away (> 28 blocks), never directly behind the back!
        if (distSq < 28.0 * 28.0) {
            return true; // Treat as visible/forbidden to prevent open-air materializing behind back!
        }

        return false;
    }
}
