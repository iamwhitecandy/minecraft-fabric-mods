package com.servercandy.car.entity;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.config.CarConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.ParticleTypes;
import com.servercandy.car.item.FuelCanisterItem;
import com.servercandy.car.network.CarScreenPayload;
import com.servercandy.car.screen.DayzCarScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DayzCarEntity extends Entity {
    private static final TrackedData<Float> CAR_HEALTH = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> CAR_SPEED = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> STEERING_ANGLE = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> HEADLIGHTS_ON = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> FUEL = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private static final TrackedData<Integer> DAMAGE_WOBBLE_TICKS = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> DAMAGE_WOBBLE_SIDE = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> DAMAGE_WOBBLE_STRENGTH = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<String> SEATS_SYNC = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> LOCKED = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> OWNER_UUID = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String> OWNER_NAME = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String> CAR_TYPE = DataTracker.registerData(DayzCarEntity.class, TrackedDataHandlerRegistry.STRING);

    public static final int MAX_INVENTORY_SIZE = 55;
    private final SimpleInventory trunk = new SimpleInventory(MAX_INVENTORY_SIZE);
    private final DefaultedList<ItemStack> trunkItems = DefaultedList.ofSize(MAX_INVENTORY_SIZE, ItemStack.EMPTY);

    private boolean pressingLeft;
    private boolean pressingRight;
    private boolean pressingForward;
    private boolean pressingBack;
    private boolean pressingHandbrake;
    private boolean isExploding = false;

    private float wheelRotation = 0.0f;
    private final List<BlockPos> activeLightPositions = new ArrayList<>();

    private float carPitch = 0.0f;
    private float prevCarPitch = 0.0f;
    private float carRoll = 0.0f;
    private float prevCarRoll = 0.0f;

    private final Map<UUID, Integer> seatAssignment = new HashMap<>();

    /**
     * Modular vehicle seat definition.
     */
    public record CarSeat(
            int id,
            String name,
            double sideOffset,
            double forwardOffset,
            double heightOffset,
            boolean isDriver
    ) {
        public static CarSeat driver(int id, double sideOffset, double forwardOffset, double heightOffset) {
            return new CarSeat(id, "driver", sideOffset, forwardOffset, heightOffset, true);
        }

        public static CarSeat passenger(int id, String name, double sideOffset, double forwardOffset, double heightOffset) {
            return new CarSeat(id, name, sideOffset, forwardOffset, heightOffset, false);
        }
    }

    public List<CarSeat> getSeats() {
        return getCarType().getSeats();
    }

    public CarSeat getSeatById(int id) {
        for (CarSeat seat : this.getSeats()) {
            if (seat.id() == id) {
                return seat;
            }
        }
        return null;
    }

    public CarType getCarType() {
        return CarType.fromId(this.dataTracker.get(CAR_TYPE));
    }

    public void setCarType(CarType carType) {
        if (carType == null) carType = CarType.OFFROADER;
        this.dataTracker.set(CAR_TYPE, carType.getId());
        this.setCarHealth(carType.getMaxHealth());
        this.setFuel(carType.getMaxFuel() / 3);
    }

    public int getFuelSlotIndex() {
        return getCarType().getFuelSlotIndex();
    }

    public int getTrunkSlots() {
        return getCarType().getTrunkSlots();
    }

    public void syncSeats() {
        if (!this.getWorld().isClient()) {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<UUID, Integer> entry : this.seatAssignment.entrySet()) {
                if (!sb.isEmpty()) sb.append(';');
                sb.append(entry.getKey().toString()).append('=').append(entry.getValue());
            }
            this.dataTracker.set(SEATS_SYNC, sb.toString());
        }
    }

    public int getSeatForPassenger(Entity passenger) {
        if (passenger == null) return -1;
        Integer assigned = this.seatAssignment.get(passenger.getUuid());
        if (assigned != null) return assigned;

        String data = this.dataTracker.get(SEATS_SYNC);
        if (data != null && !data.isEmpty()) {
            String uuidStr = passenger.getUuidAsString();
            for (String part : data.split(";")) {
                String[] kv = part.split("=");
                if (kv.length == 2 && kv[0].equals(uuidStr)) {
                    try {
                        int sId = Integer.parseInt(kv[1]);
                        this.seatAssignment.put(passenger.getUuid(), sId);
                        return sId;
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return -1;
    }

    public DayzCarEntity(EntityType<? extends DayzCarEntity> type, World world) {
        this(type, world, CarType.OFFROADER);
    }

    public DayzCarEntity(EntityType<? extends DayzCarEntity> type, World world, CarType carType) {
        super(type, world);
        if (carType != null) {
            this.setCarType(carType);
        }
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(CAR_HEALTH, CarType.OFFROADER.getMaxHealth());
        builder.add(CAR_SPEED, 0.0f);
        builder.add(STEERING_ANGLE, 0.0f);
        builder.add(HEADLIGHTS_ON, false);
        builder.add(FUEL, CarType.OFFROADER.getMaxFuel() / 3);
        builder.add(DAMAGE_WOBBLE_TICKS, 0);
        builder.add(DAMAGE_WOBBLE_SIDE, 1);
        builder.add(DAMAGE_WOBBLE_STRENGTH, 0.0f);
        builder.add(SEATS_SYNC, "");
        builder.add(LOCKED, false);
        builder.add(OWNER_UUID, "");
        builder.add(OWNER_NAME, "");
        builder.add(CAR_TYPE, CarType.OFFROADER.getId());
    }

    public boolean isLocked() {
        return this.dataTracker.get(LOCKED);
    }

    public void setLocked(boolean locked) {
        this.dataTracker.set(LOCKED, locked);
    }

    public String getOwnerUuid() {
        return this.dataTracker.get(OWNER_UUID);
    }

    public void setOwnerUuid(String uuid) {
        this.dataTracker.set(OWNER_UUID, uuid != null ? uuid : "");
    }

    public String getOwnerName() {
        return this.dataTracker.get(OWNER_NAME);
    }

    public void setOwnerName(String name) {
        this.dataTracker.set(OWNER_NAME, name != null ? name : "");
    }

    public boolean isOwnerOnline() {
        if (this.getWorld().isClient()) return true;
        String owner = this.getOwnerUuid();
        if (owner == null || owner.isEmpty()) return false;
        net.minecraft.server.MinecraftServer server = this.getServer();
        if (server == null) return false;
        net.minecraft.server.PlayerManager pm = server.getPlayerManager();
        if (pm == null) return false;
        try {
            UUID u = UUID.fromString(owner);
            if (pm.getPlayer(u) != null) return true;
        } catch (IllegalArgumentException ignored) {}
        String name = this.getOwnerName();
        if (name != null && !name.isEmpty()) {
            if (pm.getPlayer(name) != null) return true;
        }
        return false;
    }

    public boolean canPlayerAccess(PlayerEntity player) {
        if (player == null) return false;
        if (player.hasPermissionLevel(2) || player.isCreative()) return true;

        if (this.isLocked() && !this.isOwnerOnline()) {
            this.setLocked(false);
            this.setOwnerUuid("");
            this.setOwnerName("");
        }
        if (!this.isLocked()) return true;

        String owner = this.getOwnerUuid();
        if (owner == null || owner.isEmpty()) {
            return false;
        }
        return owner.equals(player.getUuidAsString());
    }

    public boolean toggleLock(PlayerEntity player) {
        if (this.getWorld().isClient()) return false;

        // Locking/unlocking is strictly allowed ONLY from inside the car!
        if (player.getVehicle() != this) {
            player.sendMessage(Text.translatable("message.candy_car.lock_only_inside"), true);
            return false;
        }

        String playerUuid = player.getUuidAsString();

        if (this.isLocked() && !this.isOwnerOnline()) {
            this.setLocked(false);
            this.setOwnerUuid("");
            this.setOwnerName("");
        }

        if (this.isLocked()) {
            this.setLocked(false);
            this.setOwnerUuid("");
            this.setOwnerName("");
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.PLAYERS, 0.8f, 1.2f);
            player.sendMessage(Text.translatable("message.candy_car.unlocked"), true);
            return true;
        } else {
            // Locking: Anyone can lock an open car!
            this.setLocked(true);
            this.setOwnerUuid(playerUuid);
            this.setOwnerName(player.getName().getString());
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.PLAYERS, 0.8f, 0.9f);
            player.sendMessage(Text.translatable("message.candy_car.locked_by_you"), true);
            return true;
        }
    }

    public static boolean isFuelItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.getItem() instanceof FuelCanisterItem;
    }

    public float getCarHealth() {
        return this.dataTracker.get(CAR_HEALTH);
    }

    public void setCarHealth(float health) {
        this.dataTracker.set(CAR_HEALTH, MathHelper.clamp(health, 0.0f, getCarType().getMaxHealth()));
    }

    public float getCarSpeed() {
        return this.dataTracker.get(CAR_SPEED);
    }

    public void setCarSpeed(float speed) {
        this.dataTracker.set(CAR_SPEED, speed);
    }

    public float getSteeringAngle() {
        return this.dataTracker.get(STEERING_ANGLE);
    }

    public void setSteeringAngle(float angle) {
        this.dataTracker.set(STEERING_ANGLE, angle);
    }

    public boolean isHeadlightsOn() {
        return this.dataTracker.get(HEADLIGHTS_ON);
    }

    public void setHeadlightsOn(boolean on) {
        this.dataTracker.set(HEADLIGHTS_ON, on);
    }

    public int getFuel() {
        return this.dataTracker.get(FUEL);
    }

    public void setFuel(int fuel) {
        this.dataTracker.set(FUEL, MathHelper.clamp(fuel, 0, getCarType().getMaxFuel()));
    }

    public int getDamageWobbleTicks() {
        return this.dataTracker.get(DAMAGE_WOBBLE_TICKS);
    }

    public void setDamageWobbleTicks(int ticks) {
        this.dataTracker.set(DAMAGE_WOBBLE_TICKS, ticks);
    }

    public int getDamageWobbleSide() {
        return this.dataTracker.get(DAMAGE_WOBBLE_SIDE);
    }

    public void setDamageWobbleSide(int side) {
        this.dataTracker.set(DAMAGE_WOBBLE_SIDE, side);
    }

    public float getDamageWobbleStrength() {
        return this.dataTracker.get(DAMAGE_WOBBLE_STRENGTH);
    }

    public void setDamageWobbleStrength(float strength) {
        this.dataTracker.set(DAMAGE_WOBBLE_STRENGTH, strength);
    }

    public float getWheelRotation() {
        return this.wheelRotation;
    }

    public float getCarPitch() {
        return this.carPitch;
    }

    public float getPrevCarPitch() {
        return this.prevCarPitch;
    }

    public float getCarRoll() {
        return this.carRoll;
    }

    public float getPrevCarRoll() {
        return this.prevCarRoll;
    }

    public void setInputs(boolean left, boolean right, boolean forward, boolean back, boolean handbrake) {
        this.pressingLeft = left;
        this.pressingRight = right;
        this.pressingForward = forward;
        this.pressingBack = back;
        this.pressingHandbrake = handbrake;
    }

    @Override
    public float getStepHeight() {
        return Math.max(1.25f, getCarType().getStepHeight());
    }

    @Override
    public boolean canHit() {
        return !this.isRemoved();
    }

    public static boolean isImmovableNpc(Entity entity) {
        if (entity == null) return false;
        if (entity instanceof PlayerEntity) return false;

        var key = entity.getType().getRegistryEntry().registryKey().getValue();
        if (key != null && "easy_npc".equalsIgnoreCase(key.getNamespace())) {
            return true;
        }
        if (entity.getCommandTags().contains("npc") || entity.getCommandTags().contains("trader")) {
            return true;
        }
        if (entity.isInvulnerable()) {
            return true;
        }
        return false;
    }

    @Override
    public boolean collidesWith(Entity other) {
        if (other == null || this.isConnectedThroughVehicle(other)) {
            return false;
        }
        if (isImmovableNpc(other)) {
            return true;
        }
        return super.collidesWith(other);
    }

    @Override
    public void pushAwayFrom(Entity entity) {
        if (isImmovableNpc(entity)) {
            return;
        }
        super.pushAwayFrom(entity);
    }

    @Override
    public boolean isCollidable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (this.isLocked()) {
            if (passenger instanceof PlayerEntity player) {
                if (!this.canPlayerAccess(player)) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return this.getPassengerList().size() < this.getSeats().size();
    }

    @Override
    public LivingEntity getControllingPassenger() {
        boolean hasAnyExplicitSeat = false;
        for (Entity passenger : this.getPassengerList()) {
            int seatId = getSeatForPassenger(passenger);
            if (seatId != -1) {
                hasAnyExplicitSeat = true;
                CarSeat seat = getSeatById(seatId);
                if (seat != null && seat.isDriver() && passenger instanceof LivingEntity living) {
                    return living;
                }
            }
        }
        if (!hasAnyExplicitSeat && !this.getPassengerList().isEmpty() && this.getPassengerList().get(0) instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    public void assignDriver(PlayerEntity player) {
        if (player == null) return;
        this.seatAssignment.put(player.getUuid(), 0);
        if (!this.getWorld().isClient()) {
            syncSeats();
        }
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, net.minecraft.entity.EntityDimensions dimensions, float scaleFactor) {
        int seatId = getSeatForPassenger(passenger);
        CarSeat seat = seatId != -1 ? getSeatById(seatId) : null;

        if (seat == null) {
            int index = this.getPassengerList().indexOf(passenger);
            List<CarSeat> seats = this.getSeats();
            seat = (index >= 0 && index < seats.size()) ? seats.get(index) : (seats.isEmpty() ? null : seats.get(0));
        }

        if (seat == null) {
            return new Vec3d(0, 0.55, 0);
        }

        double rad = Math.toRadians(this.getYaw());
        double sin = Math.sin(rad);
        double cos = Math.cos(rad);

        // Local offsets converted to world coordinates relative to vehicle center:
        double offsetX = -sin * seat.forwardOffset() + cos * seat.sideOffset();
        double offsetZ = cos * seat.forwardOffset() + sin * seat.sideOffset();

        return new Vec3d(offsetX, seat.heightOffset(), offsetZ);
    }

    @Override
    public void onPassengerLookAround(Entity passenger) {
        this.clampPassengerYaw(passenger);
    }

    protected void clampPassengerYaw(Entity passenger) {
        passenger.setBodyYaw(this.getYaw());
        float diff = MathHelper.wrapDegrees(passenger.getYaw() - this.getYaw());
        float clamped = MathHelper.clamp(diff, -105.0F, 105.0F);
        passenger.prevYaw += clamped - diff;
        passenger.setYaw(passenger.getYaw() + clamped - diff);
        passenger.setHeadYaw(passenger.getYaw());
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.seatAssignment.containsKey(passenger.getUuid())) {
            Set<Integer> occupied = new HashSet<>(this.seatAssignment.values());
            for (CarSeat seat : this.getSeats()) {
                if (!occupied.contains(seat.id())) {
                    this.seatAssignment.put(passenger.getUuid(), seat.id());
                    break;
                }
            }
            if (!this.getWorld().isClient()) {
                syncSeats();
            }
        }
        if (!this.getWorld().isClient() && this.getPassengerList().size() == 1) {
            this.getWorld().playSound(
                    null,
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    CandyCarMod.CAR_START,
                    SoundCategory.NEUTRAL,
                    1.2f,
                    1.0f
            );
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        seatAssignment.remove(passenger.getUuid());
        if (!this.getWorld().isClient()) {
            syncSeats();
        }
        super.removePassenger(passenger);
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (SEATS_SYNC.equals(data) && this.getWorld().isClient()) {
            this.seatAssignment.clear();
            String sync = this.dataTracker.get(SEATS_SYNC);
            if (sync != null && !sync.isEmpty()) {
                for (String part : sync.split(";")) {
                    String[] kv = part.split("=");
                    if (kv.length == 2) {
                        try {
                            this.seatAssignment.put(UUID.fromString(kv[0]), Integer.parseInt(kv[1]));
                        } catch (Exception ignored) {}
                    }
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getDamageWobbleTicks() > 0) {
            this.setDamageWobbleTicks(this.getDamageWobbleTicks() - 1);
        }
        if (this.getDamageWobbleStrength() > 0.0f) {
            this.setDamageWobbleStrength(Math.max(0.0f, this.getDamageWobbleStrength() - 1.0f));
        }

        LivingEntity driver = this.getControllingPassenger();
        if (driver != null) {
            updateCarPhysics(driver);
        } else {
            float speed = getCarSpeed() * 0.90f;
            if (Math.abs(speed) < 0.01f) speed = 0.0f;
            setCarSpeed(speed);

            double rad = Math.toRadians(this.getYaw());
            double vx = -Math.sin(rad) * speed;
            double vz = Math.cos(rad) * speed;
            double vy = this.isOnGround() ? 0.0 : Math.max(-0.8, this.getVelocity().y - 0.06);
            this.setVelocity(vx, vy, vz);
        }

        this.move(MovementType.SELF, this.getVelocity());
        updateTerrainTilt();

        float speed = getCarSpeed();
        this.wheelRotation += speed * 2.5f;

        handleRoadkillCollisions(speed);
        handleHeadlights();
        handleParticles(speed);

        if (!this.getWorld().isClient()) {
            if (this.isLocked() && this.age % 10 == 0) {
                if (!this.isOwnerOnline()) {
                    this.setLocked(false);
                    this.setOwnerUuid("");
                    this.setOwnerName("");
                }
            }

            // Drain fuel from canister/fuel item in fuel slot
            if (this.age % 5 == 0) {
                handleFuelSlotDrain();
            }
        }
    }

    private void handleFuelSlotDrain() {
        int fuelSlot = getFuelSlotIndex();
        ItemStack stack = this.trunk.getStack(fuelSlot);
        if (stack.isEmpty()) return;

        int currentFuel = getFuel();
        int maxFuel = getCarType().getMaxFuel();
        if (currentFuel >= maxFuel) return;

        int needed = maxFuel - currentFuel;

        if (stack.getItem() instanceof FuelCanisterItem) {
            int availableInCanister = FuelCanisterItem.getFuel(stack);
            if (availableInCanister > 0) {
                int transfer = Math.min(50, Math.min(needed, availableInCanister));
                FuelCanisterItem.drainFuel(stack, transfer);
                setFuel(currentFuel + transfer);

                if (FuelCanisterItem.getFuel(stack) <= 0) {
                    this.trunk.setStack(fuelSlot, new ItemStack(CandyCarMod.EMPTY_CANISTER));
                }

                if (this.age % 20 == 0) {
                    this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.6f, 1.3f);
                }
            }
        }
    }

    private void updateCarPhysics(LivingEntity driver) {
        float speed = getCarSpeed();
        CarConfig config = CarConfig.get();
        CarType type = getCarType();

        boolean hasFuel = !config.requireFuel || getFuel() > 0;

        if (this.pressingForward && hasFuel) {
            speed = Math.min(type.getMaxSpeed(), speed + type.getAcceleration());
            if (config.requireFuel && !this.getWorld().isClient()) {
                setFuel(getFuel() - 1);
            }
        } else if (this.pressingBack) {
            if (speed > 0.05f) {
                speed = Math.max(0.0f, speed - type.getAcceleration() * 2.5f);
            } else if (hasFuel) {
                speed = Math.max(-type.getReverseSpeed(), speed - type.getAcceleration());
                if (config.requireFuel && !this.getWorld().isClient()) {
                    setFuel(getFuel() - 1);
                }
            }
        } else {
            speed *= 0.94f;
            if (Math.abs(speed) < 0.005f) speed = 0.0f;
        }

        // Idle & auxiliary fuel consumption while engine is active with driver
        if (config.requireFuel && !this.getWorld().isClient()) {
            if (!this.pressingForward && !this.pressingBack && this.age % 20 == 0 && getFuel() > 0) {
                setFuel(getFuel() - 1);
            }
            if (isHeadlightsOn() && this.age % 40 == 0 && getFuel() > 0) {
                setFuel(getFuel() - 1);
            }
        }

        // Feedback if driver tries to accelerate with empty tank
        if (config.requireFuel && !hasFuel && (this.pressingForward || this.pressingBack)) {
            if (!this.getWorld().isClient() && driver instanceof PlayerEntity player && this.age % 40 == 0) {
                this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.NEUTRAL, 1.0f, 1.2f);
                player.sendMessage(Text.translatable("message.candy_car.no_fuel"), true);
            }
        }

        if (this.pressingHandbrake) {
            speed *= 0.75f;
            if (Math.abs(speed) < 0.01f) speed = 0.0f;
        }

        setCarSpeed(speed);

        float targetSteering = 0.0f;
        if (this.pressingLeft) targetSteering -= 1.0f;
        if (this.pressingRight) targetSteering += 1.0f;

        float currentSteering = getSteeringAngle();
        currentSteering += (targetSteering - currentSteering) * 0.25f;
        setSteeringAngle(currentSteering);

        if (Math.abs(speed) > 0.02f) {
            float directionMod = speed >= 0 ? 1.0f : -1.0f;
            float turnAmount = currentSteering * type.getTurnSpeed() * directionMod;
            this.setYaw(this.getYaw() + turnAmount);
        }

        double rad = Math.toRadians(this.getYaw());
        double vx = -Math.sin(rad) * speed;
        double vz = Math.cos(rad) * speed;
        double vy = this.isOnGround() ? 0.0 : Math.max(-0.8, this.getVelocity().y - 0.06);

        this.setVelocity(vx, vy, vz);
    }

    private void handleRoadkillCollisions(float speed) {
        if (!this.getWorld().isClient() && Math.abs(speed) > 0.15f) {
            Box box = this.getBoundingBox().expand(0.3);
            List<LivingEntity> mobs = this.getWorld().getEntitiesByClass(
                    LivingEntity.class,
                    box,
                    e -> !this.hasPassenger(e) && e.isAlive() && !e.isSpectator()
            );

            for (LivingEntity mob : mobs) {
                if (isImmovableNpc(mob)) {
                    setCarSpeed(0.0f);
                    this.setVelocity(0.0, this.getVelocity().y, 0.0);
                    this.setDamageWobbleTicks(6);
                    this.setDamageWobbleStrength(3.0f);
                    this.getWorld().playSound(
                            null,
                            this.getX(),
                            this.getY(),
                            this.getZ(),
                            SoundEvents.ENTITY_IRON_GOLEM_DAMAGE,
                            SoundCategory.NEUTRAL,
                            0.7f,
                            0.8f
                    );
                    break;
                }

                float damage = (float) (Math.abs(speed) * getCarType().getRoadkillMultiplier());
                mob.damage(this.getDamageSources().generic(), damage);

                double rad = Math.toRadians(this.getYaw());
                mob.takeKnockback(1.0, Math.sin(rad), -Math.cos(rad));

                this.getWorld().playSound(
                        null,
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK,
                        SoundCategory.NEUTRAL,
                        1.0f,
                        0.7f
                );

                this.setCarHealth(this.getCarHealth() - 1.5f);
                if (this.getCarHealth() <= 0.0f) {
                    this.explodeAndDrop();
                    break;
                }
            }
        }
    }

    private void handleHeadlights() {
        if (!this.getWorld().isClient()) {
            if (this.isHeadlightsOn()) {
                double rad = Math.toRadians(this.getYaw());
                double sin = Math.sin(rad);
                double cos = Math.cos(rad);

                List<BlockPos> newLightPositions = new ArrayList<>();
                int[] distances = {3, 7, 13, 21, 30};

                for (int dist : distances) {
                    double targetX = this.getX() - sin * dist;
                    double targetZ = this.getZ() + cos * dist;
                    double groundY = getGroundHeightAt(targetX, targetZ, this.getY());
                    int lightY = MathHelper.floor(groundY + 1.2);
                    BlockPos lightPos = new BlockPos(MathHelper.floor(targetX), lightY, MathHelper.floor(targetZ));

                    BlockState state = this.getWorld().getBlockState(lightPos);
                    if (state.isAir() || state.isOf(Blocks.LIGHT)) {
                        newLightPositions.add(lightPos);
                    }
                }

                for (BlockPos oldPos : this.activeLightPositions) {
                    if (!newLightPositions.contains(oldPos)) {
                        if (this.getWorld().getBlockState(oldPos).isOf(Blocks.LIGHT)) {
                            this.getWorld().removeBlock(oldPos, false);
                        }
                    }
                }

                for (BlockPos pos : newLightPositions) {
                    if (this.getWorld().getBlockState(pos).isAir()) {
                        this.getWorld().setBlockState(pos, Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 15), Block.NOTIFY_LISTENERS);
                    }
                }

                this.activeLightPositions.clear();
                this.activeLightPositions.addAll(newLightPositions);
            } else if (!this.activeLightPositions.isEmpty()) {
                clearHeadlights();
            }
        }
    }

    public void clearHeadlights() {
        for (BlockPos pos : this.activeLightPositions) {
            if (this.getWorld().getBlockState(pos).isOf(Blocks.LIGHT)) {
                this.getWorld().removeBlock(pos, false);
            }
        }
        this.activeLightPositions.clear();
    }

    private void updateTerrainTilt() {
        this.prevCarPitch = this.carPitch;
        this.prevCarRoll = this.carRoll;

        double rad = Math.toRadians(this.getYaw());
        double sin = Math.sin(rad);
        double cos = Math.cos(rad);

        // 4 wheel contact points (length 2.4, width 1.3)
        double flX = this.getX() - sin * 1.2 - cos * 0.65;
        double flZ = this.getZ() + cos * 1.2 - sin * 0.65;

        double frX = this.getX() - sin * 1.2 + cos * 0.65;
        double frZ = this.getZ() + cos * 1.2 + sin * 0.65;

        double blX = this.getX() + sin * 1.2 - cos * 0.65;
        double blZ = this.getZ() - cos * 1.2 - sin * 0.65;

        double brX = this.getX() + sin * 1.2 + cos * 0.65;
        double brZ = this.getZ() - cos * 1.2 + sin * 0.65;

        double yFL = getGroundHeightAt(flX, flZ, this.getY());
        double yFR = getGroundHeightAt(frX, frZ, this.getY());
        double yBL = getGroundHeightAt(blX, blZ, this.getY());
        double yBR = getGroundHeightAt(brX, brZ, this.getY());

        double yFront = (yFL + yFR) * 0.5;
        double yBack = (yBL + yBR) * 0.5;
        double yLeft = (yFL + yBL) * 0.5;
        double yRight = (yFR + yBR) * 0.5;

        float targetPitch;
        float targetRoll;

        if (this.isOnGround()) {
            // Front higher => pitch up (positive), Front lower => pitch down (negative)
            targetPitch = (float) Math.toDegrees(Math.atan2(yFront - yBack, 2.4));
            targetPitch = MathHelper.clamp(targetPitch, -32.0f, 32.0f);

            targetRoll = (float) Math.toDegrees(Math.atan2(yLeft - yRight, 1.3));
            targetRoll = MathHelper.clamp(targetRoll, -20.0f, 20.0f);

            // Dynamic pitch under acceleration / braking
            float speed = this.getCarSpeed();
            if (this.pressingForward) {
                targetPitch += 1.8f;
            } else if (this.pressingBack || this.pressingHandbrake) {
                if (speed > 0.08f) {
                    targetPitch -= 2.8f;
                }
            }
        } else {
            Vec3d vel = this.getVelocity();
            double hSpeed = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
            targetPitch = (float) Math.toDegrees(Math.atan2(vel.y, Math.max(0.1, hSpeed)));
            targetPitch = MathHelper.clamp(targetPitch, -40.0f, 25.0f);
            targetRoll = 0.0f;
        }

        this.carPitch += (targetPitch - this.carPitch) * 0.30f;
        this.carRoll += (targetRoll - this.carRoll) * 0.30f;
    }

    private double getGroundHeightAt(double x, double z, double currentY) {
        int bx = MathHelper.floor(x);
        int bz = MathHelper.floor(z);
        int startY = MathHelper.floor(currentY + 2.0);
        int endY = MathHelper.floor(currentY - 3.0);

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int y = startY; y >= endY; y--) {
            mutable.set(bx, y, bz);
            BlockState state = this.getWorld().getBlockState(mutable);
            if (state.isAir() || state.isOf(Blocks.LIGHT) || state.isOf(CandyCarMod.CAR_WORKSHOP_BLOCK)) continue;
            VoxelShape shape = state.getCollisionShape(this.getWorld(), mutable);
            if (!shape.isEmpty()) {
                double topY = y + shape.getMax(Direction.Axis.Y);
                if (topY <= currentY + 1.35) {
                    return topY;
                }
            }
        }
        return currentY;
    }

    private void handleParticles(float speed) {
        if (this.getWorld().isClient()) {
            if (this.getCarHealth() < getCarType().getMaxHealth() * 0.35f) {
                double rad = Math.toRadians(this.getYaw());
                double hoodX = this.getX() - Math.sin(rad) * 1.5;
                double hoodZ = this.getZ() + Math.cos(rad) * 1.5;
                this.getWorld().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, hoodX, this.getY() + 0.9, hoodZ, 0.0, 0.04, 0.0);
            }

            if (Math.abs(speed) > 0.04f) {
                double rad = Math.toRadians(this.getYaw());
                double rearX = this.getX() + Math.sin(rad) * 1.5 - Math.cos(rad) * 0.55;
                double rearZ = this.getZ() - Math.cos(rad) * 1.5 - Math.sin(rad) * 0.55;
                this.getWorld().addParticle(ParticleTypes.SMOKE, rearX, this.getY() + 0.35, rearZ, -Math.sin(rad) * 0.04, 0.02, Math.cos(rad) * 0.04);
            }

            if (this.isHeadlightsOn()) {
                double rad = Math.toRadians(this.getYaw());
                double sin = Math.sin(rad);
                double cos = Math.cos(rad);

                double leftX = this.getX() - sin * 1.9 - cos * 0.72;
                double leftZ = this.getZ() + cos * 1.9 - sin * 0.72;
                double rightX = this.getX() - sin * 1.9 + cos * 0.72;
                double rightZ = this.getZ() + cos * 1.9 + sin * 0.72;
                double headY = this.getY() + 0.65;

                double bvx = -sin * 0.35;
                double bvz = cos * 0.35;

                this.getWorld().addParticle(ParticleTypes.ELECTRIC_SPARK, leftX, headY, leftZ, bvx, 0.01, bvz);
                this.getWorld().addParticle(ParticleTypes.ELECTRIC_SPARK, rightX, headY, rightZ, bvx, 0.01, bvz);
            }
        }
    }

    public void honkHorn() {
        this.getWorld().playSound(
                null,
                this.getX(),
                this.getY(),
                this.getZ(),
                CandyCarMod.CAR_HORN,
                SoundCategory.NEUTRAL,
                2.0f,
                1.0f
        );

        if (!this.getWorld().isClient()) {
            Box alertBox = this.getBoundingBox().expand(24.0);
            List<HostileEntity> hostiles = this.getWorld().getEntitiesByClass(HostileEntity.class, alertBox, LivingEntity::isAlive);
            LivingEntity driver = this.getControllingPassenger();
            for (HostileEntity mob : hostiles) {
                if (driver != null) {
                    mob.setTarget(driver);
                }
            }
        }
    }

    public void toggleHeadlights() {
        boolean newState = !isHeadlightsOn();
        setHeadlightsOn(newState);
        this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.8f, newState ? 1.2f : 0.8f);
    }

    public void openTrunk(PlayerEntity player) {
        if (!this.canPlayerAccess(player)) {
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.PLAYERS, 0.8f, 1.0f);
            player.sendMessage(Text.translatable("message.candy_car.locked_by_owner"), true);
            return;
        }

        if (!this.getWorld().isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.openHandledScreen(new ExtendedScreenHandlerFactory<CarScreenPayload>() {
                @Override
                public CarScreenPayload getScreenOpeningData(ServerPlayerEntity player) {
                    return new CarScreenPayload(DayzCarEntity.this.getId());
                }

                @Override
                public Text getDisplayName() {
                    return Text.translatable("item.candy_car." + DayzCarEntity.this.getCarType().getItemId());
                }

                @Override
                public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory playerInventory, PlayerEntity player) {
                    return new DayzCarScreenHandler(syncId, playerInventory, DayzCarEntity.this.trunk, DayzCarEntity.this);
                }
            });
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 0.8f, 1.0f);
        }
    }

    @Override
    public ActionResult interactAt(PlayerEntity player, Vec3d hitPos, Hand hand) {
        return this.interactInternal(player, hitPos, hand);
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        return this.interactInternal(player, null, hand);
    }

    public ActionResult interactInternal(PlayerEntity player, Vec3d hitPos, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        if (stack.isOf(Items.IRON_INGOT)) {
            if (this.getCarHealth() < getCarType().getMaxHealth()) {
                if (!player.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
                this.setCarHealth(this.getCarHealth() + 50.0f);
                this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
                player.sendMessage(Text.translatable("message.candy_car.repaired", (int) getCarHealth(), (int) getCarType().getMaxHealth()), true);
                return ActionResult.SUCCESS;
            }
        }

        // Direct refueling with fuel canister in hand
        if (stack.getItem() instanceof FuelCanisterItem) {
            if (!this.canPlayerAccess(player)) {
                this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.PLAYERS, 0.6f, 1.8f);
                player.sendMessage(Text.translatable("message.candy_car.locked_by_owner"), true);
                return ActionResult.FAIL;
            }
            int currentFuel = this.getFuel();
            int maxFuel = getCarType().getMaxFuel();
            if (currentFuel < maxFuel) {
                int needed = maxFuel - currentFuel;
                int drained = FuelCanisterItem.drainFuel(stack, needed);
                if (drained > 0) {
                    this.setFuel(currentFuel + drained);
                    this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.8f, 1.3f);
                    if (FuelCanisterItem.getFuel(stack) <= 0) {
                        player.setStackInHand(hand, new ItemStack(CandyCarMod.EMPTY_CANISTER));
                    }
                    int percent = (int) ((this.getFuel() / (float) maxFuel) * 100);
                    player.sendMessage(Text.translatable("message.candy_car.refueled", percent), true);
                    return ActionResult.SUCCESS;
                }
            }
        }
        if (player.isSneaking()) {
            if (!this.canPlayerAccess(player)) {
                this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.PLAYERS, 0.6f, 1.8f);
                player.sendMessage(Text.translatable("message.candy_car.locked_by_owner"), true);
                return ActionResult.FAIL;
            }
            if (!this.getWorld().isClient()) {
                this.openTrunk(player);
            }
            return ActionResult.SUCCESS;
        }

        if (!this.canPlayerAccess(player)) {
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.PLAYERS, 0.6f, 1.8f);
            player.sendMessage(Text.translatable("message.candy_car.locked_by_owner"), true);
            return ActionResult.FAIL;
        }

        double rad = Math.toRadians(this.getYaw());
        double sin = Math.sin(rad);
        double cos = Math.cos(rad);

        double dx;
        double dz;
        if (hitPos != null) {
            dx = hitPos.x;
            dz = hitPos.z;
        } else {
            dx = player.getX() - this.getX();
            dz = player.getZ() - this.getZ();
        }

        // Transform click/player position into vehicle local coordinate space:
        // Inverting side coordinate so clicking left side selects driver and clicking right side selects passenger
        double localSide = -(dx * cos + dz * sin);
        double localForward = -dx * sin + dz * cos;

        Set<Integer> occupiedSeats = new HashSet<>();
        for (Entity p : this.getPassengerList()) {
            int sId = getSeatForPassenger(p);
            if (sId != -1) {
                occupiedSeats.add(sId);
            }
        }

        List<CarSeat> availableSeats = this.getSeats().stream()
                .filter(s -> !occupiedSeats.contains(s.id()))
                .toList();

        if (availableSeats.isEmpty()) {
            player.sendMessage(Text.translatable("message.candy_car.full"), true);
            return ActionResult.FAIL;
        }

        // Pick the available seat closest to where the player interacted in local vehicle space
        CarSeat chosenSeat = availableSeats.stream()
                .min(Comparator.comparingDouble(s -> {
                    double dSide = localSide - s.sideOffset();
                    double dForward = localForward - s.forwardOffset();
                    return dSide * dSide + dForward * dForward;
                }))
                .orElse(availableSeats.get(0));

        // Assign immediately on both client and server
        this.seatAssignment.put(player.getUuid(), chosenSeat.id());

        if (!this.getWorld().isClient()) {
            syncSeats();
            player.startRiding(this);
        }
        return ActionResult.SUCCESS;
    }

    public void killAndDropItem(Item item) {
        this.kill();
        if (this.getWorld().getGameRules().getBoolean(GameRules.DO_ENTITY_DROPS)) {
            ItemStack stack = new ItemStack(item);
            this.dropStack(stack);
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (this.isRemoved() || this.isExploding) return false;
        if (this.isInvulnerableTo(source)) return false;

        if (source.getAttacker() instanceof PlayerEntity player && player.isSneaking() && this.getPassengerList().isEmpty()) {
            if (!this.canPlayerAccess(player)) {
                this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.PLAYERS, 0.6f, 1.8f);
                player.sendMessage(Text.translatable("message.candy_car.locked_by_owner"), true);
                return false;
            }
            if (!this.getWorld().isClient()) {
                this.killAndDropItem(this.asItem());
                ItemScatterer.spawn(this.getWorld(), this, this.trunk);
            }
            return true;
        }

        setCarHealth(getCarHealth() - amount);
        setDamageWobbleTicks(10);
        setDamageWobbleStrength(amount * 2.0f);

        this.getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_IRON_GOLEM_DAMAGE, SoundCategory.NEUTRAL, 1.0f, 1.0f);

        if (getCarHealth() <= 0.0f) {
            explodeAndDrop();
        }
        return true;
    }

    public void explodeAndDrop() {
        if (!this.getWorld().isClient()) {
            if (this.isRemoved() || this.isExploding) return;
            this.isExploding = true;

            double x = this.getX();
            double y = this.getY();
            double z = this.getZ();

            this.removeAllPassengers();

            this.clearHeadlights();

            this.discard();

            this.getWorld().createExplosion(null, x, y, z, 2.5f, World.ExplosionSourceType.NONE);

            for (int i = 0; i < this.trunk.size(); i++) {
                ItemStack stack = this.trunk.getStack(i);
                if (!stack.isEmpty()) {
                    ItemScatterer.spawn(this.getWorld(), x, y + 0.5, z, stack.copy());
                }
            }
            ItemScatterer.spawn(this.getWorld(), x, y + 0.5, z, new ItemStack(Items.IRON_INGOT, 4));
            ItemScatterer.spawn(this.getWorld(), x, y + 0.5, z, new ItemStack(Items.IRON_BLOCK, 1));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason == RemovalReason.UNLOADED_WITH_PLAYER) {
            this.removeAllPassengers();
            return;
        }
        if (!this.getWorld().isClient()) {
            clearHeadlights();
        }
        super.remove(reason);
    }

    @Override
    public Text getDefaultName() {
        return Text.translatable("item.candy_car." + this.getCarType().getItemId());
    }

    public Item asItem() {
        return CandyCarMod.getCarItem(this.getCarType());
    }

    @Override
    public boolean shouldSave() {
        return true;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.contains("CarType")) setCarType(CarType.fromId(nbt.getString("CarType")));
        if (nbt.contains("Health")) setCarHealth(nbt.getFloat("Health"));
        if (nbt.contains("Fuel")) setFuel(nbt.getInt("Fuel"));
        if (nbt.contains("Headlights")) setHeadlightsOn(nbt.getBoolean("Headlights"));
        if (nbt.contains("Locked")) setLocked(nbt.getBoolean("Locked"));
        if (nbt.contains("OwnerUuid")) setOwnerUuid(nbt.getString("OwnerUuid"));
        if (nbt.contains("OwnerName")) setOwnerName(nbt.getString("OwnerName"));

        for (int i = 0; i < MAX_INVENTORY_SIZE; i++) {
            this.trunkItems.set(i, ItemStack.EMPTY);
            this.trunk.setStack(i, ItemStack.EMPTY);
        }
        Inventories.readNbt(nbt, this.trunkItems, this.getRegistryManager());
        for (int i = 0; i < MAX_INVENTORY_SIZE; i++) {
            this.trunk.setStack(i, this.trunkItems.get(i));
        }

        if (nbt.contains("Seats", NbtElement.COMPOUND_TYPE)) {
            NbtCompound seatsNbt = nbt.getCompound("Seats");
            this.seatAssignment.clear();
            for (String key : seatsNbt.getKeys()) {
                try {
                    this.seatAssignment.put(UUID.fromString(key), seatsNbt.getInt(key));
                } catch (IllegalArgumentException ignored) {
                }
            }
            syncSeats();
        }
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putString("CarType", getCarType().getId());
        nbt.putFloat("Health", getCarHealth());
        nbt.putInt("Fuel", getFuel());
        nbt.putBoolean("Headlights", isHeadlightsOn());
        nbt.putBoolean("Locked", isLocked());
        nbt.putString("OwnerUuid", getOwnerUuid());
        nbt.putString("OwnerName", getOwnerName());

        for (int i = 0; i < MAX_INVENTORY_SIZE; i++) {
            this.trunkItems.set(i, this.trunk.getStack(i));
        }
        Inventories.writeNbt(nbt, this.trunkItems, this.getRegistryManager());

        NbtCompound seatsNbt = new NbtCompound();
        for (Map.Entry<UUID, Integer> entry : this.seatAssignment.entrySet()) {
            seatsNbt.putInt(entry.getKey().toString(), entry.getValue());
        }
        nbt.put("Seats", seatsNbt);
    }
}
