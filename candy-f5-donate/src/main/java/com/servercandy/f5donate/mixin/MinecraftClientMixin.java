package com.servercandy.f5donate.mixin;

import net.minecraft.class_310;
import net.minecraft.class_315;
import net.minecraft.class_437;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_310.class)
public class MinecraftClientMixin {
    @Shadow
    public class_315 field_1690; // options

    @Shadow
    public class_746 field_1724; // player (ClientPlayerEntity)

    @Shadow
    public class_437 field_1755; // currentScreen (Screen)

    /**
     * Intercepts F5 key press (togglePerspectiveKey) before vanilla camera logic.
     * Consumes the press and sends "/donate" command to open the Donate Shop menu immediately.
     */
    @Inject(method = "method_1508", at = @At("HEAD"))
    private void onHandleInputEvents(CallbackInfo ci) {
        if (this.field_1690 != null && this.field_1690.field_1824 != null) {
            while (this.field_1690.field_1824.method_1436()) { // togglePerspectiveKey.wasPressed()
                if (this.field_1724 != null && this.field_1755 == null) {
                    this.field_1724.field_3944.method_45730("donate"); // sendChatCommand("donate")
                }
            }
        }
    }
}
