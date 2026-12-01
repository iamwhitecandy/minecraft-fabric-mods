package com.servercandy.car.entity;

import net.minecraft.util.Identifier;

import java.util.List;

public enum CarType {
    HATCHBACK(
            "hatchback",
            "car_hatchback",
            CarCategory.CIVILIAN,
            ModelStyle.HATCHBACK,
            0.70f,   // maxSpeed (nimble, good city speed)
            0.028f,  // acceleration
            0.20f,   // reverseSpeed
            3.8f,    // turnSpeed
            1.25f,   // stepHeight (climbs 1 block)
            170.0f,  // maxHealth (doubled)
            5000,    // maxFuel
            20.0f,   // roadkillMultiplier
            2,       // trunkRows -> 18 slots
            2.2f, 1.6f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.44, 0.2, 0.45),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.44, 0.2, 0.45),
                    DayzCarEntity.CarSeat.passenger(2, "rear_left", 0.44, -0.65, 0.45),
                    DayzCarEntity.CarSeat.passenger(3, "rear_right", -0.44, -0.65, 0.45)
            ),
            Identifier.of("candy_car", "textures/entity/car_hatchback.png")
    ),

    SEDAN(
            "sedan",
            "car_sedan",
            CarCategory.CIVILIAN,
            ModelStyle.SEDAN,
            0.66f,
            0.025f,
            0.20f,
            3.5f,
            1.25f,   // stepHeight (climbs 1 block)
            190.0f,  // maxHealth (doubled)
            5500,
            25.0f,
            3,       // trunkRows -> 27 slots
            2.3f, 1.65f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.46, 0.2, 0.48),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.46, 0.2, 0.48),
                    DayzCarEntity.CarSeat.passenger(2, "rear_left", 0.46, -0.7, 0.48),
                    DayzCarEntity.CarSeat.passenger(3, "rear_right", -0.46, -0.7, 0.48)
            ),
            Identifier.of("candy_car", "textures/entity/car_sedan.png")
    ),

    COUPE(
            "coupe",
            "car_coupe",
            CarCategory.CIVILIAN,
            ModelStyle.COUPE,
            0.85f,   // maxSpeed (very fast sports car)
            0.038f,  // high acceleration
            0.22f,
            4.0f,
            1.25f,   // stepHeight (climbs 1 block)
            140.0f,  // maxHealth (doubled)
            4500,
            22.0f,
            1,       // trunkRows -> 9 slots
            2.2f, 1.45f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.42, 0.0, 0.40),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.42, 0.0, 0.40)
            ),
            Identifier.of("candy_car", "textures/entity/car_coupe.png")
    ),

    OFFROADER(
            "offroader",
            "dayz_car", // keeping original ID for compatibility
            CarCategory.CIVILIAN,
            ModelStyle.OFFROADER,
            0.60f,
            0.024f,
            0.20f,
            3.4f,
            1.35f,   // high clearance
            230.0f,  // maxHealth (doubled)
            6500,
            30.0f,
            3,       // trunkRows -> 27 slots
            2.4f, 1.8f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.48, 0.0, 0.55),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.48, 0.0, 0.55)
            ),
            Identifier.of("candy_car", "textures/entity/dayz_car.png")
    ),

    PICKUP(
            "pickup",
            "car_pickup",
            CarCategory.CIVILIAN,
            ModelStyle.PICKUP,
            0.58f,
            0.023f,
            0.18f,
            3.2f,
            1.30f,
            250.0f,  // maxHealth (doubled)
            7000,
            32.0f,
            4,       // trunkRows -> 36 slots
            2.5f, 1.8f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.48, 0.35, 0.55),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.48, 0.35, 0.55),
                    DayzCarEntity.CarSeat.passenger(2, "bed_left", 0.45, -1.05, 0.65),
                    DayzCarEntity.CarSeat.passenger(3, "bed_right", -0.45, -1.05, 0.65)
            ),
            Identifier.of("candy_car", "textures/entity/car_pickup.png")
    ),

    POLICE(
            "police",
            "car_police",
            CarCategory.SPECIAL,
            ModelStyle.POLICE,
            0.75f,   // fast pursuit vehicle
            0.030f,
            0.22f,
            3.6f,
            1.25f,   // stepHeight (climbs 1 block)
            210.0f,  // maxHealth (doubled)
            6000,
            28.0f,
            3,       // trunkRows -> 27 slots
            2.3f, 1.65f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.46, 0.2, 0.48),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.46, 0.2, 0.48),
                    DayzCarEntity.CarSeat.passenger(2, "rear_left", 0.46, -0.7, 0.48),
                    DayzCarEntity.CarSeat.passenger(3, "rear_right", -0.46, -0.7, 0.48)
            ),
            Identifier.of("candy_car", "textures/entity/car_police.png")
    ),

    AMBULANCE(
            "ambulance",
            "car_ambulance",
            CarCategory.SPECIAL,
            ModelStyle.VAN,
            0.55f,
            0.020f,
            0.18f,
            3.0f,
            1.25f,   // stepHeight (climbs 1 block)
            270.0f,  // maxHealth (doubled)
            7500,
            30.0f,
            4,       // trunkRows -> 36 slots
            2.4f, 1.9f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.48, 0.6, 0.55),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.48, 0.6, 0.55),
                    DayzCarEntity.CarSeat.passenger(2, "med_bench_left", 0.45, -0.4, 0.50),
                    DayzCarEntity.CarSeat.passenger(3, "med_bench_right", -0.45, -0.4, 0.50)
            ),
            Identifier.of("candy_car", "textures/entity/car_ambulance.png")
    ),

    BUGGY(
            "buggy",
            "car_buggy",
            CarCategory.MILITARY,
            ModelStyle.BUGGY,
            0.80f,   // very fast recon buggy
            0.035f,
            0.22f,
            4.2f,    // extremely nimble
            1.30f,   // high clearance
            160.0f,  // maxHealth (doubled)
            4500,
            24.0f,
            1,       // trunkRows -> 9 slots
            2.1f, 1.5f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.38, -0.1, 0.38),
                    DayzCarEntity.CarSeat.passenger(1, "scout", -0.38, -0.1, 0.38)
            ),
            Identifier.of("candy_car", "textures/entity/car_buggy.png")
    ),

    MILITARY_SUV(
            "military_suv",
            "car_military_suv",
            CarCategory.MILITARY,
            ModelStyle.MILITARY_SUV,
            0.62f,
            0.025f,
            0.19f,
            3.3f,
            1.40f,
            380.0f,  // maxHealth (doubled)
            8500,
            45.0f,   // heavy ramming power
            4,       // trunkRows -> 36 slots
            2.6f, 1.9f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.50, 0.3, 0.58),
                    DayzCarEntity.CarSeat.passenger(1, "front_right", -0.50, 0.3, 0.58),
                    DayzCarEntity.CarSeat.passenger(2, "troop_left", 0.50, -0.65, 0.58),
                    DayzCarEntity.CarSeat.passenger(3, "troop_right", -0.50, -0.65, 0.58)
            ),
            Identifier.of("candy_car", "textures/entity/car_military_suv.png")
    ),

    MILITARY_TRUCK(
            "military_truck",
            "car_military_truck",
            CarCategory.MILITARY,
            ModelStyle.TRUCK_6X6,
            0.48f,   // heavy cargo hauler
            0.018f,
            0.16f,
            2.6f,
            1.60f,   // huge clearance over obstacle blocks
            520.0f,  // maxHealth (doubled)
            14000,   // enormous fuel tank
            65.0f,   // devastating roadkill ramming
            6,       // trunkRows -> 54 slots (double chest!)
            2.7f, 2.4f,
            List.of(
                    DayzCarEntity.CarSeat.driver(0, 0.52, 1.0, 0.85),
                    DayzCarEntity.CarSeat.passenger(1, "officer", -0.52, 1.0, 0.85),
                    DayzCarEntity.CarSeat.passenger(2, "bed_front_left", 0.55, 0.1, 0.70),
                    DayzCarEntity.CarSeat.passenger(3, "bed_front_right", -0.55, 0.1, 0.70),
                    DayzCarEntity.CarSeat.passenger(4, "bed_rear_left", 0.55, -1.2, 0.70),
                    DayzCarEntity.CarSeat.passenger(5, "bed_rear_right", -0.55, -1.2, 0.70)
            ),
            Identifier.of("candy_car", "textures/entity/car_military_truck.png")
    );

    public enum CarCategory {
        CIVILIAN,
        SPECIAL,
        MILITARY
    }

    public enum ModelStyle {
        HATCHBACK,
        SEDAN,
        COUPE,
        OFFROADER,
        PICKUP,
        POLICE,
        VAN,
        BUGGY,
        MILITARY_SUV,
        TRUCK_6X6
    }

    private final String id;
    private final String itemId;
    private final CarCategory category;
    private final ModelStyle modelStyle;
    private final float maxSpeed;
    private final float acceleration;
    private final float reverseSpeed;
    private final float turnSpeed;
    private final float stepHeight;
    private final float maxHealth;
    private final int maxFuel;
    private final float roadkillMultiplier;
    private final int trunkRows;
    private final float hitboxWidth;
    private final float hitboxHeight;
    private final List<DayzCarEntity.CarSeat> seats;
    private final Identifier texture;

    CarType(
            String id,
            String itemId,
            CarCategory category,
            ModelStyle modelStyle,
            float maxSpeed,
            float acceleration,
            float reverseSpeed,
            float turnSpeed,
            float stepHeight,
            float maxHealth,
            int maxFuel,
            float roadkillMultiplier,
            int trunkRows,
            float hitboxWidth,
            float hitboxHeight,
            List<DayzCarEntity.CarSeat> seats,
            Identifier texture
    ) {
        this.id = id;
        this.itemId = itemId;
        this.category = category;
        this.modelStyle = modelStyle;
        this.maxSpeed = maxSpeed;
        this.acceleration = acceleration;
        this.reverseSpeed = reverseSpeed;
        this.turnSpeed = turnSpeed;
        this.stepHeight = stepHeight;
        this.maxHealth = maxHealth;
        this.maxFuel = maxFuel;
        this.roadkillMultiplier = roadkillMultiplier;
        this.trunkRows = trunkRows;
        this.hitboxWidth = hitboxWidth;
        this.hitboxHeight = hitboxHeight;
        this.seats = seats;
        this.texture = texture;
    }

    public String getId() { return id; }
    public String getItemId() { return itemId; }
    public CarCategory getCategory() { return category; }
    public ModelStyle getModelStyle() { return modelStyle; }
    public float getMaxSpeed() { return maxSpeed; }
    public float getAcceleration() { return acceleration; }
    public float getReverseSpeed() { return reverseSpeed; }
    public float getTurnSpeed() { return turnSpeed; }
    public float getStepHeight() { return stepHeight; }
    public float getMaxHealth() { return maxHealth; }
    public int getMaxFuel() { return maxFuel; }
    public float getRoadkillMultiplier() { return roadkillMultiplier; }
    public int getTrunkRows() { return trunkRows; }
    public int getTrunkSlots() { return trunkRows * 9; }
    public int getTotalInventorySize() { return getTrunkSlots() + 1; } // +1 fuel slot
    public int getFuelSlotIndex() { return getTrunkSlots(); }
    public float getHitboxWidth() { return hitboxWidth; }
    public float getHitboxHeight() { return hitboxHeight; }
    public List<DayzCarEntity.CarSeat> getSeats() { return seats; }
    public Identifier getTexture() { return texture; }
    public boolean is6Wheeler() { return modelStyle == ModelStyle.TRUCK_6X6; }

    public static CarType fromId(String id) {
        if (id == null) return OFFROADER;
        for (CarType type : values()) {
            if (type.id.equalsIgnoreCase(id) || type.name().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return OFFROADER;
    }
}
