package com.servercandy.coins.storage.valet;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

public class ParkedVehicleRecord {
    private final int slotIndex;
    private long expiryTimestamp; // -1 for slot 0 (free base tier)
    private boolean hasVehicle;
    private String vehicleName = "";
    private String carType = "";
    private float health = 100.0f;
    private int fuel = 0;
    private boolean locked = true;
    private NbtCompound entityNbt = new NbtCompound();
    private double parkedX = 0;
    private double parkedY = 0;
    private double parkedZ = 0;
    private float parkedYaw = 0;
    private boolean hasParkedPos = false;

    public ParkedVehicleRecord(int slotIndex) {
        this.slotIndex = slotIndex;
        this.expiryTimestamp = (slotIndex == 0) ? -1L : 0L;
        this.hasVehicle = false;
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public long getExpiryTimestamp() {
        return expiryTimestamp;
    }

    public void setExpiryTimestamp(long expiryTimestamp) {
        this.expiryTimestamp = expiryTimestamp;
    }

    public boolean isUnlocked() {
        if (slotIndex == 0) return true;
        return expiryTimestamp > System.currentTimeMillis();
    }

    public boolean isFrozen() {
        if (slotIndex == 0) return false;
        return !isUnlocked();
    }

    public boolean hasVehicle() {
        return hasVehicle;
    }

    public void setHasVehicle(boolean hasVehicle) {
        this.hasVehicle = hasVehicle;
    }

    public String getVehicleName() {
        return vehicleName;
    }

    public void setVehicleName(String vehicleName) {
        this.vehicleName = vehicleName;
    }

    public String getCarType() {
        return carType;
    }

    public void setCarType(String carType) {
        this.carType = carType;
    }

    public float getHealth() {
        return health;
    }

    public void setHealth(float health) {
        this.health = health;
    }

    public int getFuel() {
        return fuel;
    }

    public void setFuel(int fuel) {
        this.fuel = fuel;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public NbtCompound getEntityNbt() {
        return entityNbt;
    }

    public void setEntityNbt(NbtCompound entityNbt) {
        this.entityNbt = entityNbt;
    }

    public boolean hasParkedPos() {
        return hasParkedPos;
    }

    public double getParkedX() {
        return parkedX;
    }

    public double getParkedY() {
        return parkedY;
    }

    public double getParkedZ() {
        return parkedZ;
    }

    public float getParkedYaw() {
        return parkedYaw;
    }

    public void setParkedPos(double x, double y, double z, float yaw) {
        this.parkedX = x;
        this.parkedY = y;
        this.parkedZ = z;
        this.parkedYaw = yaw;
        this.hasParkedPos = true;
    }

    public void clearVehicle() {
        this.hasVehicle = false;
        this.vehicleName = "";
        this.carType = "";
        this.health = 100.0f;
        this.fuel = 0;
        this.locked = true;
        this.entityNbt = new NbtCompound();
        this.hasParkedPos = false;
        this.parkedX = 0;
        this.parkedY = 0;
        this.parkedZ = 0;
        this.parkedYaw = 0;
    }

    public NbtCompound toNbt() {
        NbtCompound tag = new NbtCompound();
        tag.putInt("SlotIndex", slotIndex);
        tag.putLong("ExpiryTimestamp", expiryTimestamp);
        tag.putBoolean("HasVehicle", hasVehicle);
        if (hasVehicle) {
            tag.putString("VehicleName", vehicleName);
            tag.putString("CarType", carType);
            tag.putFloat("Health", health);
            tag.putInt("Fuel", fuel);
            tag.putBoolean("Locked", locked);
            tag.put("EntityNbt", entityNbt);
            tag.putBoolean("HasParkedPos", hasParkedPos);
            if (hasParkedPos) {
                tag.putDouble("ParkedX", parkedX);
                tag.putDouble("ParkedY", parkedY);
                tag.putDouble("ParkedZ", parkedZ);
                tag.putFloat("ParkedYaw", parkedYaw);
            }
        }
        return tag;
    }

    public void fromNbt(NbtCompound tag) {
        this.expiryTimestamp = tag.contains("ExpiryTimestamp") ? tag.getLong("ExpiryTimestamp") : (slotIndex == 0 ? -1L : 0L);
        this.hasVehicle = tag.getBoolean("HasVehicle");
        if (this.hasVehicle) {
            this.vehicleName = tag.getString("VehicleName");
            this.carType = tag.getString("CarType");
            this.health = tag.getFloat("Health");
            this.fuel = tag.getInt("Fuel");
            this.locked = tag.getBoolean("Locked");
            this.entityNbt = tag.getCompound("EntityNbt");
            this.hasParkedPos = tag.getBoolean("HasParkedPos");
            if (this.hasParkedPos) {
                this.parkedX = tag.getDouble("ParkedX");
                this.parkedY = tag.getDouble("ParkedY");
                this.parkedZ = tag.getDouble("ParkedZ");
                this.parkedYaw = tag.getFloat("ParkedYaw");
            } else if (this.entityNbt.contains("Pos", NbtElement.LIST_TYPE)) {
                var posList = this.entityNbt.getList("Pos", NbtElement.DOUBLE_TYPE);
                if (posList.size() >= 3) {
                    this.parkedX = posList.getDouble(0);
                    this.parkedY = posList.getDouble(1);
                    this.parkedZ = posList.getDouble(2);
                    if (this.entityNbt.contains("Rotation", NbtElement.LIST_TYPE)) {
                        var rotList = this.entityNbt.getList("Rotation", NbtElement.FLOAT_TYPE);
                        if (rotList.size() >= 1) {
                            this.parkedYaw = rotList.getFloat(0);
                        }
                    }
                    this.hasParkedPos = true;
                }
            }
        } else {
            clearVehicle();
        }
    }
}
