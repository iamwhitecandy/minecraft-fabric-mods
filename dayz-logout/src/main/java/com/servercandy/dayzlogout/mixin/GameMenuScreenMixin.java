package com.servercandy.dayzlogout.mixin;

import com.servercandy.dayzlogout.client.gui.SafeExitScreen;
import com.servercandy.dayzlogout.network.SafeExitStartPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {
    @Shadow
    private ButtonWidget exitButton;

    protected GameMenuScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "initWidgets", at = @At("TAIL"))
    private void dayzlogout$modifyDisconnectButton(CallbackInfo ci) {
        if (this.exitButton != null && this.client != null) {
            int originalX = this.exitButton.getX();
            int originalY = this.exitButton.getY();
            int originalWidth = this.exitButton.getWidth();
            int halfWidth = (originalWidth - 4) / 2;

            this.exitButton.setWidth(halfWidth);
            this.exitButton.setX(originalX + halfWidth + 4);
            this.exitButton.setMessage(Text.translatable("dayzlogout.button.quick_exit"));

            ButtonWidget safeExitBtn = ButtonWidget.builder(
                    Text.translatable("dayzlogout.button.safe_exit_short").formatted(Formatting.GREEN),
                    btn -> {
                        ClientPlayNetworking.send(new SafeExitStartPayload());
                        if (this.client != null) {
                            this.client.setScreen(new SafeExitScreen());
                        }
                    }
            ).dimensions(originalX, originalY, halfWidth, this.exitButton.getHeight()).build();

            this.addDrawableChild(safeExitBtn);
        }
    }
}
