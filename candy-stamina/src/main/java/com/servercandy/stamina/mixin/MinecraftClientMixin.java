package com.servercandy.stamina.mixin;

import com.servercandy.stamina.config.StaminaConfig;
import com.servercandy.stamina.data.PlayerStaminaAccess;
import com.servercandy.stamina.network.StaminaPunchPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Shadow
    public ClientPlayerEntity player;

    @Shadow
    public HitResult crosshairTarget;

    @Shadow
    public int attackCooldown;

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void candyStamina$onDoAttack(CallbackInfoReturnable<Boolean> cir) {
        if (this.player == null || this.player.isRiding() || this.attackCooldown > 0) {
            return;
        }

        if (this.player.isCreative() || this.player.isSpectator()) {
            return;
        }

        ItemStack stack = this.player.getMainHandStack();
        if (StaminaConfig.isItemExcluded(stack)) {
            return;
        }

        StaminaConfig config = StaminaConfig.get();
        boolean isHand = stack.isEmpty();

        if (isHand || !config.onlyEmptyHandPunch) {
            if (this.player instanceof PlayerStaminaAccess access) {
                HitResult.Type hitType = (this.crosshairTarget != null) ? this.crosshairTarget.getType() : HitResult.Type.MISS;

                if (!access.candyStamina$canPunch()) {
                    // When exhausted: cancel attack on entities and air punches, but NEVER block block mining!
                    if (hitType != HitResult.Type.BLOCK) {
                        cir.setReturnValue(false);
                    }
                    return;
                }

                access.candyStamina$consumeStamina(config.punchCost);

                if (ClientPlayNetworking.canSend(StaminaPunchPayload.ID)) {
                    ClientPlayNetworking.send(new StaminaPunchPayload());
                }
            }
        }
    }
}
