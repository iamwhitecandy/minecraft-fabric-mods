package com.servercandy.medicine.client;

import com.servercandy.medicine.CandyMedicineMod;
import com.servercandy.medicine.crafting.SurvivalCraftRegistry;
import com.servercandy.medicine.network.CraftSplintPayload;
import com.servercandy.medicine.network.TearClothingPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

public class CandyMedicineClient implements ClientModInitializer {
    private static int actionTicks = 0;
    private static KeyBinding cachedInteractKey = null;

    @Override
    public void onInitializeClient() {
        SurvivalCraftRegistry.init();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null || client.player == null || client.world == null) {
                actionTicks = 0;
                return;
            }
            if (client.currentScreen != null) {
                actionTicks = 0;
                return;
            }

            if (cachedInteractKey == null && client.options != null && client.options.allKeys != null) {
                for (KeyBinding kb : client.options.allKeys) {
                    if ("key.interactkey.interact".equals(kb.getTranslationKey())) {
                        cachedInteractKey = kb;
                        break;
                    }
                }
            }

            boolean isPressed = false;
            if (cachedInteractKey != null) {
                isPressed = cachedInteractKey.isPressed();
            } else if (client.getWindow() != null) {
                isPressed = InputUtil.isKeyPressed(client.getWindow().getHandle(), GLFW.GLFW_KEY_F);
            }

            ItemStack mainStack = client.player.getMainHandStack();
            ItemStack offStack = client.player.getOffHandStack();

            boolean splintCraftable = isSplintCraftable(mainStack, offStack);

            boolean mainTearable = !splintCraftable && isTearable(mainStack);
            boolean offTearable = !splintCraftable && !mainTearable && isTearable(offStack);
            boolean tearable = mainTearable || offTearable;

            if (!splintCraftable && !tearable) {
                if (actionTicks > 0) {
                    actionTicks = 0;
                }
                return;
            }

            // Don't interrupt interaction if aiming directly at an interactive block (e.g. chest, door)
            if (isAimingAtInteractiveBlock(client)) {
                if (actionTicks > 0) {
                    actionTicks = 0;
                }
                return;
            }

            if (isPressed) {
                actionTicks++;
                Hand hand = mainTearable ? Hand.MAIN_HAND : (offTearable ? Hand.OFF_HAND : Hand.MAIN_HAND);

                if (actionTicks % 12 == 0) {
                    client.getSoundManager().play(
                            PositionedSoundInstance.master(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.85f)
                    );
                    client.player.swingHand(hand);
                }

                int filled = Math.min(5, Math.max(0, actionTicks / 12));
                String bar = "■".repeat(filled) + "□".repeat(5 - filled);
                if (splintCraftable) {
                    client.player.sendMessage(Text.literal("§6Изготовление шины... §7[" + bar + "§7]"), true);
                } else {
                    client.player.sendMessage(Text.literal("§eРазрывание одежды... §7[" + bar + "§7]"), true);
                }

                if (actionTicks >= 60) {
                    actionTicks = 0;
                    if (splintCraftable) {
                        ClientPlayNetworking.send(new CraftSplintPayload());
                    } else {
                        ClientPlayNetworking.send(new TearClothingPayload(mainTearable ? 0 : 1));
                    }
                }
            } else {
                if (actionTicks > 0) {
                    actionTicks = 0;
                    client.player.sendMessage(Text.literal("§cДействие отменено"), true);
                }
            }
        });
    }

    private static boolean isSplintCraftable(ItemStack main, ItemStack off) {
        if (main == null || off == null || main.isEmpty() || off.isEmpty()) return false;
        return (main.isOf(CandyMedicineMod.RAG) && off.isOf(CandyMedicineMod.BANDAGE)) ||
                (main.isOf(CandyMedicineMod.BANDAGE) && off.isOf(CandyMedicineMod.RAG));
    }

    private static boolean isTearable(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.isOf(Items.LEATHER_CHESTPLATE) ||
                stack.isOf(Items.LEATHER_LEGGINGS) ||
                stack.isOf(Items.LEATHER_HELMET) ||
                stack.isOf(Items.LEATHER_BOOTS);
    }

    private static boolean isAimingAtInteractiveBlock(MinecraftClient client) {
        if (client.crosshairTarget instanceof BlockHitResult bhr && bhr.getType() != HitResult.Type.MISS) {
            if (client.world != null) {
                BlockEntity be = client.world.getBlockEntity(bhr.getBlockPos());
                if (be != null) return true;
                String name = client.world.getBlockState(bhr.getBlockPos()).getBlock().getTranslationKey().toLowerCase();
                return name.contains("door") || name.contains("gate") || name.contains("trapdoor") ||
                        name.contains("button") || name.contains("lever") || name.contains("bed");
            }
        }
        return false;
    }
}
