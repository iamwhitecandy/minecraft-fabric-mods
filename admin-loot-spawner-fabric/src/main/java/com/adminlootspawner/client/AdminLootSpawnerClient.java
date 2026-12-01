package com.adminlootspawner.client;

import com.adminlootspawner.AdminLootSpawnerMod;
import com.adminlootspawner.client.gui.LootSpawnerScreen;
import com.adminlootspawner.client.render.LootSpawnerBlockEntityRenderer;
import com.adminlootspawner.data.LootProfile;
import com.adminlootspawner.data.LootProfileManager;
import com.adminlootspawner.network.OpenSpawnerScreenPayload;
import com.adminlootspawner.network.SyncProfilesPayload;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.lang.reflect.Type;
import java.util.List;

public class AdminLootSpawnerClient implements ClientModInitializer {

    private static final Gson GSON = new Gson();

    @Override
    public void onInitializeClient() {
        BlockEntityRendererRegistry.register(
                AdminLootSpawnerMod.LOOT_SPAWNER_BLOCK_ENTITY,
                LootSpawnerBlockEntityRenderer::new
        );

        ClientPlayNetworking.registerGlobalReceiver(SyncProfilesPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                try {
                    Type type = new TypeToken<List<LootProfile>>() {}.getType();
                    List<LootProfile> list = GSON.fromJson(payload.json(), type);
                    if (list != null) {
                        LootProfileManager.setProfilesFromNetwork(list);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(OpenSpawnerScreenPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                MinecraftClient.getInstance().setScreen(new LootSpawnerScreen(payload));
            });
        });

        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack.isOf(AdminLootSpawnerMod.LOOT_SPAWNER_ITEM)) {
                NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
                if (customData != null && customData.contains("ProfileId")) {
                    String profileId = customData.copyNbt().getString("ProfileId");
                    LootProfile profile = LootProfileManager.getProfile(profileId);
                    lines.add(Text.literal("Тип лута: " + profile.getDisplayName()).styled(s -> s.withColor(profile.getColor())));
                    lines.add(Text.literal("Интервал: " + (profile.getCycleIntervalSeconds() / 60) + " мин.").formatted(Formatting.GRAY));
                } else {
                    lines.add(Text.literal("Базовый спавнер (ПКМ для настройки)").formatted(Formatting.DARK_GRAY));
                }
            }
        });

        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
            NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (customData != null && customData.contains("ProfileId")) {
                String profileId = customData.copyNbt().getString("ProfileId");
                return LootProfileManager.getProfile(profileId).getColor();
            }
            return 0x33CCFF;
        }, AdminLootSpawnerMod.LOOT_SPAWNER_ITEM);
    }
}
