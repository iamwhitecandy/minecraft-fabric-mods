package com.adminlootspawner.block.entity;

import com.adminlootspawner.AdminLootSpawnerMod;
import com.adminlootspawner.data.LootEntry;
import com.adminlootspawner.data.LootProfile;
import com.adminlootspawner.data.LootProfileManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class LootSpawnerBlockEntity extends BlockEntity {

    private String profileId = "weapons";
    private long lastSpawnWorldTime = 0L;
    private final List<UUID> currentItemUuids = new ArrayList<>();

    public LootSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(AdminLootSpawnerMod.LOOT_SPAWNER_BLOCK_ENTITY, pos, state);
    }

    public static void tick(World world, BlockPos pos, BlockState state, LootSpawnerBlockEntity be) {
        if (world.isClient() || !(world instanceof ServerWorld serverWorld)) {
            return;
        }

        LootProfile profile = LootProfileManager.getProfile(be.profileId);
        long intervalTicks = profile.getCycleIntervalSeconds() * 20L;
        long currentTime = serverWorld.getTime();

        if (be.lastSpawnWorldTime == 0L) {
            be.spawnLoot(serverWorld, profile);
            be.lastSpawnWorldTime = currentTime;
            be.markDirty();
            serverWorld.updateListeners(pos, state, state, 3);
            return;
        }

        if (currentTime - be.lastSpawnWorldTime >= intervalTicks) {
            be.spawnLoot(serverWorld, profile);
            be.lastSpawnWorldTime = currentTime;
            be.markDirty();
            serverWorld.updateListeners(pos, state, state, 3);
        }
    }

    public void spawnLoot(ServerWorld serverWorld, LootProfile profile) {
        clearSpawnedLoot(serverWorld);

        List<ItemStack> lootToSpawn = new ArrayList<>();

        try {
            if (profile.isVanilla()) {
                Identifier tableId = Identifier.tryParse(profile.getVanillaLootTableId());
                if (tableId != null) {
                    RegistryKey<LootTable> key = RegistryKey.of(RegistryKeys.LOOT_TABLE, tableId);
                    var registry = serverWorld.getServer().getReloadableRegistries();
                    LootTable lootTable = registry.getLootTable(key);
                    if (lootTable != null) {
                        LootContextParameterSet lootContext = new LootContextParameterSet.Builder(serverWorld)
                                .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(this.pos))
                                .build(LootContextTypes.CHEST);
                        lootToSpawn.addAll(lootTable.generateLoot(lootContext));
                    }
                }
            } else {
                List<LootEntry> entries = profile.getEntries();
                if (!entries.isEmpty()) {
                    int totalWeight = 0;
                    for (LootEntry entry : entries) {
                        totalWeight += entry.getWeight();
                    }

                    Random random = serverWorld.getRandom();
                    int rolls = profile.getMinRolls() == profile.getMaxRolls()
                            ? profile.getMinRolls()
                            : profile.getMinRolls() + random.nextInt(Math.max(1, profile.getMaxRolls() - profile.getMinRolls() + 1));

                    for (int r = 0; r < rolls; r++) {
                        int roll = random.nextInt(Math.max(1, totalWeight));
                        int current = 0;
                        for (LootEntry entry : entries) {
                            current += entry.getWeight();
                            if (roll < current) {
                                if (entry.isEmptyOrAir()) {
                                    break;
                                }

                                if (entry.hasCustomData()) {
                                    try {
                                        var ops = serverWorld.getRegistryManager().getOps(JsonOps.INSTANCE);
                                        JsonElement jsonElement = JsonParser.parseString(entry.getItemJson());
                                        var parsed = ItemStack.CODEC.parse(ops, jsonElement);
                                        if (parsed.result().isPresent()) {
                                            ItemStack customStack = parsed.result().get().copy();
                                            int count = entry.getMinCount() == entry.getMaxCount()
                                                    ? entry.getMinCount()
                                                    : entry.getMinCount() + random.nextInt(entry.getMaxCount() - entry.getMinCount() + 1);
                                            customStack.setCount(count);
                                            lootToSpawn.add(customStack);
                                            break;
                                        }
                                    } catch (Exception ex) {
                                        AdminLootSpawnerMod.LOGGER.error("Failed to parse custom ItemStack JSON", ex);
                                    }
                                }

                                Identifier itemId = Identifier.tryParse(entry.getItemId());
                                if (itemId != null && Registries.ITEM.containsId(itemId)) {
                                    Item item = Registries.ITEM.get(itemId);
                                    int count = entry.getMinCount() == entry.getMaxCount()
                                            ? entry.getMinCount()
                                            : entry.getMinCount() + random.nextInt(entry.getMaxCount() - entry.getMinCount() + 1);
                                    lootToSpawn.add(new ItemStack(item, count));
                                }
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            AdminLootSpawnerMod.LOGGER.error("Error generating loot for spawner at " + this.pos, e);
        }

        if (lootToSpawn.isEmpty()) {
            return;
        }

        long myPosLong = this.pos.asLong();
        for (ItemStack stack : lootToSpawn) {
            if (stack.isEmpty()) continue;

            Vec3d spawnPos = Vec3d.ofBottomCenter(this.pos).add(0, profile.getOffsetY(), 0);
            ItemEntity itemEntity = new ItemEntity(serverWorld, spawnPos.x, spawnPos.y, spawnPos.z, stack);
            itemEntity.setNeverDespawn();
            itemEntity.setVelocity(0, 0, 0);

            // Store spawner metadata directly on the Entity, keeping the ItemStack completely pure & stackable
            itemEntity.addCommandTag("AdminLootSpawner");
            itemEntity.addCommandTag("SpawnerPos:" + myPosLong);
            itemEntity.addCommandTag("ProfileId:" + this.profileId);

            serverWorld.spawnEntity(itemEntity);

            this.currentItemUuids.add(itemEntity.getUuid());
        }
    }

    public void clearSpawnedLoot(ServerWorld serverWorld) {
        for (UUID uuid : this.currentItemUuids) {
            var entity = serverWorld.getEntity(uuid);
            if (entity instanceof ItemEntity itemEntity) {
                itemEntity.discard();
            }
        }
        this.currentItemUuids.clear();

        long myPosLong = this.pos.asLong();
        String targetTag = "SpawnerPos:" + myPosLong;
        Box box = new Box(this.pos).expand(3.0);
        List<ItemEntity> myItems = serverWorld.getEntitiesByClass(ItemEntity.class, box, e -> {
            if (e.getCommandTags().contains(targetTag)) {
                return true;
            }
            // Fallback for legacy items (old NBT component system)
            NbtComponent comp = e.getStack().get(DataComponentTypes.CUSTOM_DATA);
            if (comp != null && comp.contains("AdminLootSpawner") && comp.contains("SpawnerPos")) {
                return comp.copyNbt().getLong("SpawnerPos") == myPosLong;
            }
            return false;
        });
        for (ItemEntity e : myItems) {
            e.discard();
        }
    }

    public ItemStack createPickedStack() {
        ItemStack stack = new ItemStack(AdminLootSpawnerMod.LOOT_SPAWNER_ITEM);
        LootProfile profile = LootProfileManager.getProfile(this.profileId);

        stack.apply(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT, comp -> {
            NbtCompound nbt = comp.copyNbt();
            nbt.putString("ProfileId", this.profileId);
            return NbtComponent.of(nbt);
        });

        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Спавнер: " + profile.getDisplayName())
                .styled(style -> style.withColor(profile.getColor()).withItalic(false)));

        return stack;
    }

    public String getProfileId() {
        return profileId != null ? profileId : "weapons";
    }

    public void setProfileId(String profileId) {
        this.profileId = profileId;
    }

    public long getLastSpawnWorldTime() {
        return lastSpawnWorldTime;
    }

    public void setLastSpawnWorldTime(long lastSpawnWorldTime) {
        this.lastSpawnWorldTime = lastSpawnWorldTime;
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        nbt.putString("ProfileId", this.profileId);
        nbt.putLong("LastSpawnWorldTime", this.lastSpawnWorldTime);

        NbtList uuidList = new NbtList();
        for (UUID uuid : this.currentItemUuids) {
            NbtCompound c = new NbtCompound();
            c.putUuid("Id", uuid);
            uuidList.add(c);
        }
        nbt.put("CurrentItemUuids", uuidList);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        if (nbt.contains("ProfileId")) {
            this.profileId = nbt.getString("ProfileId");
        }
        if (nbt.contains("LastSpawnWorldTime")) {
            this.lastSpawnWorldTime = nbt.getLong("LastSpawnWorldTime");
        }
        this.currentItemUuids.clear();
        if (nbt.contains("CurrentItemUuids", NbtElement.LIST_TYPE)) {
            NbtList uuidList = nbt.getList("CurrentItemUuids", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < uuidList.size(); i++) {
                NbtCompound c = uuidList.getCompound(i);
                if (c.containsUuid("Id")) {
                    this.currentItemUuids.add(c.getUuid("Id"));
                }
            }
        }
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
