package com.adminlootspawner.block;

import com.adminlootspawner.AdminLootSpawnerMod;
import com.adminlootspawner.block.entity.LootSpawnerBlockEntity;
import com.adminlootspawner.network.OpenSpawnerScreenPayload;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.EntityShapeContext;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

public class LootSpawnerBlock extends BlockWithEntity {

    public static final MapCodec<LootSpawnerBlock> CODEC = createCodec(LootSpawnerBlock::new);

    public LootSpawnerBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        // Outline is ONLY visible to players in Creative Mode
        if (context instanceof EntityShapeContext entityContext && entityContext.getEntity() instanceof PlayerEntity player) {
            if (player.getAbilities().creativeMode) {
                return VoxelShapes.fullCube();
            }
        }
        return VoxelShapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return VoxelShapes.empty();
    }

    @Override
    public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof LootSpawnerBlockEntity spawnerBe) {
            return spawnerBe.createPickedStack();
        }
        return super.getPickStack(world, pos, state);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient() && world.getBlockEntity(pos) instanceof LootSpawnerBlockEntity spawnerBe) {
            NbtComponent customData = itemStack.get(DataComponentTypes.CUSTOM_DATA);
            if (customData != null && customData.contains("ProfileId")) {
                String profileId = customData.copyNbt().getString("ProfileId");
                spawnerBe.setProfileId(profileId);
                spawnerBe.markDirty();
            }
        }
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        // Interaction strictly limited to Creative Mode
        if (player.getAbilities().creativeMode) {
            openGui(world, pos, player);
            return ItemActionResult.SUCCESS;
        }
        return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // Interaction strictly limited to Creative Mode
        if (player.getAbilities().creativeMode) {
            openGui(world, pos, player);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    public static void openGui(World world, BlockPos pos, PlayerEntity player) {
        if (!world.isClient() && player.getAbilities().creativeMode && player instanceof ServerPlayerEntity serverPlayer) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof LootSpawnerBlockEntity spawnerBe) {
                ServerPlayNetworking.send(serverPlayer, new OpenSpawnerScreenPayload(
                        pos,
                        spawnerBe.getProfileId(),
                        spawnerBe.getLastSpawnWorldTime()
                ));
            }
        }
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new LootSpawnerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return validateTicker(type, AdminLootSpawnerMod.LOOT_SPAWNER_BLOCK_ENTITY, LootSpawnerBlockEntity::tick);
    }
}
