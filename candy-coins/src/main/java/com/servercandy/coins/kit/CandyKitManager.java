package com.servercandy.coins.kit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.util.LuckPermsHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages DayZ Kits, cooldown persistence, LuckPerms permissions,
 * and delivery of items to players.
 */
public class CandyKitManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyKits");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final CandyKitManager INSTANCE = new CandyKitManager();

    private final Map<String, CandyKit> registeredKits = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Long>> playerCooldowns = new ConcurrentHashMap<>();
    private Path cooldownsPath;

    public static CandyKitManager getInstance() {
        return INSTANCE;
    }

    private CandyKitManager() {
    }

    public void init() {
        try {
            cooldownsPath = FabricLoader.getInstance().getConfigDir().resolve("candy_kits_cooldowns.json");
            loadCooldowns();
        } catch (Throwable t) {
            LOGGER.error("[CandyKits] Failed to set cooldowns path: {}", t.getMessage());
        }

        registerDefaultKits();
        LOGGER.info("[CandyKits] Registered {} default kits.", registeredKits.size());
    }

    public void registerDefaultKits() {
        registeredKits.clear();

        registeredKits.put("starter", new CandyKit(
                "starter",
                "§a§lКит «Новичок»",
                "candy.kit.starter",
                3600L,
                new ItemStack(Items.CHEST),
                List.of(
                        "§7Начальный набор выжившего в Черноруссии.",
                        " ",
                        "§fСодержимое:",
                        "§7• Бинты x4, Шины x2",
                        "§7• Армейская тушенка x4, Сухари x4",
                        "§7• Очищенная вода x2",
                        "§7• Базовый рюкзак x1",
                        "§7• Охотничий топор x1",
                        "§7• Пистолет Glock 17 + 32 патрона 9мм",
                        " ",
                        "§7Перезарядка: §e1 час"
                ),
                List.of(
                        getItem("candy_medicine", "bandage", createNamedItem(Items.PAPER, 4, "§fСтерильный бинт", List.of("§7Останавливает кровотечение"))),
                        getItem("candy_medicine", "splint", createNamedItem(Items.STICK, 2, "§eМедицинская шина", List.of("§7Фиксирует перелом ноги"))),
                        createNamedItem(Items.COOKED_BEEF, 4, "§6Говяжья тушенка", List.of("§7Питательный армейский рацион")),
                        createNamedItem(Items.BREAD, 4, "§eАрмейские сухари", List.of("§7Сухой паек")),
                        new ItemStack(Items.POTION, 2),
                        getItem("backpack", "small_backpack", new ItemStack(Items.LEATHER_CHESTPLATE, 1)),
                        new ItemStack(Items.IRON_AXE, 1),
                        getItem("pointblank", "glock17", new ItemStack(Items.IRON_SWORD, 1)),
                        getItem("pointblank", "ammo9mm", new ItemStack(CandyCoinsMod.IRON_COIN, 32))
                )
        ));

        registeredKits.put("medic", new CandyKit(
                "medic",
                "§d§lКит «Полевой Медик»",
                "candy.kit.medic",
                14400L,
                getItem("candy_medicine", "morphine", new ItemStack(Items.POTION, 1)),
                List.of(
                        "§7Профессиональный полевой медицинский комплект.",
                        " ",
                        "§fСодержимое:",
                        "§7• Морфин x4 (снятие боли и перелома)",
                        "§7• Стерильные бинты x10",
                        "§7• Медицинские шины x4",
                        "§7• Средний рюкзак x1",
                        "§7• Армейская тушенка x4",
                        " ",
                        "§7Перезарядка: §e4 часа"
                ),
                List.of(
                        getItem("candy_medicine", "morphine", createNamedItem(Items.POTION, 4, "§dМорфин (Шприц-тюбик)", List.of("§7Снимает боль и лечит перелом"))),
                        getItem("candy_medicine", "bandage", createNamedItem(Items.PAPER, 10, "§fСтерильный бинт", List.of("§7Останавливает кровотечение"))),
                        getItem("candy_medicine", "splint", createNamedItem(Items.STICK, 4, "§eМедицинская шина", List.of("§7Фиксирует перелом"))),
                        getItem("backpack", "medium_backpack", new ItemStack(Items.LEATHER_CHESTPLATE, 1)),
                        createNamedItem(Items.COOKED_BEEF, 4, "§6Говяжья тушенка", List.of("§7Питательный армейский рацион"))
                )
        ));

        registeredKits.put("vip", new CandyKit(
                "vip",
                "§a§lКит «VIP Выживший»",
                "candy.kit.vip",
                86400L,
                new ItemStack(Items.GOLDEN_HELMET),
                List.of(
                        "§7Ежедневный набор экипировки для обладателей VIP.",
                        " ",
                        "§fСодержимое:",
                        "§7• Дробовик M870 + 32 патрона 12 Gauge",
                        "§7• Пистолет M1911A1 + 32 патрона .45 ACP",
                        "§7• Морфин x2, Бинты x6, Шины x3",
                        "§7• Средний рюкзак x1",
                        "§7• Защитная броня (шлем и бронежилет)",
                        "§7• Армейский паек (тушенка x6, хлеб x6)",
                        "§7• Серебряные монеты x20",
                        " ",
                        "§7Перезарядка: §e24 часа"
                ),
                List.of(
                        getItem("pointblank", "m870", new ItemStack(Items.BOW, 1)),
                        getItem("pointblank", "ammo12gauge", new ItemStack(CandyCoinsMod.IRON_COIN, 32)),
                        getItem("pointblank", "m1911a1", new ItemStack(Items.IRON_SWORD, 1)),
                        getItem("pointblank", "ammo45acp", new ItemStack(CandyCoinsMod.IRON_COIN, 32)),
                        getItem("candy_medicine", "morphine", createNamedItem(Items.POTION, 2, "§dМорфин", List.of())),
                        getItem("candy_medicine", "bandage", createNamedItem(Items.PAPER, 6, "§fСтерильный бинт", List.of())),
                        getItem("candy_medicine", "splint", createNamedItem(Items.STICK, 3, "§eМедицинская шина", List.of())),
                        getItem("backpack", "medium_backpack", new ItemStack(Items.IRON_CHESTPLATE, 1)),
                        new ItemStack(Items.IRON_CHESTPLATE, 1),
                        new ItemStack(Items.IRON_HELMET, 1),
                        createNamedItem(Items.COOKED_BEEF, 6, "§6Говяжья тушенка", List.of()),
                        createNamedItem(Items.BREAD, 6, "§eАрмейские сухари", List.of()),
                        new ItemStack(CandyCoinsMod.SILVER_COIN, 20)
                )
        ));

        registeredKits.put("premium", new CandyKit(
                "premium",
                "§b§lКит «PREMIUM Выживший»",
                "candy.kit.premium",
                86400L,
                new ItemStack(Items.DIAMOND_HELMET),
                List.of(
                        "§7Ежедневный штурмовой арсенал для Premium игроков.",
                        " ",
                        "§fСодержимое:",
                        "§7• Автомат АК-74 + 90 патронов 5.45x39",
                        "§7• Пистолет Glock 17 + 48 патронов 9mm",
                        "§7• Полный тактический комплект брони",
                        "§7• Большой рюкзак x1",
                        "§7• Морфин x3, Бинты x8, Шины x4",
                        "§7• Канистра с бензином",
                        "§7• Сухпаек ИРП x8",
                        "§7• Золотые монеты x5",
                        " ",
                        "§7Перезарядка: §e24 часа"
                ),
                List.of(
                        getItem("pointblank", "ak74", new ItemStack(Items.BOW, 1)),
                        getItem("pointblank", "ammo545", new ItemStack(CandyCoinsMod.IRON_COIN, 90)),
                        getItem("pointblank", "glock17", new ItemStack(Items.IRON_SWORD, 1)),
                        getItem("pointblank", "ammo9mm", new ItemStack(CandyCoinsMod.IRON_COIN, 48)),
                        getItem("backpack", "large_backpack", new ItemStack(Items.DIAMOND_CHESTPLATE, 1)),
                        new ItemStack(Items.DIAMOND_CHESTPLATE, 1),
                        new ItemStack(Items.DIAMOND_HELMET, 1),
                        new ItemStack(Items.DIAMOND_LEGGINGS, 1),
                        new ItemStack(Items.DIAMOND_BOOTS, 1),
                        getItem("candy_medicine", "morphine", createNamedItem(Items.POTION, 3, "§dМорфин", List.of())),
                        getItem("candy_medicine", "bandage", createNamedItem(Items.PAPER, 8, "§fСтерильный бинт", List.of())),
                        getItem("candy_medicine", "splint", createNamedItem(Items.STICK, 4, "§eМедицинская шина", List.of())),
                        getItem("candy_car", "fuel_canister", new ItemStack(Items.LAVA_BUCKET, 1)),
                        createNamedItem(Items.GOLDEN_CARROT, 8, "§eАрмейский сухпаек (MRE)", List.of("§7Высококалорийный рацион")),
                        new ItemStack(CandyCoinsMod.GOLD_COIN, 5)
                )
        ));

        registeredKits.put("deluxe", new CandyKit(
                "deluxe",
                "§6§lКит «DELUXE Элита»",
                "candy.kit.deluxe",
                86400L,
                new ItemStack(Items.NETHERITE_HELMET),
                List.of(
                        "§7Максимальный элитный комплект выживания.",
                        " ",
                        "§fСодержимое:",
                        "§7• Штурмовая винтовка G36C + 120 патронов 5.56x45",
                        "§7• Снайперская винтовка L96A1 (AWP) + 30 патронов 7.62x51",
                        "§7• Полный тяжелый комплект брони спецназа",
                        "§7• Большой военный рюкзак x1",
                        "§7• Полная полевая хирургия: Морфин x5, Бинты x12, Шины x6",
                        "§7• Канистра с топливом",
                        "§7• Сухпаек спецназа x12",
                        "§7• Золотые монеты x10",
                        " ",
                        "§7Перезарядка: §e24 часа"
                ),
                List.of(
                        getItem("pointblank", "g36c", new ItemStack(Items.BOW, 1)),
                        getItem("pointblank", "ammo556", new ItemStack(CandyCoinsMod.IRON_COIN, 120)),
                        getItem("pointblank", "l96a1", new ItemStack(Items.CROSSBOW, 1)),
                        getItem("pointblank", "ammo762x51", new ItemStack(CandyCoinsMod.IRON_COIN, 30)),
                        getItem("backpack", "large_backpack", new ItemStack(Items.NETHERITE_CHESTPLATE, 1)),
                        new ItemStack(Items.NETHERITE_CHESTPLATE, 1),
                        new ItemStack(Items.NETHERITE_HELMET, 1),
                        new ItemStack(Items.NETHERITE_LEGGINGS, 1),
                        new ItemStack(Items.NETHERITE_BOOTS, 1),
                        getItem("candy_medicine", "morphine", createNamedItem(Items.POTION, 5, "§dМорфин", List.of())),
                        getItem("candy_medicine", "bandage", createNamedItem(Items.PAPER, 12, "§fСтерильный бинт", List.of())),
                        getItem("candy_medicine", "splint", createNamedItem(Items.STICK, 6, "§eМедицинская шина", List.of())),
                        getItem("candy_car", "fuel_canister", new ItemStack(Items.LAVA_BUCKET, 1)),
                        createNamedItem(Items.GOLDEN_CARROT, 12, "§6Сухпаек спецназа (ИРП)", List.of("§7Элитный сухой паек")),
                        new ItemStack(CandyCoinsMod.GOLD_COIN, 10)
                )
        ));
    }

    private static ItemStack getItem(String namespace, String path, ItemStack fallback) {
        try {
            Identifier id = Identifier.of(namespace, path);
            if (Registries.ITEM.containsId(id)) {
                Item item = Registries.ITEM.get(id);
                if (item != null && item != Items.AIR) {
                    ItemStack res = new ItemStack(item, fallback.getCount());
                    return res;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    private static ItemStack createNamedItem(Item item, int count, String name, List<String> lore) {
        ItemStack stack = new ItemStack(item, count);
        if (name != null) {
            stack.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME, Text.literal(name));
        }
        if (lore != null && !lore.isEmpty()) {
            List<Text> textLore = lore.stream().<Text>map(Text::literal).toList();
            stack.set(net.minecraft.component.DataComponentTypes.LORE, new net.minecraft.component.type.LoreComponent(textLore));
        }
        return stack;
    }

    public CandyKit getKit(String id) {
        if (id == null) return null;
        return registeredKits.get(id.toLowerCase());
    }

    public Collection<CandyKit> getAllKits() {
        return Collections.unmodifiableCollection(registeredKits.values());
    }

    public boolean canClaim(ServerPlayerEntity player, CandyKit kit) {
        if (player == null || kit == null) return false;
        // OP players bypass cooldowns and permissions
        if (player.hasPermissionLevel(2)) {
            return true;
        }

        if (kit.getPermission() != null && !kit.getPermission().isBlank()) {
            if (!LuckPermsHelper.hasPermission(player, kit.getPermission())) {
                return false;
            }
        }

        long remaining = getRemainingCooldownSeconds(player.getUuid(), kit.getId());
        return remaining <= 0;
    }

    public long getRemainingCooldownSeconds(UUID uuid, String kitId) {
        CandyKit kit = getKit(kitId);
        if (kit == null) return 0;

        Map<String, Long> userCds = playerCooldowns.get(uuid);
        if (userCds == null) return 0;

        Long lastClaim = userCds.get(kit.getId());
        if (lastClaim == null) return 0;

        long now = Instant.now().getEpochSecond();
        long elapsed = now - lastClaim;
        long remaining = kit.getCooldownSeconds() - elapsed;
        return Math.max(0, remaining);
    }

    public enum ClaimResult {
        SUCCESS,
        NOT_FOUND,
        NO_PERMISSION,
        ON_COOLDOWN
    }

    public synchronized ClaimResult claimKit(ServerPlayerEntity player, String kitId) {
        CandyKit kit = getKit(kitId);
        if (kit == null) {
            return ClaimResult.NOT_FOUND;
        }

        boolean isOp = player.hasPermissionLevel(2);

        if (!isOp && kit.getPermission() != null && !kit.getPermission().isBlank()) {
            if (!LuckPermsHelper.hasPermission(player, kit.getPermission())) {
                return ClaimResult.NO_PERMISSION;
            }
        }

        long remaining = getRemainingCooldownSeconds(player.getUuid(), kit.getId());
        if (!isOp && remaining > 0) {
            return ClaimResult.ON_COOLDOWN;
        }

        for (ItemStack item : kit.getItems()) {
            com.servercandy.coins.util.BackpackHelper.deliverOrEquip(player, item);
        }

        // Record cooldown timestamp only for non-OP players
        if (!isOp) {
            playerCooldowns.computeIfAbsent(player.getUuid(), u -> new ConcurrentHashMap<>())
                    .put(kit.getId(), Instant.now().getEpochSecond());
            saveCooldowns();
        }

        player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
        return ClaimResult.SUCCESS;
    }

    /**
     * Forces immediate kit delivery to player (used by donate shop purchases without triggering cooldown).
     */
    public void deliverKitItems(ServerPlayerEntity player, String kitId) {
        CandyKit kit = getKit(kitId);
        if (kit == null) return;
        for (ItemStack item : kit.getItems()) {
            com.servercandy.coins.util.BackpackHelper.deliverOrEquip(player, item);
        }
    }

    public synchronized void resetCooldown(UUID playerUuid, String kitId) {
        if (kitId == null) {
            playerCooldowns.remove(playerUuid);
        } else {
            Map<String, Long> map = playerCooldowns.get(playerUuid);
            if (map != null) {
                map.remove(kitId.toLowerCase());
            }
        }
        saveCooldowns();
    }

    private synchronized void loadCooldowns() {
        if (cooldownsPath == null || !Files.exists(cooldownsPath)) return;
        try {
            String json = Files.readString(cooldownsPath);
            Map<String, Map<String, Long>> raw = GSON.fromJson(json, new TypeToken<Map<String, Map<String, Long>>>(){}.getType());
            if (raw != null) {
                playerCooldowns.clear();
                for (var e : raw.entrySet()) {
                    try {
                        UUID uuid = UUID.fromString(e.getKey());
                        playerCooldowns.put(uuid, new ConcurrentHashMap<>(e.getValue()));
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception e) {
            LOGGER.error("[CandyKits] Failed to load candy_kits_cooldowns.json: {}", e.getMessage());
        }
    }

    private synchronized void saveCooldowns() {
        if (cooldownsPath == null) return;
        try {
            Map<String, Map<String, Long>> raw = new HashMap<>();
            for (var e : playerCooldowns.entrySet()) {
                raw.put(e.getKey().toString(), e.getValue());
            }
            Path temp = cooldownsPath.resolveSibling("candy_kits_cooldowns.json.tmp");
            Files.writeString(temp, GSON.toJson(raw));
            try {
                Files.move(temp, cooldownsPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                Files.move(temp, cooldownsPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            LOGGER.error("[CandyKits] Failed to save candy_kits_cooldowns.json: {}", e.getMessage());
        }
    }

    public static String formatDuration(long seconds) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (hours > 0) {
            return String.format("%d ч. %02d мин.", hours, minutes);
        } else if (minutes > 0) {
            return String.format("%d мин. %02d сек.", minutes, secs);
        } else {
            return String.format("%d сек.", secs);
        }
    }
}
