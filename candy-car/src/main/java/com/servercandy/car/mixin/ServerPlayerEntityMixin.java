package com.servercandy.car.mixin;

import com.servercandy.car.entity.DayzCarEntity;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin extends PlayerEntity {
    public ServerPlayerEntityMixin(World world, BlockPos pos, float yaw, GameProfile gameProfile) {
        super(world, pos, yaw, gameProfile);
    }

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void candycar$dismountOnDisconnect(CallbackInfo ci) {
        if (this.getVehicle() instanceof DayzCarEntity car) {
            this.stopRiding();
            if (car.isLocked() && this.getUuidAsString().equals(car.getOwnerUuid())) {
                car.setLocked(false);
                car.setOwnerUuid("");
                car.setOwnerName("");
            }
        }
    }
}
