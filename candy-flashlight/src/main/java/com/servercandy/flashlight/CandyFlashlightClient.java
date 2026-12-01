package com.servercandy.flashlight;

import com.servercandy.flashlight.client.NvgOverlayRenderer;
import com.servercandy.flashlight.client.TacticalKeyBindings;
import com.servercandy.flashlight.item.NvgItem;
import com.servercandy.flashlight.network.SyncTacticalStatePayload;
import com.servercandy.flashlight.slot.TacticalPlayerAccess;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.item.ItemStack;

public class CandyFlashlightClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TacticalKeyBindings.register();

        ClientPlayNetworking.registerGlobalReceiver(SyncTacticalStatePayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                NvgOverlayRenderer.isDeviceActive = payload.active();
                NvgOverlayRenderer.deviceCharge = payload.charge();
                NvgOverlayRenderer.isNvgActive = payload.active() && payload.isNvg();
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null && NvgOverlayRenderer.isNvgActive) {
                boolean hasNvg = false;
                if (client.player instanceof TacticalPlayerAccess access) {
                    ItemStack eq = access.candyFlashlight$getTacticalInventory().getStack(0);
                    if (eq.getItem() instanceof NvgItem) {
                        hasNvg = true;
                    }
                }
                if (!hasNvg) {
                    if (client.player.getMainHandStack().getItem() instanceof NvgItem
                            || client.player.getOffHandStack().getItem() instanceof NvgItem) {
                        hasNvg = true;
                    }
                }
                if (!hasNvg) {
                    NvgOverlayRenderer.isNvgActive = false;
                    NvgOverlayRenderer.isDeviceActive = false;
                }
            }
        });

        HudRenderCallback.EVENT.register(NvgOverlayRenderer::renderHudBadge);
    }
}
