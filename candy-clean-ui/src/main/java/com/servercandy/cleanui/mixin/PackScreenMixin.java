package com.servercandy.cleanui.mixin;

import net.minecraft.class_521;
import net.minecraft.class_5369;
import net.minecraft.class_5375;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_5375.class)
public class PackScreenMixin {
    /**
     * Hides the vanilla Minecraft pack entry from the Resource Pack UI,
     * so Last Days serves as the sole default/base pack of the game.
     */
    @Inject(method = "method_29672", at = @At("HEAD"), cancellable = true)
    private void hideVanillaPack(class_521 widget, String name, class_5369.class_5371 pack, CallbackInfo ci) {
        if ("vanilla".equalsIgnoreCase(name)) {
            ci.cancel();
        }
    }
}
