package com.servercandy.pointblankcompat.mixin;

import net.minecraft.class_1542; // ItemEntity
import net.minecraft.class_1799; // ItemStack
import net.minecraft.class_2960; // Identifier
import net.minecraft.class_4587; // MatrixStack
import net.minecraft.class_7833; // RotationAxis
import net.minecraft.class_7923; // Registries
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import team.creative.itemphysic.client.ItemPhysicClient;

@Mixin(value = ItemPhysicClient.class, remap = false)
public abstract class ItemPhysicClientMixin {

    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/class_918;method_23179(Lnet/minecraft/class_1799;Lnet/minecraft/class_811;ZLnet/minecraft/class_4587;Lnet/minecraft/class_4597;IILnet/minecraft/class_1087;)V"
        ),
        remap = false
    )
    private static void pointblank_adjustGunOffset(
        class_1542 entity,
        float f,
        float g,
        class_4587 matrices,
        net.minecraft.class_4597 vertexConsumers,
        int light,
        net.minecraft.class_918 itemRenderer,
        net.minecraft.class_5819 random,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (entity != null) {
            class_1799 stack = entity.method_6983();
            if (stack != null && !stack.method_7960()) {
                class_2960 id = class_7923.field_41178.method_10221(stack.method_7909());
                if (id != null && "pointblank".equals(id.method_12836())) {

                    // (cancels ItemPhysic's +90 deg X rotation that caused guns to stand upright)
                    matrices.method_22907(class_7833.field_40714.rotationDegrees(-90.0F));

                    matrices.method_22907(class_7833.field_40718.rotationDegrees(90.0F));
                }
            }
        }
    }
}
