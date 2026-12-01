package com.vicinity.looting;

import com.vicinity.looting.network.PickupVicinityItemPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VicinityLootingMod implements ModInitializer {
    public static final String MOD_ID = "vicinity_looting";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final double MAX_DISTANCE_SQUARED = 36.0; // 6 blocks max reach distance

    public static boolean hasLineOfSight(PlayerEntity player, ItemEntity itemEntity) {
        if (player == null || itemEntity == null || player.getWorld() == null) {
            return false;
        }

        Vec3d eyePos = player.getEyePos();
        Vec3d targetPos = new Vec3d(itemEntity.getX(), itemEntity.getY() + itemEntity.getHeight() + 0.15, itemEntity.getZ());

        BlockHitResult hitResult = player.getWorld().raycast(new RaycastContext(
                eyePos,
                targetPos,
                RaycastContext.ShapeType.VISUAL,
                RaycastContext.FluidHandling.NONE,
                player
        ));

        if (hitResult.getType() == HitResult.Type.MISS) {
            return true;
        }

        BlockPos hitBlock = hitResult.getBlockPos();
        BlockPos itemBlock = itemEntity.getBlockPos();
        return hitBlock.equals(itemBlock) || hitBlock.equals(itemBlock.down());
    }

    public static ItemStack cleanItemTags(ItemStack stack) {
        if (!stack.isEmpty()) {
            NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (customData != null && customData.contains("AdminLootSpawner")) {
                NbtCompound nbt = customData.copyNbt();
                nbt.remove("AdminLootSpawner");
                nbt.remove("SpawnerPos");
                nbt.remove("ProfileId");
                if (nbt.isEmpty()) {
                    stack.remove(DataComponentTypes.CUSTOM_DATA);
                } else {
                    stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
                }
            }
        }
        return stack;
    }

    private static void syncCursorStack(ServerPlayerEntity player) {
        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        player.playerScreenHandler.setCursorStack(cursor.copy());
        player.currentScreenHandler.setCursorStack(cursor.copy());

        player.networkHandler.sendPacket(new ScreenHandlerSlotUpdateS2CPacket(
                ScreenHandlerSlotUpdateS2CPacket.UPDATE_CURSOR_SYNC_ID,
                player.currentScreenHandler.nextRevision(),
                ScreenHandlerSlotUpdateS2CPacket.UPDATE_CURSOR_SYNC_ID,
                cursor
        ));

        player.currentScreenHandler.sendContentUpdates();
    }

    @Override
    public void onInitialize() {
        LOGGER.info("[Vicinity Looting] Initializing common mod components...");

        PayloadTypeRegistry.playC2S().register(PickupVicinityItemPayload.ID, PickupVicinityItemPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PickupVicinityItemPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            int entityId = payload.entityId();
            boolean isShiftClick = payload.shiftClick();
            boolean isRightClick = payload.rightClick();

            context.server().execute(() -> {
                if (player == null || player.isRemoved() || player.isSpectator()) {
                    return;
                }

                Entity targetEntity = player.getWorld().getEntityById(entityId);
                if (!(targetEntity instanceof ItemEntity itemEntity) || itemEntity.isRemoved()) {
                    return;
                }

                if (player.squaredDistanceTo(itemEntity) > MAX_DISTANCE_SQUARED) {
                    return;
                }

                if (!hasLineOfSight(player, itemEntity)) {
                    return;
                }

                ItemStack entityStack = cleanItemTags(itemEntity.getStack());
                if (entityStack.isEmpty()) {
                    itemEntity.discard();
                    return;
                }

                if (isShiftClick) {
                    // Shift + Click: Quick-move directly into inventory
                    int originalCount = entityStack.getCount();
                    ItemStack stackToInsert = entityStack.copy();

                    boolean inserted = player.getInventory().insertStack(stackToInsert);
                    int insertedCount = originalCount - stackToInsert.getCount();

                    if (insertedCount > 0) {
                        player.sendPickup(itemEntity, insertedCount);

                        if (stackToInsert.isEmpty()) {
                            itemEntity.discard();
                        } else {
                            itemEntity.setStack(stackToInsert);
                        }
                        player.playerScreenHandler.sendContentUpdates();
                        player.currentScreenHandler.sendContentUpdates();
                    }
                } else if (isRightClick) {
                    ItemStack cursorStack = player.currentScreenHandler.getCursorStack();

                    if (cursorStack.isEmpty()) {
                        int takeCount = (entityStack.getCount() + 1) / 2;
                        ItemStack newCursor = entityStack.copy();
                        newCursor.setCount(takeCount);
                        player.currentScreenHandler.setCursorStack(newCursor);
                        player.sendPickup(itemEntity, takeCount);

                        if (entityStack.getCount() <= takeCount) {
                            itemEntity.discard();
                        } else {
                            entityStack.decrement(takeCount);
                            itemEntity.setStack(entityStack);
                        }
                        syncCursorStack(player);
                    } else if (ItemStack.areItemsAndComponentsEqual(cursorStack, entityStack)) {
                        if (cursorStack.getCount() < cursorStack.getMaxCount()) {
                            cursorStack.increment(1);
                            player.currentScreenHandler.setCursorStack(cursorStack);
                            player.sendPickup(itemEntity, 1);

                            if (entityStack.getCount() <= 1) {
                                itemEntity.discard();
                            } else {
                                entityStack.decrement(1);
                                itemEntity.setStack(entityStack);
                            }
                            syncCursorStack(player);
                        }
                    }
                } else {
                    ItemStack cursorStack = player.currentScreenHandler.getCursorStack();

                    if (cursorStack.isEmpty()) {
                        player.currentScreenHandler.setCursorStack(entityStack.copy());
                        player.sendPickup(itemEntity, entityStack.getCount());
                        itemEntity.discard();
                        syncCursorStack(player);
                    } else if (ItemStack.areItemsAndComponentsEqual(cursorStack, entityStack)) {
                        int maxCount = cursorStack.getMaxCount();
                        int spaceInCursor = maxCount - cursorStack.getCount();

                        if (spaceInCursor > 0) {
                            int transferCount = Math.min(spaceInCursor, entityStack.getCount());
                            cursorStack.increment(transferCount);
                            player.currentScreenHandler.setCursorStack(cursorStack);
                            player.sendPickup(itemEntity, transferCount);

                            if (entityStack.getCount() <= transferCount) {
                                itemEntity.discard();
                            } else {
                                entityStack.decrement(transferCount);
                                itemEntity.setStack(entityStack);
                            }
                            syncCursorStack(player);
                        }
                    }
                }
            });
        });
    }
}
