package com.servercandy.coins.shop;

public enum ShopCategory {
    ALL("gui.candy_coins.shop.tab.all"),
    AMMO("gui.candy_coins.shop.tab.ammo"),
    WEAPONS("gui.candy_coins.shop.tab.weapons"),
    ATTACHMENTS("gui.candy_coins.shop.tab.attachments"),
    MEDICAL("gui.candy_coins.shop.tab.medical"),
    FOOD("gui.candy_coins.shop.tab.food"),
    SURVIVAL("gui.candy_coins.shop.tab.survival"),
    PARTS("gui.candy_coins.shop.tab.parts"),
    EXCHANGE("gui.candy_coins.shop.tab.exchange");

    private final String translationKey;

    ShopCategory(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return translationKey;
    }
}
