package com.servercandy.flashlight.light;

import com.servercandy.flashlight.item.FlashlightItem;
import com.servercandy.flashlight.item.NvgItem;
import com.servercandy.flashlight.item.TacticalDeviceItem;
import com.servercandy.flashlight.network.SyncTacticalStatePayload;
import com.servercandy.flashlight.slot.TacticalPlayerAccess;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FlashlightManager {
    private static final Map<UUID, Set<BlockPos>> ACTIVE_LIGHTS = new ConcurrentHashMap<>();

    public static void tickPlayer(ServerPlayerEntity player) {
        if (!(player instanceof TacticalPlayerAccess access)) return;

        ItemStack equipped = access.candyFlashlight$getTacticalInventory().getStack(0);
        boolean isActive = access.candyFlashlight$isTacticalActive();

        if (equipped.isEmpty() || !(equipped.getItem() instanceof TacticalDeviceItem)) {
            if (isActive) {
                clearPlayer(player);
            }
            return;
        }

        if (!isActive) {
            clearPlayer(player);
            return;
        }

        int charge = TacticalDeviceItem.getCharge(equipped);
        if (charge <= 0) {
            TacticalDeviceItem.setDeviceActive(equipped, false);
            clearPlayer(player);
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.8f, 0.6f);
            player.sendMessage(Text.translatable("message.candy_flashlight.battery_depleted"), true);
            return;
        }

        charge--;
        TacticalDeviceItem.setCharge(equipped, charge);

        if (player.age % 20 == 0) {
            syncClient(player, true, charge, equipped.getItem() instanceof NvgItem);
        }

        if (equipped.getItem() instanceof FlashlightItem) {
            updateFlashlightBeam(player);
        } else if (equipped.getItem() instanceof NvgItem) {
            clearLightBlocks(player);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 220, 0, true, false, false));
        }
    }

    private static void updateFlashlightBeam(ServerPlayerEntity player) {
        ServerWorld world = (ServerWorld) player.getWorld();
        Vec3d eyePos = player.getEyePos();
        Vec3d lookVec = player.getRotationVector();

        HitResult hit = world.raycast(new RaycastContext(
                eyePos,
                eyePos.add(lookVec.multiply(22.0)),
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                player
        ));

        double hitDist = 22.0;
        if (hit.getType() != HitResult.Type.MISS) {
            hitDist = eyePos.distanceTo(hit.getPos());
        }

        Set<BlockPos> newPositions = new HashSet<>();

        BlockPos nearPos = BlockPos.ofFloored(eyePos.add(lookVec.multiply(0.8)));
        if (isLightable(world, nearPos)) newPositions.add(nearPos);

        if (hitDist > 5.0) {
            BlockPos midPos = BlockPos.ofFloored(eyePos.add(lookVec.multiply(4.0)));
            if (isLightable(world, midPos)) newPositions.add(midPos);
        }

        if (hitDist > 12.0) {
            BlockPos farPos = BlockPos.ofFloored(eyePos.add(lookVec.multiply(10.0)));
            if (isLightable(world, farPos)) newPositions.add(farPos);
        }

        if (hit.getType() != HitResult.Type.MISS) {
            Vec3d surfacePoint = hit.getPos().subtract(lookVec.multiply(0.5));
            BlockPos surfPos = BlockPos.ofFloored(surfacePoint);
            if (isLightable(world, surfPos)) newPositions.add(surfPos);
        }

        Set<BlockPos> oldPositions = ACTIVE_LIGHTS.getOrDefault(player.getUuid(), Collections.emptySet());
        for (BlockPos oldPos : oldPositions) {
            if (!newPositions.contains(oldPos)) {
                if (world.getBlockState(oldPos).isOf(Blocks.LIGHT)) {
                    world.removeBlock(oldPos, false);
                }
            }
        }

        for (BlockPos pos : newPositions) {
            if (world.getBlockState(pos).isAir()) {
                world.setBlockState(pos, Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 15), Block.NOTIFY_LISTENERS);
            }
        }

        ACTIVE_LIGHTS.put(player.getUuid(), newPositions);
    }

    private static boolean isLightable(ServerWorld world, BlockPos pos) {
        if (!world.isInBuildLimit(pos)) return false;
        var state = world.getBlockState(pos);
        return state.isAir() || state.isOf(Blocks.LIGHT);
    }

    public static void clearPlayer(ServerPlayerEntity player) {
        clearLightBlocks(player);
        if (player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
            player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
        if (player instanceof TacticalPlayerAccess access) {
            access.candyFlashlight$setTacticalActive(false);
            ItemStack equipped = access.candyFlashlight$getTacticalInventory().getStack(0);
            if (!equipped.isEmpty() && equipped.getItem() instanceof TacticalDeviceItem) {
                TacticalDeviceItem.setDeviceActive(equipped, false);
            }
        }
        syncClient(player, false, 0, false);
    }

    public static void clearLightBlocks(ServerPlayerEntity player) {
        Set<BlockPos> oldPositions = ACTIVE_LIGHTS.remove(player.getUuid());
        if (oldPositions != null && !oldPositions.isEmpty()) {
            ServerWorld world = (ServerWorld) player.getWorld();
            for (BlockPos pos : oldPositions) {
                if (world.isInBuildLimit(pos) && world.getBlockState(pos).isOf(Blocks.LIGHT)) {
                    world.removeBlock(pos, false);
                }
            }
        }
    }

    public static void clearAll() {
        ACTIVE_LIGHTS.clear();
    }

    public static void syncClient(ServerPlayerEntity player, boolean active, int charge, boolean isNvg) {
        ServerPlayNetworking.send(player, new SyncTacticalStatePayload(active, charge, isNvg));
    }
}
