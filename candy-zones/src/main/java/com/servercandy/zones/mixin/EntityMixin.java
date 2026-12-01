package com.servercandy.zones.mixin;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.ZoneFlags;
import com.servercandy.zones.rule.VehicleRuleHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin into net.minecraft.entity.Entity to protect vehicles inside vehicle_damage:false zones.
 * Makes DayzCarEntity 100% immune to damage, collisions, and explosions inside safezones,
 * while preserving owner sneak-pickup (which checks canPlayerAccess before damage).
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true)
    private void candyzones$preventVehicleDamage(DamageSource damageSource, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;

        if (VehicleRuleHandler.isVehicle(self)) {
            if (ZoneManager.getInstance().isFlagFalse(self.getWorld(), self.getPos(), ZoneFlags.VEHICLE_DAMAGE)) {
                // Preserve owner sneak-pickup: If an authorized owner is sneaking and vehicle has no passengers,
                // do NOT mark invulnerable, allowing normal damage() execution to perform killAndDropItem().
                if (damageSource != null && damageSource.getAttacker() instanceof PlayerEntity player && player.isSneaking()) {
                    if (damageSource.getSource() == player && player.squaredDistanceTo(self) <= 25.0) {
                        if (self.getPassengerList().isEmpty() && VehicleRuleHandler.isAuthorized(self, player)) {
                            return;
                        }
                    }
                }

                // In all other cases (Point Blank gunfire, explosions, collisions, stranger punching),
                cir.setReturnValue(true);
            }
        }
    }
}
