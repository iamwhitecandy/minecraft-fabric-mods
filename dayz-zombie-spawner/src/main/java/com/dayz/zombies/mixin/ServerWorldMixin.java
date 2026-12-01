package com.dayz.zombies.mixin;

import com.dayz.zombies.ai.DayZSoundManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {

    @Inject(method = "playSound(Lnet/minecraft/entity/player/PlayerEntity;DDDLnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/sound/SoundCategory;FFJ)V", at = @At("HEAD"))
    private void onPlaySound(@Nullable PlayerEntity except, double x, double y, double z, RegistryEntry<SoundEvent> sound, SoundCategory category, float volume, float pitch, long seed, CallbackInfo ci) {
        checkAndTriggerGunshot(sound, volume, new Vec3d(x, y, z), except);
    }

    @Inject(method = "playSoundFromEntity(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/sound/SoundCategory;FFJ)V", at = @At("HEAD"))
    private void onPlaySoundFromEntity(@Nullable PlayerEntity except, Entity entity, RegistryEntry<SoundEvent> sound, SoundCategory category, float volume, float pitch, long seed, CallbackInfo ci) {
        Vec3d pos = entity != null ? entity.getPos() : (except != null ? except.getPos() : null);
        if (pos != null) {
            LivingEntity source = entity instanceof LivingEntity living ? living : except;
            checkAndTriggerGunshot(sound, volume, pos, source);
        }
    }

    private void checkAndTriggerGunshot(RegistryEntry<SoundEvent> sound, float volume, Vec3d pos, LivingEntity source) {
        if (sound == null || sound.value() == null) return;
        Identifier id = sound.value().getId();
        if (id == null) return;

        String namespace = id.getNamespace();
        String path = id.getPath();

        boolean isGunshot = namespace.equals("pointblank")
                || path.contains("shot")
                || path.contains("gun")
                || path.contains("fire")
                || path.contains("shoot")
                || path.contains("explode")
                || path.contains("blast")
                || volume >= 2.0f;

        if (isGunshot) {
            DayZSoundManager.onGunshot((ServerWorld) (Object) this, pos, source);
        }
    }
}
