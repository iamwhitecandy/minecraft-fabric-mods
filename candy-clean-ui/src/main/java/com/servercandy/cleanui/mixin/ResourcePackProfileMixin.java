package com.servercandy.cleanui.mixin;

import net.minecraft.class_2561;
import net.minecraft.class_3288;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(class_3288.class)
public abstract class ResourcePackProfileMixin {
    @Shadow
    public abstract String method_14463(); // getName()

    @Inject(method = "method_14464", at = @At("HEAD"), cancellable = true)
    private void lockAlwaysEnabled(CallbackInfoReturnable<Boolean> cir) {
        String name = method_14463();
        if (name != null && name.contains("LAST_DAYS")) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "method_14465", at = @At("HEAD"), cancellable = true)
    private void lockPinned(CallbackInfoReturnable<Boolean> cir) {
        String name = method_14463();
        if (name != null && name.contains("LAST_DAYS")) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "method_14457", at = @At("HEAD"), cancellable = true)
    private void overrideDisplayName(CallbackInfoReturnable<class_2561> cir) {
        String name = method_14463();
        if (name != null && name.contains("LAST_DAYS")) {
            cir.setReturnValue(class_2561.method_43470("§6§lПо умолчанию §7(Last Days 32x)"));
        }
    }

    @Inject(method = "method_14459", at = @At("HEAD"), cancellable = true)
    private void overrideDescription(CallbackInfoReturnable<class_2561> cir) {
        String name = method_14463();
        if (name != null && name.contains("LAST_DAYS")) {
            cir.setReturnValue(class_2561.method_43470("§7Официальный апокалиптический пак проекта. Основной пак игры."));
        }
    }
}
