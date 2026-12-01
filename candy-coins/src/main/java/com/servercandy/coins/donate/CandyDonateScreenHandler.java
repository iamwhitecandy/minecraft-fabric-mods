package com.servercandy.coins.donate;

import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.api.CandyApiClient;
import com.servercandy.coins.database.CandyDatabaseConfigLoader;
import com.servercandy.coins.kit.CandyKitManager;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.*;

public class CandyDonateScreenHandler extends GenericContainerScreenHandler {
    private final ServerPlayerEntity player;
    private final Inventory shopInventory;
    private int currentBalance;
    private boolean isPurchasing = false;

    public enum Category {
        MAIN,
        PRIVILEGES,
        KITS,
        WEAPONS,
        AMMO,
        ARMOR,
        FOOD,
        MEDICINE,
        VEHICLES
    }

    private Category currentCategory = Category.MAIN;

    public static class DonateProduct {
        public final String id;
        public final String name;
        public final int cost;
        public final ItemStack displayIcon;
        public final List<String> description;
        public final ProductAction action;

        public interface ProductAction {
            void execute(ServerPlayerEntity player);
        }

        public DonateProduct(String id, String name, int cost, ItemStack displayIcon, List<String> description, ProductAction action) {
            this.id = id;
            this.name = name;
            this.cost = cost;
            this.displayIcon = displayIcon;
            this.description = description;
            this.action = action;
        }
    }

    private final Map<Category, List<DonateProduct>> categoryProducts = new LinkedHashMap<>();

    public CandyDonateScreenHandler(int syncId, PlayerInventory playerInventory, ServerPlayerEntity player, int initialBalance) {
        this(syncId, playerInventory, new SimpleInventory(54), player, initialBalance);
    }

    public CandyDonateScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, ServerPlayerEntity player, int initialBalance) {
        super(ScreenHandlerType.GENERIC_9X6, syncId, playerInventory, inventory, 6);
        this.player = player;
        this.shopInventory = inventory;
        this.currentBalance = initialBalance;

        initCatalog();
        renderCurrentView();
    }

    public void updateBalance(int balance) {
        this.currentBalance = balance;
        renderCurrentView();
        sendContentUpdates();
    }

    private void initCatalog() {
        categoryProducts.clear();

        List<DonateProduct> privs = new ArrayList<>();
        privs.add(new DonateProduct(
                "vip_30d",
                "§a§lСтатус [VIP] (30 дней)",
                100,
                new ItemStack(Items.GOLDEN_HELMET),
                List.of(
                        "§7Привилегия VIP на 30 дней.",
                        " ",
                        "§fВозможности:",
                        "§7• Префикс §a[VIP] §7в табе и чате",
                        "§7• Доступ к набору §e/kit vip §7(раз в 24ч)",
                        "§7• Доступ к набору §e/kit starter §7(раз в 1ч)",
                        "§7• Лимит точек дома: §e1 точка (/sethome)",
                        "§7• Приоритет при входе на сервер",
                        " "
                ),
                p -> grantLuckPermsGroup(p, "vip", "30d", "§a[VIP]")
        ));
        privs.add(new DonateProduct(
                "premium_30d",
                "§b§lСтатус [PREMIUM] (30 дней)",
                250,
                new ItemStack(Items.DIAMOND_HELMET),
                List.of(
                        "§7Привилегия PREMIUM на 30 дней.",
                        " ",
                        "§fВозможности:",
                        "§7• Префикс §b[PREMIUM] §7в табе и чате",
                        "§7• Доступ к набору §e/kit premium §7(раз в 24ч)",
                        "§7• Доступ к наборам §e/kit vip §7и §e/kit medic",
                        "§7• Лимит точек дома: §e2 точки (/sethome)",
                        "§7• Увеличенный лимит хранилища в сейвзоне",
                        " "
                ),
                p -> grantLuckPermsGroup(p, "premium", "30d", "§b[PREMIUM]")
        ));
        privs.add(new DonateProduct(
                "deluxe_30d",
                "§6§lСтатус [DELUXE] (30 дней)",
                500,
                new ItemStack(Items.NETHERITE_HELMET),
                List.of(
                        "§7Максимальный статус элиты DELUXE на 30 дней.",
                        " ",
                        "§fВозможности:",
                        "§7• Престижный префикс §6[DELUXE] §7в табе и чате",
                        "§7• Доступ ко ВСЕМ наборам (/kit deluxe, premium, vip, medic, starter)",
                        "§7• Лимит точек дома: §e3 точки (/sethome)",
                        "§7• Максимальный слот в гараже и сейфе",
                        "§7• Эксклюзивные скидки и бонусы",
                        " "
                ),
                p -> grantLuckPermsGroup(p, "deluxe", "30d", "§6[DELUXE]")
        ));
        categoryProducts.put(Category.PRIVILEGES, privs);

        List<DonateProduct> kits = new ArrayList<>();
        kits.add(new DonateProduct(
                "bundle_starter",
                "§a§lНабор «Новичок» (Мгновенно)",
                15,
                new ItemStack(Items.CHEST),
                List.of(
                        "§7Мгновенная выдача набора выжившего без кулдауна.",
                        "§7Бинты x4, шины x2, тушенка, топор, Glock 17 + патроны.",
                        " "
                ),
                p -> CandyKitManager.getInstance().deliverKitItems(p, "starter")
        ));
        kits.add(new DonateProduct(
                "bundle_medic",
                "§d§lНабор «Полевой Медик»",
                25,
                getItem("candy_medicine", "morphine", Items.POTION, 1),
                List.of(
                        "§7Полный медицинский комплект полевой реанимации.",
                        "§7Морфин x4, стерильные бинты x10, шины x4, рюкзак.",
                        " "
                ),
                p -> CandyKitManager.getInstance().deliverKitItems(p, "medic")
        ));
        kits.add(new DonateProduct(
                "bundle_assault",
                "§c§lНабор «Штурмовик»",
                50,
                getItem("pointblank", "ak74", Items.BOW, 1),
                List.of(
                        "§7Полная боевая экипировка для штурма городов.",
                        "§7Автомат АК-74, 90 патронов 5.45, тактическая броня, медицина.",
                        " "
                ),
                p -> CandyKitManager.getInstance().deliverKitItems(p, "premium")
        ));
        kits.add(new DonateProduct(
                "bundle_sniper",
                "§e§lНабор «Снайпер»",
                60,
                getItem("pointblank", "l96a1", Items.CROSSBOW, 1),
                List.of(
                        "§7Дальнобойный комплект для засад и охоты.",
                        "§7Винтовка L96A1 (AWP), 30 патронов 7.62x51, Glock 17, медицина.",
                        " "
                ),
                p -> CandyKitManager.getInstance().deliverKitItems(p, "deluxe")
        ));
        categoryProducts.put(Category.KITS, kits);

        List<DonateProduct> weapons = new ArrayList<>();
        weapons.add(new DonateProduct("gun_ak74", "§a§lАК-74 (5.45x39)", 35, getItem("pointblank", "ak74", Items.BOW, 1),
                List.of("§7Советский надежный автомат.", "§7Калибр: 5.45x39 мм"), p -> giveItem(p, "pointblank", "ak74", Items.BOW, 1)));
        weapons.add(new DonateProduct("gun_ak47", "§a§lАК-47 (7.62x39)", 40, getItem("pointblank", "ak47", Items.BOW, 1),
                List.of("§7Высокий останавливающий урон.", "§7Калибр: 7.62x39 мм"), p -> giveItem(p, "pointblank", "ak47", Items.BOW, 1)));
        weapons.add(new DonateProduct("gun_m16a1", "§b§lM16A1 (5.56x45)", 35, getItem("pointblank", "m16a1", Items.BOW, 1),
                List.of("§7Высокая точность и темп огня.", "§7Калибр: 5.56x45 NATO"), p -> giveItem(p, "pointblank", "m16a1", Items.BOW, 1)));
        weapons.add(new DonateProduct("gun_g36c", "§b§lG36C (5.56x45)", 45, getItem("pointblank", "g36c", Items.BOW, 1),
                List.of("§7Компактный штурмовой карабин.", "§7Калибр: 5.56x45 NATO"), p -> giveItem(p, "pointblank", "g36c", Items.BOW, 1)));
        weapons.add(new DonateProduct("gun_l96a1", "§e§lСнайперка L96A1 (AWP)", 55, getItem("pointblank", "l96a1", Items.CROSSBOW, 1),
                List.of("§7Легендарная крупнокалиберная винтовка.", "§7Ваншот на дальних дистанциях."), p -> giveItem(p, "pointblank", "l96a1", Items.CROSSBOW, 1)));
        weapons.add(new DonateProduct("gun_m870", "§6§lДробовик M870", 25, getItem("pointblank", "m870", Items.BOW, 1),
                List.of("§7Помповый дробовик 12 калибра.", "§7Идеален для зачистки зданий."), p -> giveItem(p, "pointblank", "m870", Items.BOW, 1)));
        weapons.add(new DonateProduct("gun_mp5", "§b§lПистолет-пулемет MP5", 25, getItem("pointblank", "mp5", Items.BOW, 1),
                List.of("§7Легкий и точный ПП под 9mm.", "§7Низкая отдача."), p -> giveItem(p, "pointblank", "mp5", Items.BOW, 1)));
        weapons.add(new DonateProduct("gun_glock", "§7§lПистолет Glock 17", 15, getItem("pointblank", "glock17", Items.IRON_SWORD, 1),
                List.of("§7Базовый пистолет самообороны.", "§7Калибр: 9x19 mm"), p -> giveItem(p, "pointblank", "glock17", Items.IRON_SWORD, 1)));
        weapons.add(new DonateProduct("gun_m1911", "§7§lПистолет M1911A1", 15, getItem("pointblank", "m1911a1", Items.IRON_SWORD, 1),
                List.of("§7Тяжелый пистолет под .45 ACP.", "§7Мощный убойный калибр."), p -> giveItem(p, "pointblank", "m1911a1", Items.IRON_SWORD, 1)));
        categoryProducts.put(Category.WEAPONS, weapons);

        List<DonateProduct> ammo = new ArrayList<>();
        ammo.add(new DonateProduct("ammo_545", "§e§lПатроны 5.45x39 (90 шт.)", 12, getItem("pointblank", "ammo545", CandyCoinsMod.IRON_COIN, 90),
                List.of("§7Для АК-74, АКС-74У."), p -> giveItem(p, "pointblank", "ammo545", CandyCoinsMod.IRON_COIN, 90)));
        ammo.add(new DonateProduct("ammo_556", "§e§lПатроны 5.56x45 (90 шт.)", 12, getItem("pointblank", "ammo556", CandyCoinsMod.IRON_COIN, 90),
                List.of("§7Для M16A1, G36C, M4A1."), p -> giveItem(p, "pointblank", "ammo556", CandyCoinsMod.IRON_COIN, 90)));
        ammo.add(new DonateProduct("ammo_762", "§e§lПатроны 7.62x39 (90 шт.)", 15, getItem("pointblank", "ammo762", CandyCoinsMod.IRON_COIN, 90),
                List.of("§7Для АК-47, СКС."), p -> giveItem(p, "pointblank", "ammo762", CandyCoinsMod.IRON_COIN, 90)));
        ammo.add(new DonateProduct("ammo_9mm", "§e§lПатроны 9x19mm (128 шт.)", 10, getItem("pointblank", "ammo9mm", CandyCoinsMod.IRON_COIN, 128),
                List.of("§7Для Glock 17, MP5."), p -> giveItem(p, "pointblank", "ammo9mm", CandyCoinsMod.IRON_COIN, 128)));
        ammo.add(new DonateProduct("ammo_762x51", "§e§lПатроны 7.62x51 (.308 Win, 40 шт.)", 15, getItem("pointblank", "ammo762x51", CandyCoinsMod.IRON_COIN, 40),
                List.of("§7Снайперский калибр для L96A1 (AWP)."), p -> giveItem(p, "pointblank", "ammo762x51", CandyCoinsMod.IRON_COIN, 40)));
        ammo.add(new DonateProduct("ammo_12g", "§e§lДробь 12 Gauge (48 шт.)", 10, getItem("pointblank", "ammo12gauge", CandyCoinsMod.IRON_COIN, 48),
                List.of("§7Для дробовика M870."), p -> giveItem(p, "pointblank", "ammo12gauge", CandyCoinsMod.IRON_COIN, 48)));
        ammo.add(new DonateProduct("ammo_45acp", "§e§lПатроны .45 ACP (64 шт.)", 10, getItem("pointblank", "ammo45acp", CandyCoinsMod.IRON_COIN, 64),
                List.of("§7Для M1911A1."), p -> giveItem(p, "pointblank", "ammo45acp", CandyCoinsMod.IRON_COIN, 64)));
        categoryProducts.put(Category.AMMO, ammo);

        List<DonateProduct> armor = new ArrayList<>();
        armor.add(new DonateProduct("set_tactical", "§b§lКомплект Тактической Брони", 45, new ItemStack(Items.DIAMOND_CHESTPLATE),
                List.of("§7Полный военный комплект: шлем, жилет, штаны, ботинки."), p -> {
            p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_HELMET));
            p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_CHESTPLATE));
            p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_LEGGINGS));
            p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_BOOTS));
        }));
        armor.add(new DonateProduct("set_heavy", "§6§lТяжелый Комплект Спецназа", 75, new ItemStack(Items.NETHERITE_CHESTPLATE),
                List.of("§7Максимальная защита от пуль крупного калибра и осколков."), p -> {
            p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_HELMET));
            p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_CHESTPLATE));
            p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_LEGGINGS));
            p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_BOOTS));
        }));
        armor.add(new DonateProduct("set_hazmat", "§e§lКостюм Химзащиты (Полный)", 40, new ItemStack(Items.GOLDEN_CHESTPLATE),
                List.of("§7Полный изолирующий комплект химзащиты и радиационной безопасности."), p -> {
            p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_HELMET));
            p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_CHESTPLATE));
            p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_LEGGINGS));
            p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_BOOTS));
        }));

        armor.add(new DonateProduct("armor_helm_tac", "§bТактический шлем", 15, new ItemStack(Items.DIAMOND_HELMET),
                List.of("§7Защита головы от пуль."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_HELMET))));
        armor.add(new DonateProduct("armor_vest_tac", "§bТактический бронежилет", 18, new ItemStack(Items.DIAMOND_CHESTPLATE),
                List.of("§7Защита торса от пуль."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_CHESTPLATE))));
        armor.add(new DonateProduct("armor_legs_tac", "§bТактические штаны", 16, new ItemStack(Items.DIAMOND_LEGGINGS),
                List.of("§7Тактические штаны с кевларовыми вставками."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_LEGGINGS))));
        armor.add(new DonateProduct("armor_boots_tac", "§bТактические ботинки", 12, new ItemStack(Items.DIAMOND_BOOTS),
                List.of("§7Армейская усиленная обувь."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.DIAMOND_BOOTS))));

        armor.add(new DonateProduct("bp_large", "§6§lБольшой Военный Рюкзак", 30, getItem("backpack", "large_backpack", Items.CHEST, 1),
                List.of("§7Максимальный размер инвентаря (+3 ряда слотов)."), p -> giveItem(p, "backpack", "large_backpack", Items.CHEST, 1)));
        armor.add(new DonateProduct("bp_medium", "§b§lТактический Рюкзак (Средний)", 18, getItem("backpack", "medium_backpack", Items.CHEST, 1),
                List.of("§7Удобный армейский рюкзак (+2 ряда слотов)."), p -> giveItem(p, "backpack", "medium_backpack", Items.CHEST, 1)));
        armor.add(new DonateProduct("bp_small", "§a§lПоходный Рюкзак (Малый)", 10, getItem("backpack", "small_backpack", Items.CHEST, 1),
                List.of("§7Компактный рюкзак выжившего (+1 ряд слотов)."), p -> giveItem(p, "backpack", "small_backpack", Items.CHEST, 1)));

        armor.add(new DonateProduct("armor_helm_heavy", "§6Тяжелый шлем спецназа", 25, new ItemStack(Items.NETHERITE_HELMET),
                List.of("§7Шлем с бронезабралом и максимальной защитой."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_HELMET))));
        armor.add(new DonateProduct("armor_vest_heavy", "§6Тяжелый бронежилет спецназа", 35, new ItemStack(Items.NETHERITE_CHESTPLATE),
                List.of("§7Тяжелая бронепластина."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_CHESTPLATE))));
        armor.add(new DonateProduct("armor_legs_heavy", "§6Тяжелые штаны спецназа", 30, new ItemStack(Items.NETHERITE_LEGGINGS),
                List.of("§7Тяжелая круговая защита ног."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_LEGGINGS))));
        armor.add(new DonateProduct("armor_boots_heavy", "§6Тяжелые ботинки спецназа", 22, new ItemStack(Items.NETHERITE_BOOTS),
                List.of("§7Тяжелые штурмовые ботинки спецназа."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.NETHERITE_BOOTS))));

        armor.add(new DonateProduct("armor_helm_hazmat", "§eШлем химзащиты", 12, new ItemStack(Items.GOLDEN_HELMET),
                List.of("§7Герметичный шлем с фильтрацией воздуха."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_HELMET))));
        armor.add(new DonateProduct("armor_vest_hazmat", "§eКостюм химзащиты", 16, new ItemStack(Items.GOLDEN_CHESTPLATE),
                List.of("§7Плотный защитный костюм от радиации и токсинов."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_CHESTPLATE))));
        armor.add(new DonateProduct("armor_legs_hazmat", "§eШтаны химзащиты", 14, new ItemStack(Items.GOLDEN_LEGGINGS),
                List.of("§7Герметичные изолирующие штаны."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_LEGGINGS))));
        armor.add(new DonateProduct("armor_boots_hazmat", "§eБотинки химзащиты", 10, new ItemStack(Items.GOLDEN_BOOTS),
                List.of("§7Специальные изолирующие резиновые сапоги."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_BOOTS))));
        categoryProducts.put(Category.ARMOR, armor);

        List<DonateProduct> food = new ArrayList<>();
        food.add(new DonateProduct("food_mre", "§e§lАрмейский Сухпаек (MRE, 8 шт.)", 10, createNamedItem(Items.GOLDEN_CARROT, 8, "§eАрмейский сухпаек (MRE)", List.of()),
                List.of("§7Восстанавливает максимальное количество сытости."), p -> p.getInventory().offerOrDrop(createNamedItem(Items.GOLDEN_CARROT, 8, "§eАрмейский сухпаек (MRE)", List.of()))));
        food.add(new DonateProduct("food_beef", "§6§lГовяжья Тушенка (12 банок)", 8, createNamedItem(Items.COOKED_BEEF, 12, "§6Говяжья тушенка", List.of()),
                List.of("§7Классическая питательная армейская тушенка."), p -> p.getInventory().offerOrDrop(createNamedItem(Items.COOKED_BEEF, 12, "§6Говяжья тушенка", List.of()))));
        food.add(new DonateProduct("food_bread", "§e§lАрмейские Сухари / Хлеб (16 шт.)", 5, createNamedItem(Items.BREAD, 16, "§eАрмейские сухари", List.of()),
                List.of("§7Сытный долгохранящийся хлеб."), p -> p.getInventory().offerOrDrop(createNamedItem(Items.BREAD, 16, "§eАрмейские сухари", List.of()))));
        food.add(new DonateProduct("food_berry_juice", "§c§lЯгодный Морс (6 бут.)", 5, getItem("toughasnails", "sweet_berry_juice", Items.POTION, 6),
                List.of("§7Освежающий натуральный морс, утоляет жажду."), p -> giveItem(p, "toughasnails", "sweet_berry_juice", Items.POTION, 6)));
        food.add(new DonateProduct("food_snack", "§d§lШоколадный Батончик (8 шт.)", 6, createNamedItem(Items.COOKIE, 8, "§dЭнергетический батончик", List.of()),
                List.of("§7Быстро восстанавливает энергию и бег."), p -> p.getInventory().offerOrDrop(createNamedItem(Items.COOKIE, 8, "§dЭнергетический батончик", List.of()))));
        food.add(new DonateProduct("food_apple", "§6§lЗолотой Рацион Выжившего (4 шт.)", 15, new ItemStack(Items.GOLDEN_APPLE, 4),
                List.of("§7Регенерация здоровья и насыщение."), p -> p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_APPLE, 4))));
        categoryProducts.put(Category.FOOD, food);

        List<DonateProduct> med = new ArrayList<>();
        med.add(new DonateProduct("med_morphine_4", "§d§lМорфин (4 шт.)", 15, getItem("candy_medicine", "morphine", Items.POTION, 4),
                List.of("§7Мгновенно снимает боль, восстанавливает бег при переломе."), p -> giveItem(p, "candy_medicine", "morphine", Items.POTION, 4)));
        med.add(new DonateProduct("med_bandage_10", "§a§lСтерильные Бинты (10 шт.)", 8, getItem("candy_medicine", "bandage", Items.PAPER, 10),
                List.of("§7Останавливает смертельное кровотечение."), p -> giveItem(p, "candy_medicine", "bandage", Items.PAPER, 10)));
        med.add(new DonateProduct("med_splint_6", "§e§lМедицинские Шины (6 шт.)", 10, getItem("candy_medicine", "splint", Items.STICK, 6),
                List.of("§7Фиксирует перелом ноги до полного выздоровления."), p -> giveItem(p, "candy_medicine", "splint", Items.STICK, 6)));
        med.add(new DonateProduct("med_kit_full", "§c§lПолевая Аптечка (Все включено)", 25, new ItemStack(Items.CHEST),
                List.of("§7Морфин x4, Бинты x10, Шины x4 в одной коробке."), p -> {
            giveItem(p, "candy_medicine", "morphine", Items.POTION, 4);
            giveItem(p, "candy_medicine", "bandage", Items.PAPER, 10);
            giveItem(p, "candy_medicine", "splint", Items.STICK, 4);
        }));
        categoryProducts.put(Category.MEDICINE, med);

        List<DonateProduct> vehicles = new ArrayList<>();
        vehicles.add(new DonateProduct("car_offroad", "§a§lВнедорожник DayZ Offroader", 80, getItem("candy_car", "dayz_car", Items.MINECART, 1),
                List.of("§7Надежный полноприводный внедорожник.", "§7Вмещает 4 пассажиров и багаж."), p -> giveItem(p, "candy_car", "dayz_car", Items.MINECART, 1)));
        vehicles.add(new DonateProduct("car_pickup", "§6§lDayZ Пикап (Pickup)", 90, getItem("candy_car", "car_pickup", Items.CHEST_MINECART, 1),
                List.of("§7Пикап с увеличенным багажником.", "§7Идеален для перевозки лута."), p -> giveItem(p, "candy_car", "car_pickup", Items.CHEST_MINECART, 1)));
        vehicles.add(new DonateProduct("car_hatch", "§b§lDayZ Хэтчбек (Hatchback)", 70, getItem("candy_car", "car_hatchback", Items.MINECART, 1),
                List.of("§7Быстрый и экономичный городской авто."), p -> giveItem(p, "candy_car", "car_hatchback", Items.MINECART, 1)));
        vehicles.add(new DonateProduct("car_fuel", "§e§lКанистра топлива (полная)", 10, getItem("candy_car", "fuel_canister", Items.LAVA_BUCKET, 1),
                List.of("§720 литров бензина для заправки техники."), p -> giveItem(p, "candy_car", "fuel_canister", Items.LAVA_BUCKET, 1)));
        categoryProducts.put(Category.VEHICLES, vehicles);
    }

    private void renderCurrentView() {
        ItemStack filler = createNamedItem(Items.GRAY_STAINED_GLASS_PANE, 1, " ", List.of());
        for (int i = 0; i < 54; i++) {
            shopInventory.setStack(i, filler.copy());
        }

        String bot = CandyDatabaseConfigLoader.get().telegramBotUsername;
        if (bot == null || bot.isBlank()) bot = "YOUR_TELEGRAM_BOT";

        ItemStack balanceItem = createNamedItem(
                Items.PLAYER_HEAD,
                1,
                "§6§lВаш Баланс: §e§l" + currentBalance + " §6🍬",
                List.of(
                        "§7Игрок: §f" + player.getName().getString(),
                        "§7Баланс аккаунта: §e§l" + currentBalance + " §6🍬 (Candy Coins)",
                        " ",
                        "§7Пополнить баланс в Telegram: §a@" + bot,
                        "§7Либо на сайте: §bhttps://your-domain.example.com"
                )
        );
        shopInventory.setStack(4, balanceItem);

        if (currentCategory == Category.MAIN) {
            renderMainMenu();
        } else {
            renderSubCategory(currentCategory);
        }
    }

    private void renderMainMenu() {
        shopInventory.setStack(10, createCategoryItem("minecraft", "netherite_helmet", Items.NETHERITE_HELMET,
                "§6§l👑 Донат-Статусы",
                List.of("§7Привилегии VIP, PREMIUM, DELUXE на 30 дней.", "§7Префиксы, доступ к китам и бонусы.", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        shopInventory.setStack(12, createCategoryItem("minecraft", "chest", Items.CHEST,
                "§a§l🎁 Боевые Наборы (Киты)",
                List.of("§7Мгновенная покупка готовых комплектов лута.", "§7Штурмовик, Снайпер, Медик и Новичок.", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        shopInventory.setStack(14, createCategoryItem("pointblank", "ak47", Items.BOW,
                "§c§l🔫 Оружие (Point Blank)",
                List.of("§7Автоматы, снайперки, дробовики Point Blank.", "§7АК-74, АК-47, M16A1, G36C, AWP (L96A1).", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        shopInventory.setStack(16, createCategoryItem("pointblank", "ammo545", CandyCoinsMod.IRON_COIN,
                "§e§l🎯 Боеприпасы (Патроны)",
                List.of("§7Патроны всех калибров: 5.45, 5.56, 7.62, 9mm, .308.", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        shopInventory.setStack(28, createCategoryItem("backpack", "large_backpack", Items.DIAMOND_CHESTPLATE,
                "§b§l🛡️ Броня и Рюкзаки",
                List.of("§7Тактическая и тяжелая броня спецназа, рюкзаки.", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        shopInventory.setStack(30, createCategoryItem("minecraft", "cooked_beef", Items.COOKED_BEEF,
                "§6§l🍞 Еда и Напитки DayZ",
                List.of("§7Армейские сухпайки MRE, тушенка, вода.", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        shopInventory.setStack(32, createCategoryItem("candy_medicine", "morphine", Items.POTION,
                "§d§l💉 Медикаменты и Шины",
                List.of("§7Морфин, стерильные бинты, медицинские шины.", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        shopInventory.setStack(34, createCategoryItem("candy_car", "dayz_car", Items.MINECART,
                "§a§l🚗 Транспорт DayZ",
                List.of("§7Внедорожники, пикапы, хэтчбеки и топливо.", " ", "§e▸ Нажмите, чтобы открыть раздел")));

        ItemStack infoBook = createNamedItem(
                Items.BOOK,
                1,
                "§e§lИнформация о сервере",
                List.of(
                        "§7Все покупки проводятся в Candy Coins (🍬).",
                        "§fКоманды в чате:",
                        "§b/donate §7- открыть донат-магазин",
                        "§b/kit §7- бесплатные ежедневные наборы",
                        "§b/warp safezone §7- телепорт в сейвзону",
                        "§b/home §7- телепорт домой"
                )
        );
        shopInventory.setStack(49, infoBook);
    }

    private void renderSubCategory(Category cat) {
        ItemStack backButton = createNamedItem(
                Items.ARROW,
                1,
                "§c§l⬅ Назад в Главное Меню",
                List.of("§7Вернуться к выбору категорий")
        );
        backButton.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        shopInventory.setStack(0, backButton);

        List<DonateProduct> products = categoryProducts.getOrDefault(cat, Collections.emptyList());
        int[] availableSlots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };

        for (int i = 0; i < products.size() && i < availableSlots.length; i++) {
            DonateProduct p = products.get(i);
            int slot = availableSlots[i];

            List<String> lore = new ArrayList<>(p.description);
            lore.add("§fСтоимость: §e§l" + p.cost + " §6🍬");
            lore.add(" ");

            boolean canAfford = currentBalance >= p.cost;
            if (canAfford) {
                lore.add("§a▸ Нажмите ЛКМ, чтобы купить");
            } else {
                lore.add("§c✖ Недостаточно средств (нужно еще " + (p.cost - currentBalance) + " 🍬)");
            }

            ItemStack item = p.displayIcon.copy();
            item.set(DataComponentTypes.CUSTOM_NAME, Text.literal(p.name));
            List<Text> textLore = lore.stream().<Text>map(Text::literal).toList();
            item.set(DataComponentTypes.LORE, new LoreComponent(textLore));

            if (canAfford) {
                item.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            }

            shopInventory.setStack(slot, item);
        }
    }

    private static ItemStack createCategoryItem(String namespace, String path, Item fallback, String name, List<String> lore) {
        ItemStack stack = getItem(namespace, path, fallback, 1);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name));
        List<Text> textLore = lore.stream().<Text>map(Text::literal).toList();
        stack.set(DataComponentTypes.LORE, new LoreComponent(textLore));
        stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clickPlayer) {
        if (slotIndex >= 0 && slotIndex < 54 && clickPlayer instanceof ServerPlayerEntity serverPlayer) {
            if (currentCategory == Category.MAIN) {
                handleMainMenuClick(slotIndex);
            } else {
                handleSubCategoryClick(slotIndex, serverPlayer);
            }
            sendContentUpdates();
            return;
        }

        if (actionType == SlotActionType.QUICK_MOVE) {
            return;
        }

        super.onSlotClick(slotIndex, button, actionType, clickPlayer);
    }

    private void handleMainMenuClick(int slot) {
        switch (slot) {
            case 10 -> { currentCategory = Category.PRIVILEGES; renderCurrentView(); }
            case 12 -> { currentCategory = Category.KITS; renderCurrentView(); }
            case 14 -> { currentCategory = Category.WEAPONS; renderCurrentView(); }
            case 16 -> { currentCategory = Category.AMMO; renderCurrentView(); }
            case 28 -> { currentCategory = Category.ARMOR; renderCurrentView(); }
            case 30 -> { currentCategory = Category.FOOD; renderCurrentView(); }
            case 32 -> { currentCategory = Category.MEDICINE; renderCurrentView(); }
            case 34 -> { currentCategory = Category.VEHICLES; renderCurrentView(); }
        }
    }

    private void handleSubCategoryClick(int slot, ServerPlayerEntity serverPlayer) {
        if (slot == 0 || slot == 49) {
            currentCategory = Category.MAIN;
            renderCurrentView();
            return;
        }

        List<DonateProduct> products = categoryProducts.getOrDefault(currentCategory, Collections.emptyList());
        int[] availableSlots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };

        for (int i = 0; i < products.size() && i < availableSlots.length; i++) {
            if (slot == availableSlots[i] && !isPurchasing) {
                DonateProduct product = products.get(i);
                executePurchase(serverPlayer, product);
                return;
            }
        }
    }

    private void executePurchase(ServerPlayerEntity player, DonateProduct product) {
        if (currentBalance < product.cost) {
            player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.0f);
            player.sendMessage(Text.literal("§c✖ Недостаточно средств для покупки " + product.name + "§c! Требуется: §e" + product.cost + " §6🍬"), false);
            return;
        }

        isPurchasing = true;
        String username = player.getName().getString();
        String txId = "tx_don_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        player.sendMessage(Text.literal("§7[ServerCandy] Обработка покупки..."), true);

        CandyApiClient.getInstance().purchaseAsync(username, product.id, product.cost, txId).thenAccept(res -> {
            player.getServer().execute(() -> {
                isPurchasing = false;
                if (player.isDisconnected()) return;

                if (res.success) {
                    this.currentBalance = res.newBalance;
                    product.action.execute(player);

                    player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    player.sendMessage(Text.literal("§a✔ Вы успешно приобрели " + product.name + "§a!"), false);
                    player.sendMessage(Text.literal("§7Списано: §e" + product.cost + " §6🍬 §8| §7Остаток на балансе: §e§l" + this.currentBalance + " §6🍬"), false);

                    renderCurrentView();
                    sendContentUpdates();
                } else {
                    player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.8f, 1.0f);
                    player.sendMessage(Text.literal("§c✖ Ошибка покупки: " + res.error), false);
                }
            });
        });
    }

    private static void grantLuckPermsGroup(ServerPlayerEntity player, String group, String duration, String displayName) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        String username = player.getName().getString();
        String cmd = "lp user " + username + " parent addtemp " + group + " " + duration;
        server.getCommandManager().executeWithPrefix(server.getCommandSource(), cmd);

        player.sendMessage(Text.literal("§6§l[ServerCandy] §aПоздравляем! Вам выдан статус " + displayName + " §aна " + duration + "!"), false);
        server.getPlayerManager().broadcast(
                Text.literal("§8[§6ServerCandy§8] §eИгрок §f" + username + " §eприобрел статус " + displayName + " §eна " + duration + "! Поздравляем!"),
                false
        );
    }

    private static void giveItem(ServerPlayerEntity player, String namespace, String path, Item fallback, int count) {
        ItemStack stack = getItem(namespace, path, fallback, count);
        com.servercandy.coins.util.BackpackHelper.deliverOrEquip(player, stack);
    }

    private static ItemStack getItem(String namespace, String path, Item fallback, int count) {
        try {
            Identifier id = Identifier.of(namespace, path);
            if (Registries.ITEM.containsId(id)) {
                Item item = Registries.ITEM.get(id);
                if (item != null && item != Items.AIR) {
                    return new ItemStack(item, count);
                }
            }
        } catch (Throwable ignored) {}
        return new ItemStack(fallback, count);
    }

    private static ItemStack createNamedItem(Item item, int count, String name, List<String> lore) {
        ItemStack stack = new ItemStack(item, count);
        if (name != null) {
            stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name));
        }
        if (lore != null && !lore.isEmpty()) {
            List<Text> textLore = lore.stream().<Text>map(Text::literal).toList();
            stack.set(DataComponentTypes.LORE, new LoreComponent(textLore));
        }
        return stack;
    }
}
