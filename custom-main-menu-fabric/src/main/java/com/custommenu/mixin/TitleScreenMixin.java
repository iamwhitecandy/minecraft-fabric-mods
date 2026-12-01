package com.custommenu.mixin;

import com.custommenu.util.BackgroundManager;
import com.custommenu.util.ConfigManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        BackgroundManager.loadMenuBackground(this.client);

        this.clearChildren();

        int buttonWidth = 200;
        int halfButtonWidth = 98;
        int buttonHeight = 20;
        int spacing = 6;
        int totalHeight = buttonHeight * 3 + spacing * 2;
        int centerX = (this.width - buttonWidth) / 2;
        int centerY = (this.height - totalHeight) / 2;

        this.addDrawableChild(
            ButtonWidget.builder(
                Text.literal(ConfigManager.getConnectButtonText()),
                button -> connectToServer()
            )
            .dimensions(centerX, centerY, buttonWidth, buttonHeight)
            .build()
        );

        this.addDrawableChild(
            ButtonWidget.builder(
                Text.translatable("menu.options"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new OptionsScreen(this, this.client.options));
                    }
                }
            )
            .dimensions(centerX, centerY + buttonHeight + spacing, halfButtonWidth, buttonHeight)
            .build()
        );

        this.addDrawableChild(
            ButtonWidget.builder(
                Text.translatable("options.language"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new LanguageOptionsScreen(this, this.client.options, this.client.getLanguageManager()));
                    }
                }
            )
            .dimensions(centerX + halfButtonWidth + 4, centerY + buttonHeight + spacing, halfButtonWidth, buttonHeight)
            .build()
        );

        this.addDrawableChild(
            ButtonWidget.builder(
                Text.literal(ConfigManager.getQuitButtonText()),
                button -> {
                    if (this.client != null) {
                        this.client.scheduleStop();
                    }
                }
            )
            .dimensions(centerX, centerY + (buttonHeight + spacing) * 2, buttonWidth, buttonHeight)
            .build()
        );
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void onRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        BackgroundManager.renderMenuBackground(context, this.width, this.height);

        super.render(context, mouseX, mouseY, delta);

        ci.cancel();
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void onRenderBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        BackgroundManager.renderMenuBackground(context, this.width, this.height);
        ci.cancel();
    }

    @Unique
    private void connectToServer() {
        if (this.client != null) {
            String ip = ConfigManager.getServerAddress();
            ServerAddress serverAddress = ServerAddress.parse(ip);
            ServerInfo serverInfo = new ServerInfo("Server", ip, ServerInfo.ServerType.OTHER);
            ConnectScreen.connect(this, this.client, serverAddress, serverInfo, false, null);
        }
    }
}
