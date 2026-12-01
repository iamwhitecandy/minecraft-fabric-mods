package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.ZoneFlags;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class SpawnRuleHandler {

    public static void register() {
        // Prevent setting spawn point via bed sleep
        EntitySleepEvents.ALLOW_SETTING_SPAWN.register(SpawnRuleHandler::allowSettingSpawn);

        // Prevent lying in bed
        EntitySleepEvents.ALLOW_SLEEPING.register(SpawnRuleHandler::allowSleeping);

        // Prevent daytime bed clicking and respawn anchor interaction
        UseBlockCallback.EVENT.register(SpawnRuleHandler::onUseBlock);
    }

    public static boolean allowSettingSpawn(PlayerEntity player, BlockPos sleepingPos) {
        if (player == null || sleepingPos == null) {
            return true;
        }
        Vec3d pos = Vec3d.ofCenter(sleepingPos);
        return !ZoneManager.getInstance().isFlagFalse(player.getWorld(), pos, ZoneFlags.SET_SPAWN);
    }

    public static PlayerEntity.SleepFailureReason allowSleeping(PlayerEntity player, BlockPos sleepingPos) {
        if (player == null || sleepingPos == null) {
            return null;
        }
        Vec3d pos = Vec3d.ofCenter(sleepingPos);
        if (ZoneManager.getInstance().isFlagFalse(player.getWorld(), pos, ZoneFlags.SET_SPAWN)) {
            player.sendMessage(Text.literal("§c[CandyZones] Respawn point setting is disabled in this zone!"), true);
            return PlayerEntity.SleepFailureReason.OTHER_PROBLEM;
        }
        return null;
    }

    public static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) {
        if (world == null || world.isClient() || player == null || hitResult == null) {
            return ActionResult.PASS;
        }

        if (player.hasPermissionLevel(2) || player.getAbilities().creativeMode) {
            return ActionResult.PASS;
        }

        BlockPos pos = hitResult.getBlockPos();
        BlockState state = world.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof BedBlock || block instanceof RespawnAnchorBlock) {
            Vec3d posVec = Vec3d.ofCenter(pos);
            if (ZoneManager.getInstance().isFlagFalse(world, posVec, ZoneFlags.SET_SPAWN)) {
                player.sendMessage(Text.literal("§c[CandyZones] Respawn point setting is disabled in this zone!"), true);
                return ActionResult.FAIL;
            }
        }

        return ActionResult.PASS;
    }
}
