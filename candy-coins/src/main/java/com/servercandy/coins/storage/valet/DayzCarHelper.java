package com.servercandy.coins.storage.valet;

import com.servercandy.coins.CandyCoinsMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public class DayzCarHelper {
    public static final Identifier CAR_ENTITY_ID = Identifier.of("candy_car", "dayz_car");

    public static boolean isCarEntity(Entity entity) {
        if (entity == null) return false;
        Identifier id = Registries.ENTITY_TYPE.getId(entity.getType());
        return CAR_ENTITY_ID.equals(id);
    }

    public static String getOwnerUuid(Entity car) {
        if (car == null) return "";
        try {
            Method m = car.getClass().getMethod("getOwnerUuid");
            Object res = m.invoke(car);
            if (res instanceof String s && !s.isEmpty()) return s;
        } catch (Throwable ignored) {}

        NbtCompound nbt = new NbtCompound();
        car.saveNbt(nbt);
        return nbt.getString("OwnerUuid");
    }

    public static String getOwnerName(Entity car) {
        if (car == null) return "";
        try {
            Method m = car.getClass().getMethod("getOwnerName");
            Object res = m.invoke(car);
            if (res instanceof String s && !s.isEmpty()) return s;
        } catch (Throwable ignored) {}

        NbtCompound nbt = new NbtCompound();
        car.saveNbt(nbt);
        return nbt.getString("OwnerName");
    }

    public static boolean isTrunkEmpty(Entity car) {
        if (car == null) return true;

        try {
            Field trunkField = car.getClass().getDeclaredField("trunk");
            trunkField.setAccessible(true);
            Object obj = trunkField.get(car);
            if (obj instanceof Inventory inv) {
                if (!inv.isEmpty()) return false;
            }
        } catch (Throwable ignored) {}

        try {
            Field itemsField = car.getClass().getDeclaredField("trunkItems");
            itemsField.setAccessible(true);
            Object obj = itemsField.get(car);
            if (obj instanceof DefaultedList<?> list) {
                for (Object item : list) {
                    if (item instanceof ItemStack stack && !stack.isEmpty()) {
                        return false;
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            NbtCompound nbt = new NbtCompound();
            car.saveNbt(nbt);
            if (nbt.contains("Items", NbtElement.LIST_TYPE)) {
                var list = nbt.getList("Items", NbtElement.COMPOUND_TYPE);
                if (!list.isEmpty()) return false;
            }
        } catch (Throwable ignored) {}

        return true;
    }

    public static void ejectPassengers(Entity car) {
        if (car == null) return;
        car.removeAllPassengers();
    }

    public static boolean isLocked(Entity car) {
        if (car == null) return false;
        try {
            Method m = car.getClass().getMethod("isLocked");
            return (boolean) m.invoke(car);
        } catch (Throwable ignored) {}

        NbtCompound nbt = new NbtCompound();
        car.saveNbt(nbt);
        return nbt.getBoolean("Locked");
    }

    public static int getFuel(Entity car) {
        if (car == null) return 0;
        try {
            Method m = car.getClass().getMethod("getFuel");
            return (int) m.invoke(car);
        } catch (Throwable ignored) {}

        NbtCompound nbt = new NbtCompound();
        car.saveNbt(nbt);
        return nbt.getInt("Fuel");
    }

    public static float getHealth(Entity car) {
        if (car == null) return 0f;
        try {
            Method m = car.getClass().getMethod("getCarHealth");
            return (float) m.invoke(car);
        } catch (Throwable ignored) {}

        NbtCompound nbt = new NbtCompound();
        car.saveNbt(nbt);
        return nbt.getFloat("Health");
    }

    public static String getCarTypeName(Entity car) {
        if (car == null) return "Машина";
        try {
            Method m = car.getClass().getMethod("getCarType");
            Object type = m.invoke(car);
            if (type != null) {
                Method getId = type.getClass().getMethod("getId");
                Object idStr = getId.invoke(type);
                if (idStr instanceof String s) {
                    return translateCarType(s);
                }
            }
        } catch (Throwable ignored) {}

        NbtCompound nbt = new NbtCompound();
        car.saveNbt(nbt);
        String typeStr = nbt.getString("CarType");
        return translateCarType(typeStr);
    }

    public static String translateCarType(String type) {
        if (type == null || type.isEmpty()) return "Автомобиль";
        return switch (type.toLowerCase()) {
            case "hatchback", "car_hatchback" -> "Хэтчбек (DayZ)";
            case "sedan", "car_sedan" -> "Седан (DayZ)";
            case "coupe", "car_coupe" -> "Купе (DayZ)";
            case "pickup", "car_pickup" -> "Пикап (DayZ)";
            case "offroader", "dayz_car" -> "Внедорожник (DayZ)";
            case "police", "car_police" -> "Полицейский авто";
            case "ambulance", "car_ambulance" -> "Скорая помощь";
            case "buggy", "car_buggy" -> "Багги";
            case "military_suv", "car_military_suv" -> "Военный джип";
            case "military_truck", "car_military_truck" -> "Военный грузовик";
            default -> "Автомобиль (" + type + ")";
        };
    }

    public static NbtCompound serializeCar(Entity car) {
        NbtCompound nbt = new NbtCompound();
        car.saveNbt(nbt);
        return nbt;
    }

    public static Entity spawnCar(ServerWorld world, NbtCompound carNbt, double x, double y, double z, float yaw) {
        EntityType<?> type = Registries.ENTITY_TYPE.get(CAR_ENTITY_ID);
        if (type == null) {
            CandyCoinsMod.LOGGER.error("[DayzCarHelper] DayzCar EntityType not found in registry!");
            return null;
        }

        Entity car = type.create(world);
        if (car == null) return null;

        car.readNbt(carNbt);
        car.setVelocity(0.0, 0.0, 0.0);
        car.refreshPositionAndAngles(x, y, z, yaw, 0.0f);
        world.spawnEntity(car);
        return car;
    }
}
