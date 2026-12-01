package com.servercandy.coins.shop;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum ShopProfile {
    ALL("Рынок выживших",
        Arrays.asList(ShopCategory.ALL, ShopCategory.WEAPONS, ShopCategory.AMMO, ShopCategory.ATTACHMENTS,
                      ShopCategory.MEDICAL, ShopCategory.FOOD, ShopCategory.SURVIVAL, ShopCategory.PARTS, ShopCategory.EXCHANGE)),

    ARMS_DEALER("Оружейник Виктор",
        Arrays.asList(ShopCategory.ALL, ShopCategory.WEAPONS, ShopCategory.AMMO, ShopCategory.ATTACHMENTS)),

    MEDIC("Доктор Анна",
        Collections.singletonList(ShopCategory.MEDICAL)),

    SURVIVALIST("Дядя Вася (Снабженец)",
        Collections.singletonList(ShopCategory.SURVIVAL)),

    CHEF("Шеф Аркадий (Повар)",
        Collections.singletonList(ShopCategory.FOOD)),

    MECHANIC("Кузьмич (Автомеханик)",
        Collections.singletonList(ShopCategory.PARTS)),

    BANKER("Меняла Семён",
        Collections.singletonList(ShopCategory.EXCHANGE));

    private final String defaultTitle;
    private final List<ShopCategory> categories;

    ShopProfile(String defaultTitle, List<ShopCategory> categories) {
        this.defaultTitle = defaultTitle;
        this.categories = categories;
    }

    public String getDefaultTitle() {
        return defaultTitle;
    }

    public List<ShopCategory> getCategories() {
        return categories;
    }

    public boolean allowsCategory(ShopCategory cat) {
        if (this == ALL) return true;
        if (cat == ShopCategory.ALL) return true;
        return categories.contains(cat);
    }

    public static ShopProfile fromString(String name) {
        if (name == null || name.trim().isEmpty()) return ALL;
        String upper = name.trim().toUpperCase();
        switch (upper) {
            case "WEAPONS":
            case "AMMO":
            case "ATTACHMENTS":
            case "ARMS":
            case "ARMS_DEALER":
            case "GUNS":
                return ARMS_DEALER;
            case "MEDIC":
            case "MEDICAL":
            case "MED":
            case "DOCTOR":
                return MEDIC;
            case "SURVIVAL":
            case "SURVIVALIST":
            case "GEAR":
            case "VASYA":
                return SURVIVALIST;
            case "FOOD":
            case "PROVISIONS":
            case "CHEF":
            case "COOK":
            case "POVAR":
            case "ARKADIY":
                return CHEF;
            case "PARTS":
            case "MECHANIC":
            case "AUTO":
            case "CAR":
            case "CARS":
            case "KUZMICH":
                return MECHANIC;
            case "BANK":
            case "BANKER":
            case "EXCHANGE":
            case "MONEY":
                return BANKER;
            case "ALL":
            case "GLOBAL":
            default:
                return ALL;
        }
    }
}
