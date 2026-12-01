package com.servercandy.coins.storage.config;

import com.servercandy.coins.CandyCoinsMod;
import net.minecraft.item.Item;

import java.util.LinkedHashMap;
import java.util.Map;

public class CandyStorageConfig {
    public VaultConfig vault = new VaultConfig();
    public ValetConfig valet = new ValetConfig();

    public static class VaultConfig {
        public double maxInteractionDistance = 6.0;
        public int freeRows = 1;
        public int totalRows = 5;
        public int slotsPerRow = 9;
        public Map<String, RowRentalConfig> rows = new LinkedHashMap<>();

        public VaultConfig() {
            rows.put("1", new RowRentalConfig("silver", 50, 7));
            rows.put("2", new RowRentalConfig("silver", 100, 7));
            rows.put("3", new RowRentalConfig("gold", 25, 7));
            rows.put("4", new RowRentalConfig("gold", 50, 7));
        }

        public RowRentalConfig getRowConfig(int rowIndex) {
            return rows.get(String.valueOf(rowIndex));
        }
    }

    public static class RowRentalConfig {
        public String coin = "silver";
        public int price = 50;
        public int durationDays = 7;

        public RowRentalConfig() {}

        public RowRentalConfig(String coin, int price, int durationDays) {
            this.coin = coin;
            this.price = price;
            this.durationDays = durationDays;
        }

        public Item getCoinItem() {
            return parseCoin(this.coin);
        }
    }

    public static class ValetConfig {
        public double maxInteractionDistance = 10.0;
        public double maxCarSearchDistance = 15.0;
        public int freeSlots = 1;
        public int totalSlots = 3;
        public Map<String, SlotRentalConfig> slots = new LinkedHashMap<>();

        public ValetConfig() {
            slots.put("1", new SlotRentalConfig("silver", 100, 7));
            slots.put("2", new SlotRentalConfig("gold", 50, 7));
        }

        public SlotRentalConfig getSlotConfig(int slotIndex) {
            return slots.get(String.valueOf(slotIndex));
        }
    }

    public static class SlotRentalConfig {
        public String coin = "silver";
        public int price = 100;
        public int durationDays = 7;

        public SlotRentalConfig() {}

        public SlotRentalConfig(String coin, int price, int durationDays) {
            this.coin = coin;
            this.price = price;
            this.durationDays = durationDays;
        }

        public Item getCoinItem() {
            return parseCoin(this.coin);
        }
    }

    public static Item parseCoin(String coinName) {
        if (coinName == null) return CandyCoinsMod.SILVER_COIN;
        switch (coinName.trim().toLowerCase()) {
            case "iron":
            case "iron_coin":
                return CandyCoinsMod.IRON_COIN;
            case "gold":
            case "gold_coin":
                return CandyCoinsMod.GOLD_COIN;
            case "silver":
            case "silver_coin":
            default:
                return CandyCoinsMod.SILVER_COIN;
        }
    }

    public static String getCoinRussianName(String coinName) {
        if (coinName == null) return "серебра";
        switch (coinName.trim().toLowerCase()) {
            case "iron":
            case "iron_coin":
                return "железа";
            case "gold":
            case "gold_coin":
                return "золота";
            case "silver":
            case "silver_coin":
            default:
                return "серебра";
        }
    }
}
