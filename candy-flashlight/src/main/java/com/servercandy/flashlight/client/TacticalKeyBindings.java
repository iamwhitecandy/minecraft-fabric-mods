package com.servercandy.flashlight.client;

import com.servercandy.flashlight.network.ToggleTacticalPayload;
import com.servercandy.flashlight.network.UnloadPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class TacticalKeyBindings {
    public static KeyBinding TOGGLE_KEY;
    public static KeyBinding UNLOAD_KEY;

    public static void register() {
        TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.candy_flashlight.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_L,
                "key.category.candy_flashlight"
        ));

        UNLOAD_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.candy_flashlight.unload",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_U,
                "key.category.candy_flashlight"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            while (TOGGLE_KEY.wasPressed()) {
                ClientPlayNetworking.send(new ToggleTacticalPayload());
            }

            while (UNLOAD_KEY.wasPressed()) {
                if (client.currentScreen != null) continue;
                ClientPlayNetworking.send(new UnloadPayload());
            }
        });
    }
}
