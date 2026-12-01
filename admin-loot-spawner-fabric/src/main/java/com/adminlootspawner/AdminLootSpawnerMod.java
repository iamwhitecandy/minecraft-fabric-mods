package com.adminlootspawner;

import com.adminlootspawner.block.LootSpawnerBlock;
import com.adminlootspawner.block.entity.LootSpawnerBlockEntity;
import com.adminlootspawner.data.LootProfile;
import com.adminlootspawner.data.LootProfileManager;
import com.adminlootspawner.network.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;

public class AdminLootSpawnerMod implements ModInitializer {

    public static final String MOD_ID = "adminlootspawner";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final Gson GSON = new GsonBuilder().create();

    public static final Block LOOT_SPAWNER_BLOCK = new LootSpawnerBlock(
            AbstractBlock.Settings.create()
                    .noCollision()
                    .nonOpaque()
                    .strength(-1.0F, 3600000.8F)
                    .dropsNothing()
    );

    public static final Item LOOT_SPAWNER_ITEM = new BlockItem(LOOT_SPAWNER_BLOCK, new Item.Settings());

    public static final BlockEntityType<LootSpawnerBlockEntity> LOOT_SPAWNER_BLOCK_ENTITY = BlockEntityType.Builder.create(
            LootSpawnerBlockEntity::new,
            LOOT_SPAWNER_BLOCK
    ).build(null);

    @Override
    public void onInitialize() {
        LootProfileManager.init();

        Identifier blockId = Identifier.of(MOD_ID, "loot_spawner");
        Registry.register(Registries.BLOCK, blockId, LOOT_SPAWNER_BLOCK);
        Registry.register(Registries.ITEM, blockId, LOOT_SPAWNER_ITEM);
        Registry.register(Registries.BLOCK_ENTITY_TYPE, blockId, LOOT_SPAWNER_BLOCK_ENTITY);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(entries -> {
            entries.add(LOOT_SPAWNER_ITEM);
        });

        PayloadTypeRegistry.playS2C().register(SyncProfilesPayload.ID, SyncProfilesPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenSpawnerScreenPayload.ID, OpenSpawnerScreenPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SetSpawnerProfilePayload.ID, SetSpawnerProfilePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SaveProfilePayload.ID, SaveProfilePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(DeleteProfilePayload.ID, DeleteProfilePayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            String json = GSON.toJson(new ArrayList<>(LootProfileManager.getProfiles().values()));
            ServerPlayNetworking.send(handler.getPlayer(), new SyncProfilesPayload(json));
        });

        ServerPlayNetworking.registerGlobalReceiver(SetSpawnerProfilePayload.ID, (payload, context) -> {
            var player = context.player();
            if (!player.getAbilities().creativeMode) return;

            var server = context.server();
            server.execute(() -> {
                var world = player.getServerWorld();
                if (world.getBlockEntity(payload.pos()) instanceof LootSpawnerBlockEntity be) {
                    be.setProfileId(payload.profileId());

                    if (payload.action() == 1) { // Force spawn
                        LootProfile profile = LootProfileManager.getProfile(payload.profileId());
                        be.spawnLoot(world, profile);
                        be.setLastSpawnWorldTime(world.getTime());
                        player.sendMessage(Text.literal("Лут успешно заспавнен!").formatted(Formatting.GREEN), true);
                    } else if (payload.action() == 2) { // Clear
                        be.clearSpawnedLoot(world);
                        player.sendMessage(Text.literal("Текущий лут очищен!").formatted(Formatting.YELLOW), true);
                    } else if (payload.action() == 3) { // Give item to hand
                        ItemStack item = be.createPickedStack();
                        player.getInventory().offerOrDrop(item);
                        player.sendMessage(Text.literal("Блок спавнера добавлен в инвентарь!").formatted(Formatting.AQUA), true);
                    } else {
                        player.sendMessage(Text.literal("Профиль спавнера обновлен!").formatted(Formatting.GREEN), true);
                    }
                    be.markDirty();
                    world.updateListeners(payload.pos(), be.getCachedState(), be.getCachedState(), 3);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(SaveProfilePayload.ID, (payload, context) -> {
            var player = context.player();
            if (!player.getAbilities().creativeMode) return;

            var server = context.server();
            server.execute(() -> {
                try {
                    LootProfile profile = GSON.fromJson(payload.profileJson(), LootProfile.class);
                    if (profile != null && profile.getId() != null) {
                        LootProfileManager.addOrUpdateProfile(profile);
                        String json = GSON.toJson(new ArrayList<>(LootProfileManager.getProfiles().values()));
                        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                            ServerPlayNetworking.send(p, new SyncProfilesPayload(json));
                        }
                        player.sendMessage(Text.literal("Профиль '" + profile.getDisplayName() + "' успешно сохранен!").formatted(Formatting.GREEN), false);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(DeleteProfilePayload.ID, (payload, context) -> {
            var player = context.player();
            if (!player.getAbilities().creativeMode) return;

            var server = context.server();
            server.execute(() -> {
                LootProfileManager.deleteProfile(payload.profileId());
                String json = GSON.toJson(new ArrayList<>(LootProfileManager.getProfiles().values()));
                for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                    ServerPlayNetworking.send(p, new SyncProfilesPayload(json));
                }
                player.sendMessage(Text.literal("Профиль удален.").formatted(Formatting.RED), false);
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("lootspawner")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("edit")
                            .executes(ctx -> {
                                ServerCommandSource source = ctx.getSource();
                                var player = source.getPlayer();
                                if (player == null) return 0;

                                BlockPos targetPos = null;
                                HitResult hit = player.raycast(8.0, 0.0f, false);
                                if (hit instanceof BlockHitResult blockHit) {
                                    if (player.getWorld().getBlockState(blockHit.getBlockPos()).isOf(LOOT_SPAWNER_BLOCK)) {
                                        targetPos = blockHit.getBlockPos();
                                    }
                                }

                                if (targetPos == null) {
                                    BlockPos pPos = player.getBlockPos();
                                    for (BlockPos check : BlockPos.iterate(pPos.add(-3, -2, -3), pPos.add(3, 2, 3))) {
                                        if (player.getWorld().getBlockState(check).isOf(LOOT_SPAWNER_BLOCK)) {
                                            targetPos = check.toImmutable();
                                            break;
                                        }
                                    }
                                }

                                if (targetPos != null) {
                                    LootSpawnerBlock.openGui(player.getWorld(), targetPos, player);
                                    return 1;
                                } else {
                                    source.sendFeedback(() -> Text.literal("Рядом не найден спавнер лута! Посмотрите на спавнер или укажите координаты.").formatted(Formatting.RED), false);
                                    return 0;
                                }
                            })
                            .then(CommandManager.argument("pos", BlockPosArgumentType.blockPos())
                                    .executes(ctx -> {
                                        ServerCommandSource source = ctx.getSource();
                                        var player = source.getPlayer();
                                        if (player == null) return 0;
                                        BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "pos");
                                        if (player.getWorld().getBlockState(pos).isOf(LOOT_SPAWNER_BLOCK)) {
                                            LootSpawnerBlock.openGui(player.getWorld(), pos, player);
                                            return 1;
                                        } else {
                                            source.sendFeedback(() -> Text.literal("Спавнер лута не найден на " + pos.toShortString()).formatted(Formatting.RED), false);
                                            return 0;
                                        }
                                    }))
                    )
            );
        });

        LOGGER.info("Admin Loot Spawner initialized successfully.");
    }
}
