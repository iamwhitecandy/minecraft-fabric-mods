package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.ZoneFlags;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Handles combat damage rules for CandyZones:
 * - PvP (pvp flag): Bi-directional boundary protection. If victim or attacker is in a pvp:false zone, damage is denied.
 * - Gun Damage (gun_damage flag): Intercepts Point Blank firearms and projectile damage in gun_damage:false zones.
 * - Zombie Damage (zombie_damage flag): Protects players inside safezones from hostile mob attacks.
 * - AttackEntityCallback: Intercepts client swing predictions and melee attacks against safezone players.
 */
public class DamageRuleHandler {

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(DamageRuleHandler::allowDamage);
        AttackEntityCallback.EVENT.register(DamageRuleHandler::onAttackEntity);
    }

    /**
     * Core damage evaluation logic invoked by ServerLivingEntityEvents.ALLOW_DAMAGE.
     *
     * @return true to allow damage, false to cancel damage completely.
     */
    public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (victim == null || source == null) {
            return true;
        }

        World world = victim.getWorld();
        Vec3d victimPos = victim.getPos();
        ZoneManager zoneManager = ZoneManager.getInstance();

        Entity directAttacker = source.getAttacker();
        Entity damageSourceEntity = source.getSource();
        Entity resolvedAttacker = directAttacker != null ? directAttacker : damageSourceEntity;

        if (victim instanceof PlayerEntity) {
            if (zoneManager.isFlagFalse(world, victimPos, ZoneFlags.PVP) ||
                zoneManager.isFlagFalse(world, victimPos, ZoneFlags.GUN_DAMAGE)) {
                if (isExplosionDamage(source)) {
                    return false;
                }
            }
        }

        // Nullifies bullet damage inside safezones, completely preventing outside-to-inside sniping.
        if (zoneManager.isFlagFalse(world, victimPos, ZoneFlags.GUN_DAMAGE)) {
            if (isGunOrProjectileDamage(source, resolvedAttacker)) {
                return false;
            }
        }

        // Anti-Camping: Prevents safezone campers from shooting players outside while immune
        if (resolvedAttacker != null) {
            World attackerWorld = resolvedAttacker.getWorld();
            Vec3d attackerPos = resolvedAttacker.getPos();
            if (zoneManager.isFlagFalse(attackerWorld, attackerPos, ZoneFlags.GUN_DAMAGE)) {
                if (isGunOrProjectileDamage(source, resolvedAttacker)) {
                    return false;
                }
            }
        }

        if (victim instanceof PlayerEntity) {
            PlayerEntity attackingPlayer = resolvePlayerAttacker(resolvedAttacker);
            if (attackingPlayer != null) {
                if (zoneManager.isFlagFalse(world, victimPos, ZoneFlags.PVP)) {
                    return false;
                }

                if (zoneManager.isFlagFalse(attackingPlayer.getWorld(), attackingPlayer.getPos(), ZoneFlags.PVP)) {
                    return false;
                }
            }

            if (isZombieOrHostile(resolvedAttacker)) {
                if (zoneManager.isFlagFalse(world, victimPos, ZoneFlags.ZOMBIE_DAMAGE)) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Early melee interaction hook to cancel client swing predictions and melee attacks against safezone players.
     */
    public static ActionResult onAttackEntity(PlayerEntity player, World world, Hand hand, Entity target, EntityHitResult hitResult) {
        if (target instanceof PlayerEntity targetPlayer) {
            ZoneManager zoneManager = ZoneManager.getInstance();
            if (zoneManager.isFlagFalse(world, targetPlayer.getPos(), ZoneFlags.PVP) ||
                zoneManager.isFlagFalse(player.getWorld(), player.getPos(), ZoneFlags.PVP)) {
                return ActionResult.FAIL;
            }
        }
        return ActionResult.PASS;
    }

    /**
     * Resolves the PlayerEntity responsible for an attack, unwrapping pets (wolves/cats) if applicable.
     */
    public static PlayerEntity resolvePlayerAttacker(Entity entity) {
        if (entity instanceof PlayerEntity p) {
            return p;
        }
        if (entity instanceof TameableEntity pet && pet.getOwner() instanceof PlayerEntity owner) {
            return owner;
        }
        return null;
    }

    /**
     * Determines whether a damage source represents explosion damage (TNT, bed explosions, respawn anchors).
     */
    public static boolean isExplosionDamage(DamageSource source) {
        if (source == null) {
            return false;
        }
        if (source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            return true;
        }
        if (source.getSource() instanceof TntEntity) {
            return true;
        }
        try {
            String msgId = source.getType().msgId();
            if (msgId != null) {
                String lower = msgId.toLowerCase();
                if (lower.contains("explosion") || lower.contains("badrespawnpoint")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * Determines whether a damage source represents firearm or projectile damage (Point Blank / Vanilla).
     */
    public static boolean isGunOrProjectileDamage(DamageSource source, Entity resolvedAttacker) {
        if (source == null) {
            return false;
        }
        if (source.isIn(DamageTypeTags.IS_PROJECTILE)) {
            return true;
        }
        if (source.getSource() instanceof ProjectileEntity) {
            return true;
        }
        try {
            String typeName = source.getType().msgId();
            if (typeName != null) {
                String lower = typeName.toLowerCase();
                if (lower.contains("bullet") || lower.contains("gun") || lower.contains("shot") || lower.contains("firearm") || lower.contains("pointblank") || lower.contains("projectile")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        if (resolvedAttacker instanceof PlayerEntity player) {
            try {
                ItemStack held = player.getMainHandStack();
                if (held != null && !held.isEmpty()) {
                    String itemId = "";
                    try {
                        Identifier id = Registries.ITEM.getId(held.getItem());
                        if (id != null) {
                            itemId = id.toString().toLowerCase();
                        }
                    } catch (Throwable ignored) {
                    }
                    String itemClass = held.getItem().getClass().getSimpleName().toLowerCase();
                    if (itemId.contains("gun") || itemId.contains("rifle") || itemId.contains("pistol") || itemId.contains("shotgun") || itemId.contains("pointblank")
                            || itemClass.contains("gun") || itemClass.contains("rifle") || itemClass.contains("pistol") || itemClass.contains("shotgun") || itemClass.contains("pointblank")) {
                        return true;
                    }
                }
            } catch (Throwable ignored) {
            }
            return false;
        }
        return false;
    }

    /**
     * Determines whether an attacking entity is a Monster, HostileEntity, hostile spawn group mob, or zombie.
     */
    public static boolean isZombieOrHostile(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity instanceof Monster || entity instanceof HostileEntity) {
            return true;
        }
        try {
            if (entity.getType() != null && entity.getType().getSpawnGroup() == net.minecraft.entity.SpawnGroup.MONSTER) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            Identifier id = net.minecraft.entity.EntityType.getId(entity.getType());
            if (id != null && id.toString().toLowerCase().contains("zombie")) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        String className = entity.getClass().getSimpleName().toLowerCase();
        return className.contains("zombie");
    }
}
