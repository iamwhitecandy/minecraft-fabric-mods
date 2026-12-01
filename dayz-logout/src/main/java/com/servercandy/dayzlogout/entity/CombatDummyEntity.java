package com.servercandy.dayzlogout.entity;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.servercandy.dayzlogout.DayZLogoutMod;
import com.servercandy.dayzlogout.config.ModConfig;
import com.servercandy.dayzlogout.server.CombatDummyManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Arm;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CombatDummyEntity extends PathAwareEntity {
    private static final TrackedData<Integer> REMAINING_TICKS = DataTracker.registerData(CombatDummyEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<String> OWNER_NAME = DataTracker.registerData(CombatDummyEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String> OWNER_UUID_STR = DataTracker.registerData(CombatDummyEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> RECENT_DAMAGE = DataTracker.registerData(CombatDummyEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> SKIN_VALUE = DataTracker.registerData(CombatDummyEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String> SKIN_SIGNATURE = DataTracker.registerData(CombatDummyEntity.class, TrackedDataHandlerRegistry.STRING);

    private final List<ItemStack> storedInventory = new ArrayList<>();
    private int maxTicks = 30 * 20;
    private int damageFlashTicks = 0;
    private ChunkPos forcedChunkPos = null;

    public CombatDummyEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.maxTicks = ModConfig.get().combatDummySeconds * 20;
        this.setAiDisabled(true);
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createCombatDummyAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    public void setForcedChunkPos(ChunkPos pos) {
        this.forcedChunkPos = pos;
    }

    public void releaseChunk() {
        if (this.forcedChunkPos != null && this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.setChunkForced(forcedChunkPos.x, forcedChunkPos.z, false);
            this.forcedChunkPos = null;
        }
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(REMAINING_TICKS, 30 * 20);
        builder.add(OWNER_NAME, "");
        builder.add(OWNER_UUID_STR, "");
        builder.add(RECENT_DAMAGE, false);
        builder.add(SKIN_VALUE, "");
        builder.add(SKIN_SIGNATURE, "");
    }

    public void initFromPlayer(ServerPlayerEntity player) {
        setOwner(player.getUuid(), player.getName().getString());
        setHealth(player.getHealth());
        this.maxTicks = ModConfig.get().combatDummySeconds * 20;
        setRemainingTicks(this.maxTicks);

        GameProfile profile = player.getGameProfile();
        if (profile != null && profile.getProperties() != null) {
            Property textures = profile.getProperties().get("textures").stream().findFirst().orElse(null);
            if (textures != null) {
                this.dataTracker.set(SKIN_VALUE, textures.value() != null ? textures.value() : "");
                this.dataTracker.set(SKIN_SIGNATURE, textures.signature() != null ? textures.signature() : "");
                DayZLogoutMod.LOGGER.info("Transferred skin textures property for dummy of {}", player.getName().getString());
            }
        }

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty()) {
                equipStack(slot, stack.copy());
            }
        }

        storedInventory.clear();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                storedInventory.add(stack.copy());
            }
        }
    }

    public void setOwner(UUID uuid, String name) {
        this.dataTracker.set(OWNER_UUID_STR, uuid != null ? uuid.toString() : "");
        this.dataTracker.set(OWNER_NAME, name != null ? name : "");
    }

    public String getOwnerName() {
        return this.dataTracker.get(OWNER_NAME);
    }

    public UUID getOwnerUuid() {
        String s = this.dataTracker.get(OWNER_UUID_STR);
        if (s == null || s.isEmpty()) return null;
        try {
            return UUID.fromString(s);
        } catch (Exception e) {
            return null;
        }
    }

    public int getRemainingTicks() {
        return this.dataTracker.get(REMAINING_TICKS);
    }

    public void setRemainingTicks(int ticks) {
        this.dataTracker.set(REMAINING_TICKS, ticks);
    }

    public boolean hasRecentDamage() {
        return this.dataTracker.get(RECENT_DAMAGE);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean damaged = super.damage(source, amount);
        if (damaged && !this.getWorld().isClient()) {
            if (ModConfig.get().resetTimerOnDamage) {
                setRemainingTicks(this.maxTicks);
            }
            this.dataTracker.set(RECENT_DAMAGE, true);
            this.damageFlashTicks = 30;
        }
        return damaged;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.getWorld().isClient()) {
            this.setVelocity(Vec3d.ZERO);

            int ticks = getRemainingTicks();
            if (ticks > 0) {
                ticks--;
                setRemainingTicks(ticks);
            }

            if (damageFlashTicks > 0) {
                damageFlashTicks--;
                if (damageFlashTicks <= 0) {
                    this.dataTracker.set(RECENT_DAMAGE, false);
                }
            }

            if (ticks <= 0) {
                releaseChunk();
                CombatDummyManager.getInstance().onDummyExpired(this);
                this.discard();
            }
        }
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);

        if (!this.getWorld().isClient()) {
            releaseChunk();
            if (ModConfig.get().dropInventoryOnDummyDeath) {
                for (ItemStack stack : storedInventory) {
                    if (!stack.isEmpty()) {
                        this.dropStack(stack);
                    }
                }
            }

            CombatDummyManager.getInstance().onDummyKilled(this);
            this.discard();
        }
    }

    @Override
    public Arm getMainArm() {
        return Arm.RIGHT;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    public String getSkinValue() {
        return this.dataTracker.get(SKIN_VALUE);
    }

    public String getSkinSignature() {
        return this.dataTracker.get(SKIN_SIGNATURE);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("RemainingTicks", getRemainingTicks());
        nbt.putString("OwnerName", getOwnerName());
        UUID uuid = getOwnerUuid();
        if (uuid != null) {
            nbt.putUuid("OwnerUuid", uuid);
        }
        nbt.putString("SkinValue", getSkinValue());
        nbt.putString("SkinSignature", getSkinSignature());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("RemainingTicks")) {
            setRemainingTicks(nbt.getInt("RemainingTicks"));
        }
        String name = nbt.getString("OwnerName");
        UUID uuid = nbt.containsUuid("OwnerUuid") ? nbt.getUuid("OwnerUuid") : null;
        setOwner(uuid, name);
        if (nbt.contains("SkinValue")) {
            this.dataTracker.set(SKIN_VALUE, nbt.getString("SkinValue"));
        }
        if (nbt.contains("SkinSignature")) {
            this.dataTracker.set(SKIN_SIGNATURE, nbt.getString("SkinSignature"));
        }
    }
}
