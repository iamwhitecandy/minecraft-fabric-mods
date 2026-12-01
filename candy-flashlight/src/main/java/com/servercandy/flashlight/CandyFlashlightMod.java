package com.servercandy.flashlight;

import com.servercandy.flashlight.item.FlashlightItem;
import com.servercandy.flashlight.item.ModItems;
import com.servercandy.flashlight.item.NvgItem;
import com.servercandy.flashlight.item.TacticalDeviceItem;
import com.servercandy.flashlight.light.FlashlightManager;
import com.servercandy.flashlight.network.ReloadTacticalPayload;
import com.servercandy.flashlight.network.SyncTacticalStatePayload;
import com.servercandy.flashlight.network.ToggleTacticalPayload;
import com.servercandy.flashlight.network.UnloadPayload;
import com.servercandy.flashlight.slot.TacticalPlayerAccess;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public class CandyFlashlightMod implements ModInitializer {
    public static final String MOD_ID = "candy_flashlight";

    @Override
    public void onInitialize() {
        ModItems.registerModItems();

        PayloadTypeRegistry.playC2S().register(ToggleTacticalPayload.ID, ToggleTacticalPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReloadTacticalPayload.ID, ReloadTacticalPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UnloadPayload.ID, UnloadPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncTacticalStatePayload.ID, SyncTacticalStatePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ToggleTacticalPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                handleToggle(player);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ReloadTacticalPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                handleReload(player);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(UnloadPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                handleUnload(player);
            });
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            FlashlightManager.clearPlayer(handler.player);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            FlashlightManager.clearAll();
        });
    }

    private static void handleToggle(ServerPlayerEntity player) {
        if (!(player instanceof TacticalPlayerAccess access)) return;

        ItemStack equipped = access.candyFlashlight$getTacticalInventory().getStack(0);

        // Fallback: check held items if slot empty
        if (equipped.isEmpty() || !(equipped.getItem() instanceof TacticalDeviceItem)) {
            if (player.getMainHandStack().getItem() instanceof TacticalDeviceItem) {
                equipped = player.getMainHandStack();
            } else if (player.getOffHandStack().getItem() instanceof TacticalDeviceItem) {
                equipped = player.getOffHandStack();
            }
        }

        if (equipped.isEmpty() || !(equipped.getItem() instanceof TacticalDeviceItem)) {
            player.sendMessage(Text.translatable("message.candy_flashlight.no_device"), true);
            return;
        }

        int charge = TacticalDeviceItem.getCharge(equipped);
        if (charge <= 0) {
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.7f, 1.2f);
            player.sendMessage(Text.translatable("message.candy_flashlight.battery_depleted"), true);
            return;
        }

        boolean newActive = !access.candyFlashlight$isTacticalActive();
        access.candyFlashlight$setTacticalActive(newActive);
        TacticalDeviceItem.setDeviceActive(equipped, newActive);

        if (equipped.getItem() instanceof FlashlightItem) {
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.8f, newActive ? 1.4f : 1.0f);
        } else if (equipped.getItem() instanceof NvgItem) {
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.6f, newActive ? 2.0f : 1.2f);
        }

        if (!newActive) {
            FlashlightManager.clearPlayer(player);
        }

        FlashlightManager.syncClient(player, newActive, charge, equipped.getItem() instanceof NvgItem);
    }

    private static void handleReload(ServerPlayerEntity player) {
        if (!(player instanceof TacticalPlayerAccess access)) return;

        ItemStack equipped = access.candyFlashlight$getTacticalInventory().getStack(0);

        if (equipped.isEmpty() || !(equipped.getItem() instanceof TacticalDeviceItem)) {
            if (player.getMainHandStack().getItem() instanceof TacticalDeviceItem) {
                equipped = player.getMainHandStack();
            } else if (player.getOffHandStack().getItem() instanceof TacticalDeviceItem) {
                equipped = player.getOffHandStack();
            }
        }

        if (equipped.isEmpty() || !(equipped.getItem() instanceof TacticalDeviceItem)) {
            player.sendMessage(Text.translatable("message.candy_flashlight.no_device"), true);
            return;
        }

        int currentCharge = TacticalDeviceItem.getCharge(equipped);
        if (currentCharge >= TacticalDeviceItem.MAX_CHARGE) {
            player.sendMessage(Text.translatable("message.candy_flashlight.already_charged"), true);
            return;
        }

        var inv = player.getInventory();
        int batterySlot = -1;
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i).getItem() instanceof com.servercandy.flashlight.item.BatteryItem) {
                batterySlot = i;
                break;
            }
        }

        if (batterySlot == -1) {
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.7f, 1.2f);
            player.sendMessage(Text.translatable("message.candy_flashlight.no_battery_in_inventory"), true);
            return;
        }

        inv.getStack(batterySlot).decrement(1);
        TacticalDeviceItem.setCharge(equipped, TacticalDeviceItem.MAX_CHARGE);

        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.PLAYERS, 1.0f, 1.6f);
        player.sendMessage(Text.translatable("message.candy_flashlight.battery_recharged"), true);

        FlashlightManager.syncClient(player, access.candyFlashlight$isTacticalActive(), TacticalDeviceItem.MAX_CHARGE, equipped.getItem() instanceof NvgItem);
    }

    private static void handleUnload(ServerPlayerEntity player) {
        // Try unloading tactical device (flashlight or NVG)
        if (!(player instanceof TacticalPlayerAccess access)) return;

        ItemStack equipped = access.candyFlashlight$getTacticalInventory().getStack(0);

        if (equipped.isEmpty() || !(equipped.getItem() instanceof TacticalDeviceItem)) {
            if (player.getMainHandStack().getItem() instanceof TacticalDeviceItem) {
                equipped = player.getMainHandStack();
            } else if (player.getOffHandStack().getItem() instanceof TacticalDeviceItem) {
                equipped = player.getOffHandStack();
            }
        }

        if (equipped.isEmpty() || !(equipped.getItem() instanceof TacticalDeviceItem)) {
            player.sendMessage(Text.translatable("message.candy_flashlight.no_device_or_weapon_to_unload"), true);
            return;
        }

        int currentCharge = TacticalDeviceItem.getCharge(equipped);
        if (currentCharge <= 0) {
            player.sendMessage(Text.translatable("message.candy_flashlight.device_already_empty"), true);
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.7f, 1.4f);
            return;
        }

        access.candyFlashlight$setTacticalActive(false);
        TacticalDeviceItem.removeBattery(equipped);
        FlashlightManager.clearPlayer(player);

        ItemStack extracted = new ItemStack(ModItems.BATTERY);
        com.servercandy.flashlight.item.BatteryItem.setCharge(extracted, currentCharge);
        player.getInventory().offerOrDrop(extracted);

        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.PLAYERS, 0.8f, 0.8f);
        int percent = Math.round((float) currentCharge * 100.0f / (float) TacticalDeviceItem.MAX_CHARGE);
        player.sendMessage(Text.literal("§e[⚡] Батарейка извлечена! Оставшийся заряд: " + percent + "%"), true);
    }
}
