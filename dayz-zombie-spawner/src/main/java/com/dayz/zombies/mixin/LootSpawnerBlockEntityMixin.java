package com.dayz.zombies.mixin;

import com.adminlootspawner.block.entity.LootSpawnerBlockEntity;
import com.dayz.zombies.spawner.ZombieSpawnManager;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootSpawnerBlockEntity.class)
public class LootSpawnerBlockEntityMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private static void onLootSpawnerTick(World world, BlockPos pos, BlockState state, LootSpawnerBlockEntity be, CallbackInfo ci) {
        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            ZombieSpawnManager.onSpawnerTick(serverWorld, pos, be);
        }
    }
}
