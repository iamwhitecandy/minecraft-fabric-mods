package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.ZoneFlags;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class BuildRuleHandler {

    public static void register() {
        UseBlockCallback.EVENT.register(BuildRuleHandler::onUseBlock);
        PlayerBlockBreakEvents.BEFORE.register(BuildRuleHandler::beforeBlockBreak);
    }

    /**
     * Intercepts block placement and bucket fluid pouring.
     */
    public static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) {
        if (world == null || world.isClient() || player == null || hitResult == null) {
            return ActionResult.PASS;
        }

        // Admins with OP permission level >= 2 and creative mode bypass construction restrictions
        if (player.hasPermissionLevel(2) || player.getAbilities().creativeMode) {
            return ActionResult.PASS;
        }

        ItemStack held = player.getStackInHand(hand);
        Item item = held.getItem();

        if (item instanceof BlockItem || item instanceof BucketItem) {
            BlockPos clickedPos = hitResult.getBlockPos();
            BlockPos placedPos = clickedPos.offset(hitResult.getSide());
            Vec3d clickedVec = Vec3d.ofCenter(clickedPos);
            Vec3d placedVec = Vec3d.ofCenter(placedPos);

            ZoneManager zoneManager = ZoneManager.getInstance();
            if (zoneManager.isFlagFalse(world, placedVec, ZoneFlags.BUILDING) ||
                zoneManager.isFlagFalse(world, clickedVec, ZoneFlags.BUILDING)) {
                player.sendMessage(Text.literal("§c[CandyZones] Building is disabled in this zone!"), true);
                return ActionResult.FAIL;
            }
        }

        return ActionResult.PASS;
    }

    /**
     * Intercepts block breaking to protect safezone terrain and structures.
     */
    public static boolean beforeBlockBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (world == null || world.isClient() || player == null || pos == null) {
            return true;
        }

        if (player.hasPermissionLevel(2) || player.getAbilities().creativeMode) {
            return true;
        }

        Vec3d blockVec = Vec3d.ofCenter(pos);
        if (ZoneManager.getInstance().isFlagFalse(world, blockVec, ZoneFlags.BUILDING)) {
            player.sendMessage(Text.literal("§c[CandyZones] Block modification is disabled in this zone!"), true);
            return false;
        }

        return true;
    }
}
