package com.servercandy.car.client;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.entity.DayzCarEntity;
import com.servercandy.car.network.CarActionC2SPacket;
import com.servercandy.car.network.CarInputC2SPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import com.servercandy.car.client.screen.CarWorkshopScreen;
import com.servercandy.car.client.screen.DayzCarScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class CandyCarClientMod implements ClientModInitializer {
    public static KeyBinding hornKey;
    public static KeyBinding lightsKey;
    public static KeyBinding trunkKey;

    private static final java.util.Map<Integer, CarEngineSoundInstance> PLAYING_SOUNDS = new java.util.HashMap<>();

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(CandyCarMod.DAYZ_CAR_ENTITY_TYPE, DayzCarEntityRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(DayzCarModel.LAYER_LOCATION, DayzCarModel::getTexturedModelData);

        hornKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.candy_car.horn",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "key.category.candy_car"
        ));

        lightsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.candy_car.lights",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.category.candy_car"
        ));

        trunkKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "container.candy_car.trunk",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "key.category.candy_car"
        ));

        HandledScreens.register(CandyCarMod.CAR_SCREEN_HANDLER, DayzCarScreen::new);
        HandledScreens.register(CandyCarMod.CAR_WORKSHOP_SCREEN_HANDLER, CarWorkshopScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world != null && client.player != null) {
                for (DayzCarEntity car : client.world.getEntitiesByClass(DayzCarEntity.class, client.player.getBoundingBox().expand(32.0), DayzCarEntity::hasPassengers)) {
                    if (!PLAYING_SOUNDS.containsKey(car.getId()) || PLAYING_SOUNDS.get(car.getId()).isDone()) {
                        CarEngineSoundInstance sound = new CarEngineSoundInstance(car);
                        client.getSoundManager().play(sound);
                        PLAYING_SOUNDS.put(car.getId(), sound);
                    }
                }
                PLAYING_SOUNDS.entrySet().removeIf(entry -> entry.getValue().isDone());
            }

            if (client.player != null && client.player.getVehicle() instanceof DayzCarEntity car) {
                // Passenger can do NOTHING except look around and press Shift to exit!
                if (car.getControllingPassenger() == client.player) {
                    boolean forward = client.options.forwardKey.isPressed();
                    boolean back = client.options.backKey.isPressed();
                    boolean left = client.options.leftKey.isPressed();
                    boolean right = client.options.rightKey.isPressed();
                    boolean handbrake = client.options.jumpKey.isPressed();

                    car.setInputs(left, right, forward, back, handbrake);
                    ClientPlayNetworking.send(new CarInputC2SPacket(left, right, forward, back, handbrake));

                    while (hornKey.wasPressed()) {
                        ClientPlayNetworking.send(new CarActionC2SPacket(CarActionC2SPacket.ACTION_HORN));
                    }
                    while (lightsKey.wasPressed()) {
                        ClientPlayNetworking.send(new CarActionC2SPacket(CarActionC2SPacket.ACTION_TOGGLE_LIGHTS));
                    }
                    while (trunkKey.wasPressed()) {
                        ClientPlayNetworking.send(new CarActionC2SPacket(CarActionC2SPacket.ACTION_OPEN_TRUNK));
                    }
                }
            }
        });

        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((drawContext, renderTickCounter) -> {
            net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
            if (client.player != null && client.player.getVehicle() instanceof DayzCarEntity car) {
                if (!client.options.hudHidden && client.currentScreen == null) {
                    renderSpeedometer(drawContext, client, car);
                }
            }
        });
    }

    private static void renderSpeedometer(net.minecraft.client.gui.DrawContext context, net.minecraft.client.MinecraftClient client, DayzCarEntity car) {
        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();

        float speed = car.getCarSpeed();
        int speedKmh = Math.round(Math.abs(speed) * 72.0f);

        String gear;
        int gearColor;
        if (speed > 0.02f) {
            gear = "D";
            gearColor = 0xFF55FF55;
        } else if (speed < -0.02f) {
            gear = "R";
            gearColor = 0xFFFF5555;
        } else {
            gear = "P";
            gearColor = 0xFFAAAAAA;
        }

        String speedStr = speedKmh + " км/ч";
        int speedW = client.textRenderer.getWidth(speedStr);
        int gearW = client.textRenderer.getWidth(gear);
        int badgeW = gearW + 10 + speedW + 12;
        int badgeH = 16;

        // Centered directly above hotbar (never overlaps Point Blank ammo or right-side survival icons)
        int badgeX = (screenW - badgeW) / 2;
        int badgeY = screenH - 44;

        context.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, 0x88181C16);
        context.fill(badgeX, badgeY, badgeX + badgeW, badgeY + 1, 0xAA3E4839);
        context.fill(badgeX, badgeY + badgeH - 1, badgeX + badgeW, badgeY + badgeH, 0xAA3E4839);
        context.fill(badgeX, badgeY, badgeX + 1, badgeY + badgeH, 0xAA3E4839);
        context.fill(badgeX + badgeW - 1, badgeY, badgeX + badgeW, badgeY + badgeH, 0xAA3E4839);

        context.drawText(client.textRenderer, gear, badgeX + 6, badgeY + 4, gearColor, true);

        int divX = badgeX + 6 + gearW + 4;
        context.fill(divX, badgeY + 2, divX + 1, badgeY + badgeH - 2, 0x88AAAAAA);

        int textX = divX + 5;
        int speedColor = speedKmh > 55 ? 0xFFFF5555 : (speedKmh > 35 ? 0xFFFFAA00 : 0xFFFFFFFF);
        context.drawText(client.textRenderer, speedStr, textX, badgeY + 4, speedColor, true);
    }
}
