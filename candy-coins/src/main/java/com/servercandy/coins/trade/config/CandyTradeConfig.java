package com.servercandy.coins.trade.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

public class CandyTradeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File FILE = FabricLoader.getInstance().getConfigDir().resolve("candy_trade.json").toFile();
    private static final CandyTradeConfig INSTANCE = new CandyTradeConfig();

    private boolean allowRightClickTrade = false;
    private double maxDistance = 8.0;
    private int offerTimeoutMs = 1200;
    private int countdownSeconds = 5;

    public static CandyTradeConfig getInstance() {
        return INSTANCE;
    }

    private CandyTradeConfig() {
        load();
    }

    public synchronized void load() {
        if (!FILE.exists()) {
            save();
            return;
        }

        try (FileReader reader = new FileReader(FILE)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data != null) {
                this.allowRightClickTrade = data.allowRightClickTrade;
                if (data.maxDistance > 0) this.maxDistance = data.maxDistance;
                if (data.offerTimeoutMs > 0) this.offerTimeoutMs = data.offerTimeoutMs;
                if (data.countdownSeconds > 0) this.countdownSeconds = data.countdownSeconds;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void save() {
        try {
            if (FILE.getParentFile() != null && !FILE.getParentFile().exists()) {
                FILE.getParentFile().mkdirs();
            }
            try (FileWriter writer = new FileWriter(FILE)) {
                Data data = new Data();
                data.allowRightClickTrade = this.allowRightClickTrade;
                data.maxDistance = this.maxDistance;
                data.offerTimeoutMs = this.offerTimeoutMs;
                data.countdownSeconds = this.countdownSeconds;
                GSON.toJson(data, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isAllowRightClickTrade() {
        return allowRightClickTrade;
    }

    public double getMaxDistance() {
        return maxDistance;
    }

    public int getOfferTimeoutMs() {
        return offerTimeoutMs;
    }

    public int getCountdownSeconds() {
        return countdownSeconds;
    }

    public static class Data {
        public boolean allowRightClickTrade = false;
        public double maxDistance = 8.0;
        public int offerTimeoutMs = 1200;
        public int countdownSeconds = 5;
    }
}
