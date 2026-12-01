package com.servercandy.coins.shop;

import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.CoinItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class ShopItem {
    private final String id;
    private final String itemId;
    private final ShopCategory category;
    private final int count;
    private final CoinItem.Type buyCoin;
    private final int buyCost;
    private final CoinItem.Type sellCoin;
    private final int sellEarn;
    private final boolean isExchange;
    private final CoinItem.Type exchangeInCoin;
    private final int exchangeInCount;
    private final CoinItem.Type exchangeOutCoin;
    private final int exchangeOutCount;

    public ShopItem(String id, String itemId, ShopCategory category, int count,
                    CoinItem.Type buyCoin, int buyCost, CoinItem.Type sellCoin, int sellEarn) {
        this.id = id;
        this.itemId = itemId;
        this.category = category;
        this.count = count;
        this.buyCoin = buyCoin;
        this.buyCost = buyCost;
        this.sellCoin = sellCoin;
        this.sellEarn = sellEarn;
        this.isExchange = false;
        this.exchangeInCoin = null;
        this.exchangeInCount = 0;
        this.exchangeOutCoin = null;
        this.exchangeOutCount = 0;
    }

    public ShopItem(String id, ShopCategory category,
                    CoinItem.Type inCoin, int inCount,
                    CoinItem.Type outCoin, int outCount) {
        this.id = id;
        this.itemId = "";
        this.category = category;
        this.count = outCount;
        this.buyCoin = null;
        this.buyCost = 0;
        this.sellCoin = null;
        this.sellEarn = 0;
        this.isExchange = true;
        this.exchangeInCoin = inCoin;
        this.exchangeInCount = inCount;
        this.exchangeOutCoin = outCoin;
        this.exchangeOutCount = outCount;
    }

    public String getId() { return id; }
    public String getItemId() { return itemId; }
    public ShopCategory getCategory() { return category; }
    public int getCount() { return count; }
    public CoinItem.Type getBuyCoin() { return buyCoin; }
    public int getBuyCost() { return buyCost; }
    public CoinItem.Type getSellCoin() { return sellCoin; }
    public int getSellEarn() { return sellEarn; }
    public boolean isExchange() { return isExchange; }
    public CoinItem.Type getExchangeInCoin() { return exchangeInCoin; }
    public int getExchangeInCount() { return exchangeInCount; }
    public CoinItem.Type getExchangeOutCoin() { return exchangeOutCoin; }
    public int getExchangeOutCount() { return exchangeOutCount; }

    public ItemStack createStack() {
        if (isExchange) {
            Item outItem = getCoinItem(exchangeOutCoin);
            return new ItemStack(outItem, exchangeOutCount);
        }
        Identifier id = Identifier.tryParse(itemId);
        if (id != null && Registries.ITEM.containsId(id)) {
            Item item = Registries.ITEM.get(id);
            ItemStack stack = new ItemStack(item, count);
            if (com.servercandy.coins.util.PointBlankGunHelper.isPointBlankGun(stack)) {
                com.servercandy.coins.util.PointBlankGunHelper.prepareCleanGun(stack, 0);
            }
            return stack;
        }
        return ItemStack.EMPTY;
    }

    public static Item getCoinItem(CoinItem.Type type) {
        if (type == CoinItem.Type.IRON) return CandyCoinsMod.IRON_COIN;
        if (type == CoinItem.Type.SILVER) return CandyCoinsMod.SILVER_COIN;
        if (type == CoinItem.Type.GOLD) return CandyCoinsMod.GOLD_COIN;
        return CandyCoinsMod.IRON_COIN;
    }
}
