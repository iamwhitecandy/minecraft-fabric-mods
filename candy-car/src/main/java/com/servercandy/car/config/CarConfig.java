package com.servercandy.car.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import com.servercandy.car.entity.CarType;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class CarConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("candy_car.json").toFile();

    public float maxSpeed = 0.65f;
    public float acceleration = 0.025f;
    public float reverseSpeed = 0.20f;
    public float turnSpeed = 3.5f;
    public float stepHeight = 1.25f;
    public float maxHealth = 200.0f;
    public float roadkillDamageMultiplier = 25.0f;
    public boolean requireFuel = true;
    public int maxFuel = 6000;

    /**
     * If true: crafting a car gives the vehicle item to the player's inventory.
     * If false: crafting a car immediately spawns the vehicle in the world, mounts the player inside as driver, and locks the car to the player.
     */
    public boolean canTakeCarToInventory = true;

    public static class CarWorkshopRecipe {
        public Map<String, Integer> ingredients = new LinkedHashMap<>();

        public CarWorkshopRecipe() {}

        public CarWorkshopRecipe(Map<String, Integer> ingredients) {
            this.ingredients = ingredients;
        }
    }

    public Map<String, CarWorkshopRecipe> workshopRecipes = new LinkedHashMap<>();

    private static CarConfig INSTANCE = new CarConfig();

    public static CarConfig get() {
        return INSTANCE;
    }

    public static void setInstance(CarConfig config) {
        if (config != null) {
            INSTANCE = config;
        }
    }

    public void initDefaultRecipesIfEmpty() {
        if (workshopRecipes == null) {
            workshopRecipes = new LinkedHashMap<>();
        }
        for (CarType type : CarType.values()) {
            if (!workshopRecipes.containsKey(type.getId())) {
                int wheels = type.is6Wheeler() ? 6 : 4;
                int seats = type.getSeats().size() >= 4 ? 4 : 2;
                int chassis = type.is6Wheeler() ? 2 : 1;
                int engines = type.is6Wheeler() ? 2 : 1;
                Map<String, Integer> ing = new LinkedHashMap<>();
                ing.put("candy_car:car_wheel", wheels);
                ing.put("candy_car:car_seat", seats);
                ing.put("candy_car:car_chassis", chassis);
                ing.put("candy_car:car_engine", engines);
                workshopRecipes.put(type.getId(), new CarWorkshopRecipe(ing));
            }
        }
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                INSTANCE = GSON.fromJson(reader, CarConfig.class);
                if (INSTANCE == null) {
                    INSTANCE = new CarConfig();
                }
            } catch (Exception e) {
                INSTANCE = new CarConfig();
            }
        } else {
            INSTANCE = new CarConfig();
        }
        INSTANCE.initDefaultRecipesIfEmpty();
        save();
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException ignored) {
        }
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static CarConfig fromJson(String json) {
        try {
            return GSON.fromJson(json, CarConfig.class);
        } catch (Exception e) {
            return new CarConfig();
        }
    }
}
