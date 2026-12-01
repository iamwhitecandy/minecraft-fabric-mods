package com.servercandy.pointblankcompat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.class_304; // KeyBinding
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PointBlankCompatClient implements ClientModInitializer {
    public static final String MOD_ID = "pointblank-physic-compat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static class_304 UNLOAD_KEY;

    @Override
    public void onInitializeClient() {
        LOGGER.info("[PointBlank Physic Compat] Initialized client. Weapon floor offset and unload key [U] active.");

        UNLOAD_KEY = KeyBindingHelper.registerKeyBinding(new class_304(
                "key.pointblank_compat.unload",
                GLFW.GLFW_KEY_U,
                "key.category.pointblank_compat"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.field_1724 == null) return;
            while (UNLOAD_KEY.method_1436()) {
                if (client.field_1755 != null) continue;
                client.field_1724.field_3944.method_45730("unloadgun");
            }
        });
    }
}
