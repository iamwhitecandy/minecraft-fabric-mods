package com.servercandy.interactkey;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_2248; // Block
import net.minecraft.class_2338; // BlockPos
import net.minecraft.class_238;  // Box
import net.minecraft.class_239;  // HitResult
import net.minecraft.class_243;  // Vec3d
import net.minecraft.class_2561; // Text
import net.minecraft.class_2680; // BlockState
import net.minecraft.class_2824; // PlayerInteractEntityC2SPacket
import net.minecraft.class_2960; // Identifier
import net.minecraft.class_304;  // KeyBinding
import net.minecraft.class_310;  // MinecraftClient
import net.minecraft.class_634;  // ClientPlayNetworkHandler
import net.minecraft.class_636;  // ClientPlayerInteractionManager
import net.minecraft.class_746;  // ClientPlayerEntity
import net.minecraft.class_1268; // Hand
import net.minecraft.class_1269; // ActionResult
import net.minecraft.class_1297; // Entity
import net.minecraft.class_1496; // AbstractHorseEntity
import net.minecraft.class_1569; // Monster
import net.minecraft.class_1588; // HostileEntity
import net.minecraft.class_1657; // PlayerEntity
import net.minecraft.class_1792; // Item
import net.minecraft.class_1799; // ItemStack
import net.minecraft.class_1839; // UseAction
import net.minecraft.class_1937; // World
import net.minecraft.class_3675; // InputUtil
import net.minecraft.class_3965; // BlockHitResult
import net.minecraft.class_3966; // EntityHitResult
import net.minecraft.class_3988; // MerchantEntity
import net.minecraft.class_7923; // Registries
import net.minecraft.class_8836; // VehicleEntity
import net.minecraft.class_9334; // DataComponentTypes
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InteractKeyMod implements ClientModInitializer {
    public static class ModConfig {
        public boolean showPrompt = true;
    }

    private static ModConfig config = new ModConfig();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("interactkey.json").toFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static long lastConfigModified = 0;

    private static class_304 interactKey;
    private static class_304 togglePromptKey;
    private static boolean isCustomInteract = false;
    private static int cooldown = 0;
    private static String cachedPrompt = "[F]";

    private static final class_2960 EARLY_PHASE = class_2960.method_60655("interactkey", "early");
    private static final class_2960 CANDY_CAR_PHASE = class_2960.method_60655("candy_car", "interact_phase");

    @Override
    public void onInitializeClient() {
        loadConfig();

        interactKey = KeyBindingHelper.registerKeyBinding(new class_304(
            "key.interactkey.interact",
            GLFW.GLFW_KEY_F,
            "category.interactkey"
        ));

        togglePromptKey = KeyBindingHelper.registerKeyBinding(new class_304(
            "key.interactkey.toggle_prompt",
            GLFW.GLFW_KEY_UNKNOWN,
            "category.interactkey"
        ));

        cachedPrompt = "[" + getEnglishKeyName(interactKey) + "]";

        UseBlockCallback.EVENT.addPhaseOrdering(EARLY_PHASE, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(EARLY_PHASE, (player, world, hand, hitResult) -> {
            if (!world.field_9236) {
                return class_1269.field_5811; // PASS on server
            }
            if (isCustomInteract) {
                return class_1269.field_5811; // PASS (our dedicated interact key)
            }

            if (hitResult != null && isInteractiveBlock(world, hitResult.method_17777())) {
                triggerItemUse(player);
                return class_1269.field_5814; // FAIL: Cancel default RMB so player uses F for block interaction
            }

            // Normal blocks (dirt, stone, wood, ground, walls) -> PASS
            return class_1269.field_5811;
        });

        UseEntityCallback.EVENT.addPhaseOrdering(EARLY_PHASE, CANDY_CAR_PHASE);
        UseEntityCallback.EVENT.addPhaseOrdering(EARLY_PHASE, Event.DEFAULT_PHASE);
        UseEntityCallback.EVENT.register(EARLY_PHASE, (player, world, hand, entity, hitResult) -> {
            if (!world.field_9236) {
                return class_1269.field_5811; // PASS on server
            }
            if (isCustomInteract) {
                return class_1269.field_5811; // PASS (our dedicated interact key)
            }

            if (isVehicleOrInteractiveEntity(entity)) {
                triggerItemUse(player);
                return class_1269.field_5814; // FAIL: Cancel before CandyCarMod mounts the player!
            }

            // Monsters, zombies, non-interactive entities -> PASS
            return class_1269.field_5811;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null) return;
            class_746 player = client.field_1724;

            if (player != null && player.field_6012 % 20 == 0) {
                try {
                    long mod = CONFIG_FILE.lastModified();
                    if (mod > 0 && mod != lastConfigModified) {
                        loadConfig();
                    }
                    String name = getEnglishKeyName(interactKey);
                    if (name != null && !name.isEmpty()) {
                        cachedPrompt = "[" + name + "]";
                    }
                } catch (Throwable ignored) {}
            }

            while (togglePromptKey.method_1436()) {
                config.showPrompt = !config.showPrompt;
                saveConfig();
                if (player != null) {
                    String msg = config.showPrompt ? "§7[InteractKey] §aPrompt: ON" : "§7[InteractKey] §cPrompt: OFF";
                    player.method_7353(class_2561.method_30163(msg), true);
                }
            }

            if (cooldown > 0) {
                cooldown--;
                while (interactKey.method_1436()) {}
                return;
            }

            if (interactKey.method_1436()) {
                cooldown = 4; // 200ms debounce
                while (interactKey.method_1436()) {}
                handleInteract(client);
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            try {
                if (!config.showPrompt) return;

                class_310 client = class_310.method_1551();
                if (client == null || client.field_1690 == null || client.field_1772 == null) return;
                if (client.field_1690.field_1842 || client.field_1755 != null) return; // F1 or screen open
                if (client.field_1724 == null || client.field_1687 == null) return;
                if (client.field_1724.method_7337()) return; // spectator
                if (client.field_1724.method_5854() != null) return; // Do not show prompt while sitting in a car or riding a vehicle

                if (isAimingAtInteractable(client)) {
                    int centerX = drawContext.method_51421() / 2;
                    int centerY = drawContext.method_51443() / 2;

                    String prompt = cachedPrompt;
                    if (client.field_1724 != null) {
                        class_1799 main = client.field_1724.method_6047();
                        class_1799 off = client.field_1724.method_6079();
                        boolean aimingAtBlock = client.field_1765 instanceof class_3965 bhr && isInteractiveBlock(client.field_1687, bhr.method_17777());
                        if (!aimingAtBlock && client.field_1692 == null) {
                            if (isSplintCraftable(main, off)) {
                                prompt = "[" + getEnglishKeyName(interactKey) + "] Создать шину";
                            } else if (isTearable(main) || isTearable(off)) {
                                prompt = "[" + getEnglishKeyName(interactKey) + "] Разорвать";
                            }
                        }
                    }

                    // Centered subtle gray text with shadow closely under the crosshair (+7 px)
                    drawContext.method_27534(
                        client.field_1772,
                        class_2561.method_30163(prompt),
                        centerX,
                        centerY + 7,
                        0xFFAAAAAA
                    );
                }
            } catch (Throwable ignored) {}
        });
    }

    private static boolean isAimingAtInteractable(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            return false;
        }

        // Do not show interaction prompt when already sitting in a car or riding any vehicle
        if (client.field_1724.method_5854() != null) {
            return false;
        }

        class_1297 ridingVehicle = client.field_1724.method_5854();
        class_239 hit = client.field_1765;

        class_1799 mainStack = client.field_1724.method_6047();
        class_1799 offStack = client.field_1724.method_6079();
        if (isSplintCraftable(mainStack, offStack) || isTearable(mainStack) || isTearable(offStack)) {
            return true;
        }

        if (hit instanceof class_3965 blockHit && blockHit.method_17783() != class_239.class_240.field_1333) {
            if (isInteractiveBlock(client.field_1687, blockHit.method_17777())) {
                return true;
            }
        }

        if (hit instanceof class_3966 entityHit) {
            class_1297 entity = entityHit.method_17782();
            if (entity != null && entity != client.field_1724 && entity != ridingVehicle && (isVehicleOrInteractiveEntity(entity) || entity instanceof class_1657)) {
                return true;
            }
        }

        if (client.field_1692 != null && client.field_1692 != client.field_1724 && client.field_1692 != ridingVehicle && (isVehicleOrInteractiveEntity(client.field_1692) || client.field_1692 instanceof class_1657)) {
            return true;
        }

        // MUST NEVER target through walls or obstacles!
        try {
            class_746 player = client.field_1724;
            class_243 eyePos = player.method_33571();
            class_243 rot = player.method_5720();
            double reach = 8.0;
            class_243 endPos = eyePos.method_1031(rot.field_1352 * reach, rot.field_1351 * reach, rot.field_1350 * reach);
            class_238 box = player.method_5829().method_1012(rot.field_1352 * reach, rot.field_1351 * reach, rot.field_1350 * reach).method_1014(1.0);
            List<class_1297> list = client.field_1687.method_8333(player, box, e -> e != null && e != player && e != ridingVehicle && e.method_5805() && !e.method_7325());
            for (class_1297 entity : list) {
                if (entity == ridingVehicle) continue;
                boolean isPlayer = entity instanceof class_1657;
                if (isVehicleOrInteractiveEntity(entity) || isPlayer) {
                    double entityReach = isPlayer ? 8.0 : 4.5;
                    class_238 eBox = entity.method_5829().method_1014(0.35);
                    Optional<class_243> oHit = eBox.method_992(eyePos, endPos);
                    if (oHit.isPresent()) {
                        double entityDistSq = oHit.get().method_1025(eyePos);
                        if (entityDistSq <= entityReach * entityReach) {
                            net.minecraft.class_3959 rayCtx = new net.minecraft.class_3959(
                                eyePos,
                                oHit.get(),
                                net.minecraft.class_3959.class_3960.field_17558,
                                net.minecraft.class_3959.class_242.field_1348,
                                player
                            );
                            if (client.field_1687.method_17742(rayCtx).method_17783() == class_239.class_240.field_1333) {
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        return false;
    }

    private void handleInteract(class_310 client) {
        if (client == null) return;
        class_746 player = client.field_1724;
        class_636 interactionManager = client.field_1761;
        class_239 crosshairTarget = client.field_1765;
        if (player == null) return;
        if (player.method_5854() != null) return; // Do not interact while sitting in a car or vehicle

        try {
            isCustomInteract = true;

            // Never reach through a door or chest to an entity behind it!
            if (interactionManager != null && crosshairTarget instanceof class_3965 blockHitResult && blockHitResult.method_17783() != class_239.class_240.field_1333) {
                if (isInteractiveBlock(client.field_1687, blockHitResult.method_17777())) {
                    class_1269 result = interactionManager.method_2896(player, class_1268.field_5808, blockHitResult);
                    if (result.method_23665()) {
                        if (result.method_23666()) {
                            player.method_6104(class_1268.field_5808);
                        }
                        return;
                    }
                }
            }

            class_1297 targetEntity = null;
            class_243 hitPos = null;

            if (crosshairTarget instanceof class_3966 entityHit) {
                class_1297 entity = entityHit.method_17782();
                if (entity != null && entity != player && (isVehicleOrInteractiveEntity(entity) || entity instanceof class_1657)) {
                    targetEntity = entity;
                    hitPos = entityHit.method_17784();
                }
            } else if (client.field_1692 != null && client.field_1692 != player && (isVehicleOrInteractiveEntity(client.field_1692) || client.field_1692 instanceof class_1657)) {
                targetEntity = client.field_1692;
                hitPos = targetEntity.method_19538();
            } else {
                // MUST NEVER target through walls or obstacles!
                try {
                    class_243 eyePos = player.method_33571();
                    class_243 rot = player.method_5720();
                    double reach = 8.0;
                    class_243 endPos = eyePos.method_1031(rot.field_1352 * reach, rot.field_1351 * reach, rot.field_1350 * reach);
                    class_238 box = player.method_5829().method_1012(rot.field_1352 * reach, rot.field_1351 * reach, rot.field_1350 * reach).method_1014(1.0);
                    List<class_1297> list = client.field_1687.method_8333(player, box, e -> e != null && e != player && e.method_5805() && !e.method_7325());

                    double closestDistSq = reach * reach + 1.0;

                    for (class_1297 entity : list) {
                        boolean isPlayer = entity instanceof class_1657;
                        if (isVehicleOrInteractiveEntity(entity) || isPlayer) {
                            double entityReach = isPlayer ? 8.0 : 4.5;
                            class_238 eBox = entity.method_5829().method_1014(0.35);
                            Optional<class_243> oHit = eBox.method_992(eyePos, endPos);
                            if (oHit.isPresent()) {
                                double dSq = oHit.get().method_1025(eyePos);
                                if (dSq <= entityReach * entityReach && dSq < closestDistSq) {
                                    net.minecraft.class_3959 rayCtx = new net.minecraft.class_3959(
                                        eyePos,
                                        oHit.get(),
                                        net.minecraft.class_3959.class_3960.field_17558,
                                        net.minecraft.class_3959.class_242.field_1348,
                                        player
                                    );
                                    if (client.field_1687.method_17742(rayCtx).method_17783() == class_239.class_240.field_1333) {
                                        targetEntity = entity;
                                        hitPos = oHit.get();
                                        closestDistSq = dSq;
                                    }
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }

            if (targetEntity != null) {
                if (targetEntity instanceof class_1657) {
                    player.method_6104(class_1268.field_5808);
                    try {
                        Class<?> payloadClass = Class.forName("com.servercandy.coins.trade.net.TradeInteractPayload");
                        java.lang.reflect.Constructor<?> ctor = payloadClass.getConstructor(int.class);
                        Object payload = ctor.newInstance(targetEntity.method_5628());
                        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send((net.minecraft.class_8710) payload);
                    } catch (Throwable t) {
                        t.printStackTrace();
                    }
                    return;
                }

                class_634 netHandler = client.method_1562();
                class_243 pos = hitPos != null ? hitPos : targetEntity.method_19538();
                class_243 relPos = pos.method_1023(targetEntity.method_23317(), targetEntity.method_23318(), targetEntity.method_23321());

                if (netHandler != null) {
                    netHandler.method_52787(class_2824.method_34208(targetEntity, player.method_5715(), class_1268.field_5808, relPos));
                    netHandler.method_52787(class_2824.method_34207(targetEntity, player.method_5715(), class_1268.field_5808));
                }

                class_1269 result = targetEntity.method_5664(player, relPos, class_1268.field_5808);
                if (!result.method_23665()) {
                    result = targetEntity.method_5688(player, class_1268.field_5808);
                }
                if (result.method_23665()) {
                    if (result.method_23666()) {
                        player.method_6104(class_1268.field_5808);
                    }
                    return;
                }
            }

            // Skip fallback block interaction if player is crafting splint or tearing clothing (handled by holding F)
            if (isSplintCraftable(player.method_6047(), player.method_6079()) ||
                isTearable(player.method_6047()) ||
                isTearable(player.method_6079())) {
                return;
            }

            if (interactionManager != null && crosshairTarget instanceof class_3965 blockHitResult) {
                if (blockHitResult.method_17783() != class_239.class_240.field_1333) {
                    class_1269 result = interactionManager.method_2896(player, class_1268.field_5808, blockHitResult);
                    if (result.method_23665()) {
                        if (result.method_23666()) {
                            player.method_6104(class_1268.field_5808);
                        }
                    }
                }
            }
        } finally {
            isCustomInteract = false;
        }
    }

    private static boolean isVehicleOrInteractiveEntity(class_1297 entity) {
        if (entity == null || !entity.method_5805()) return false;

        String lowerName = entity.getClass().getName().toLowerCase();
        if (lowerName.contains("easynpc") || lowerName.contains(".npc.")) {
            return true;
        }

        if (entity instanceof class_1588 || entity instanceof class_1569) {
            return false;
        }

        if (lowerName.contains("zombie") ||
            lowerName.contains("skeleton") ||
            lowerName.contains("creeper") ||
            lowerName.contains("spider") ||
            lowerName.contains("phantom") ||
            lowerName.contains("enderman") ||
            lowerName.contains("slime") ||
            lowerName.contains("witch") ||
            lowerName.contains("monster") ||
            lowerName.contains("hostile") ||
            lowerName.contains("mutant")) {
            return false;
        }

        if (entity instanceof class_8836 || // VehicleEntity (boat, minecart)
            entity instanceof class_3988 || // MerchantEntity (villager, wandering trader)
            entity instanceof class_1496) { // AbstractHorseEntity (horse, donkey, mule, llama, camel)
            return true;
        }

        return lowerName.contains("car") ||
               lowerName.contains("vehicle") ||
               lowerName.contains("seat") ||
               lowerName.contains("boat") ||
               lowerName.contains("bike") ||
               lowerName.contains("plane") ||
               lowerName.contains("horse") ||
               lowerName.contains("donkey") ||
               lowerName.contains("mule") ||
               lowerName.contains("llama") ||
               lowerName.contains("camel") ||
               lowerName.contains("pig") ||
               lowerName.contains("strider") ||
               lowerName.contains("villager") ||
               lowerName.contains("trader") ||
               lowerName.contains("npc") ||
               lowerName.contains("minecart");
    }

    private static boolean isInteractiveBlockName(String name) {
        if (name == null) return false;
        return name.contains("door") ||
               name.contains("gate") ||
               name.contains("trapdoor") ||
               name.contains("chest") ||
               name.contains("barrel") ||
               name.contains("shulker") ||
               name.contains("anvil") ||
               name.contains("furnace") ||
               name.contains("smoker") ||
               name.contains("hopper") ||
               name.contains("dispenser") ||
               name.contains("dropper") ||
               name.contains("lever") ||
               name.contains("button") ||
               name.contains("repeater") ||
               name.contains("comparator") ||
               name.contains("bed") ||
               name.contains("bell") ||
               name.contains("brewing") ||
               name.contains("beacon") ||
               name.contains("enchant") ||
               name.contains("table") ||
               name.contains("stonecutter") ||
               name.contains("grindstone") ||
               name.contains("loom") ||
               name.contains("smithing") ||
               name.contains("crafter") ||
               name.contains("respawn") ||
               name.contains("lectern") ||
               name.contains("jukebox") ||
               name.contains("cake") ||
               name.contains("campfire") ||
               name.contains("cauldron") ||
               name.contains("composter") ||
               name.contains("pot") ||
               name.contains("vault") ||
                name.contains("crate") ||
                name.contains("locker") ||
                name.contains("safe");
    }

    private static boolean isInteractiveBlock(class_1937 world, class_2338 pos) {
        if (world == null || pos == null) return false;

        if (world.method_8321(pos) != null) {
            return true;
        }

        class_2680 state = world.method_8320(pos);
        if (state != null) {
            class_2248 block = state.method_26204();
            if (block != null) {
                String transKey = block.method_9539();
                if (transKey != null && isInteractiveBlockName(transKey.toLowerCase())) {
                    return true;
                }
                try {
                    class_2960 id = class_7923.field_41175.method_10221(block);
                    if (id != null && isInteractiveBlockName(id.method_12832().toLowerCase())) {
                        return true;
                    }
                } catch (Throwable ignored) {}
            }
        }
        return false;
    }

    private static void triggerItemUse(class_1657 player) {
        if (player == null || player.method_6115()) return; // Already using an item (e.g. eating/aiming)

        class_310 client = class_310.method_1551();
        if (client == null || client.field_1761 == null) return;

        try {
            for (class_1268 hand : class_1268.values()) {
                class_1799 stack = player.method_5998(hand);
                if (stack == null || stack.method_7960()) continue;

                class_1269 itemResult = client.field_1761.method_2919(player, hand);
                if (itemResult != null && itemResult.method_23665()) {
                    if (itemResult.method_23666()) {
                        player.method_6104(hand);
                    }
                    if (client.field_1773 != null && client.field_1773.field_4012 != null) {
                        client.field_1773.field_4012.method_3215(hand);
                    }
                    return; // Successfully used item in this hand!
                }
            }
        } catch (Throwable ignored) {}
    }

    private static String getEnglishKeyName(class_304 keyBinding) {
        if (keyBinding == null) return "F";
        try {
            class_3675.class_306 key = keyBinding.method_1429();
            if (key == null) return "F";
            int code = key.method_1444();

            if (code >= GLFW.GLFW_KEY_A && code <= GLFW.GLFW_KEY_Z) {
                return String.valueOf((char) ('A' + (code - GLFW.GLFW_KEY_A)));
            }
            if (code >= GLFW.GLFW_KEY_0 && code <= GLFW.GLFW_KEY_9) {
                return String.valueOf((char) ('0' + (code - GLFW.GLFW_KEY_0)));
            }
            if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F25) {
                return "F" + (code - GLFW.GLFW_KEY_F1 + 1);
            }
            if (code >= GLFW.GLFW_KEY_KP_0 && code <= GLFW.GLFW_KEY_KP_9) {
                return "NUM" + (code - GLFW.GLFW_KEY_KP_0);
            }
            switch (code) {
                case GLFW.GLFW_KEY_SPACE: return "SPACE";
                case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
                case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
                case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
                case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCTRL";
                case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
                case GLFW.GLFW_KEY_RIGHT_ALT: return "RALT";
                case GLFW.GLFW_KEY_TAB: return "TAB";
                case GLFW.GLFW_KEY_CAPS_LOCK: return "CAPS";
                case GLFW.GLFW_KEY_ENTER: return "ENTER";
                case GLFW.GLFW_KEY_BACKSPACE: return "BS";
                case GLFW.GLFW_KEY_ESCAPE: return "ESC";
                case GLFW.GLFW_KEY_UP: return "UP";
                case GLFW.GLFW_KEY_DOWN: return "DOWN";
                case GLFW.GLFW_KEY_LEFT: return "LEFT";
                case GLFW.GLFW_KEY_RIGHT: return "RIGHT";
                case GLFW.GLFW_KEY_PAGE_UP: return "PGUP";
                case GLFW.GLFW_KEY_PAGE_DOWN: return "PGDN";
                case GLFW.GLFW_KEY_HOME: return "HOME";
                case GLFW.GLFW_KEY_END: return "END";
                case GLFW.GLFW_KEY_INSERT: return "INS";
                case GLFW.GLFW_KEY_DELETE: return "DEL";
                case GLFW.GLFW_KEY_KP_DECIMAL: return "NUM.";
                case GLFW.GLFW_KEY_KP_DIVIDE: return "NUM/";
                case GLFW.GLFW_KEY_KP_MULTIPLY: return "NUM*";
                case GLFW.GLFW_KEY_KP_SUBTRACT: return "NUM-";
                case GLFW.GLFW_KEY_KP_ADD: return "NUM+";
                case GLFW.GLFW_KEY_KP_ENTER: return "NUM_ENTER";
                case GLFW.GLFW_KEY_KP_EQUAL: return "NUM=";
                case GLFW.GLFW_KEY_GRAVE_ACCENT: return "`";
                case GLFW.GLFW_KEY_MINUS: return "-";
                case GLFW.GLFW_KEY_EQUAL: return "=";
                case GLFW.GLFW_KEY_LEFT_BRACKET: return "[";
                case GLFW.GLFW_KEY_RIGHT_BRACKET: return "]";
                case GLFW.GLFW_KEY_SEMICOLON: return ";";
                case GLFW.GLFW_KEY_APOSTROPHE: return "'";
                case GLFW.GLFW_KEY_COMMA: return ",";
                case GLFW.GLFW_KEY_PERIOD: return ".";
                case GLFW.GLFW_KEY_SLASH: return "/";
                case GLFW.GLFW_KEY_BACKSLASH: return "\\";
            }

            if (key.method_1442() == class_3675.class_307.field_1672) {
                if (code == 0) return "LMB";
                if (code == 1) return "RMB";
                if (code == 2) return "MMB";
                return "M" + (code + 1);
            }

            String transKey = key.method_1441();
            if (transKey != null) {
                int lastDot = transKey.lastIndexOf('.');
                if (lastDot >= 0 && lastDot < transKey.length() - 1) {
                    String sub = transKey.substring(lastDot + 1);
                    if (sub.length() == 1) {
                        return sub.toUpperCase();
                    }
                }
            }

            class_2561 keyText = keyBinding.method_16007();
            if (keyText != null) {
                String name = keyText.getString();
                if (name != null && !name.isEmpty()) {
                    return name.toUpperCase();
                }
            }
        } catch (Throwable ignored) {}
        return "F";
    }

    public static void loadConfig() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) {
                    config = loaded;
                    lastConfigModified = CONFIG_FILE.lastModified();
                    return;
                }
            } catch (Throwable ignored) {}
        }
        config = new ModConfig();
        saveConfig();
    }

    public static void saveConfig() {
        try {
            File parent = CONFIG_FILE.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(config, writer);
            }
            lastConfigModified = CONFIG_FILE.lastModified();
        } catch (Throwable ignored) {}
    }

    private static boolean isTearable(class_1799 stack) {
        if (stack == null || stack.method_7960()) return false;
        class_1792 item = stack.method_7909();
        if (item == null) return false;
        String name = item.method_7876();
        if (name == null) return false;
        name = name.toLowerCase();
        return name.contains("leather_helmet") ||
               name.contains("leather_chestplate") ||
               name.contains("leather_leggings") ||
               name.contains("leather_boots");
    }

    private static boolean isSplintCraftable(class_1799 main, class_1799 off) {
        if (main == null || off == null || main.method_7960() || off.method_7960()) return false;
        class_1792 mItem = main.method_7909();
        class_1792 oItem = off.method_7909();
        if (mItem == null || oItem == null) return false;
        String mName = mItem.method_7876();
        String oName = oItem.method_7876();
        if (mName == null || oName == null) return false;
        mName = mName.toLowerCase();
        oName = oName.toLowerCase();
        return (mName.contains("candy_medicine.rag") && oName.contains("candy_medicine.bandage")) ||
               (mName.contains("candy_medicine.bandage") && oName.contains("candy_medicine.rag"));
    }
}
