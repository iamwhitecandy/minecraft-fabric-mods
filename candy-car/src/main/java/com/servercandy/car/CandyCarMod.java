package com.servercandy.car;

import com.servercandy.car.block.CarWorkshopBlock;
import com.servercandy.car.block.entity.CarWorkshopBlockEntity;
import com.servercandy.car.config.CarConfig;
import com.servercandy.car.entity.CarType;
import com.servercandy.car.entity.DayzCarEntity;
import com.servercandy.car.item.DayzCarItem;
import com.servercandy.car.item.FuelCanisterItem;
import com.servercandy.car.network.CarActionC2SPacket;
import com.servercandy.car.network.CarInputC2SPacket;
import com.servercandy.car.network.CarScreenPayload;
import com.servercandy.car.network.CraftCarC2SPacket;
import com.servercandy.car.network.WorkshopScreenPayload;
import com.servercandy.car.screen.CarWorkshopScreenHandler;
import com.servercandy.car.screen.DayzCarScreenHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Map;

public class CandyCarMod implements ModInitializer {
    public static final String MOD_ID = "candy_car";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Identifier CANDY_CAR_INTERACT_PHASE = Identifier.of(MOD_ID, "interact_phase");

    public static final EntityType<DayzCarEntity> DAYZ_CAR_ENTITY_TYPE = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "dayz_car"),
            EntityType.Builder.<DayzCarEntity>create(DayzCarEntity::new, SpawnGroup.MISC)
                    .dimensions(2.4f, 1.8f)
                    .maxTrackingRange(10)
                    .trackingTickInterval(3)
                    .build("dayz_car")
    );

    public static final Item CAR_HATCHBACK = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_hatchback"),
            new DayzCarItem(CarType.HATCHBACK, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_SEDAN = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_sedan"),
            new DayzCarItem(CarType.SEDAN, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_COUPE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_coupe"),
            new DayzCarItem(CarType.COUPE, new Item.Settings().maxCount(1))
    );

    public static final Item DAYZ_CAR_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "dayz_car"),
            new DayzCarItem(CarType.OFFROADER, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_PICKUP = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_pickup"),
            new DayzCarItem(CarType.PICKUP, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_POLICE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_police"),
            new DayzCarItem(CarType.POLICE, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_AMBULANCE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_ambulance"),
            new DayzCarItem(CarType.AMBULANCE, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_BUGGY = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_buggy"),
            new DayzCarItem(CarType.BUGGY, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_MILITARY_SUV = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_military_suv"),
            new DayzCarItem(CarType.MILITARY_SUV, new Item.Settings().maxCount(1))
    );

    public static final Item CAR_MILITARY_TRUCK = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_military_truck"),
            new DayzCarItem(CarType.MILITARY_TRUCK, new Item.Settings().maxCount(1))
    );

    public static Item getCarItem(CarType type) {
        if (type == null) return DAYZ_CAR_ITEM;
        return switch (type) {
            case HATCHBACK -> CAR_HATCHBACK;
            case SEDAN -> CAR_SEDAN;
            case COUPE -> CAR_COUPE;
            case OFFROADER -> DAYZ_CAR_ITEM;
            case PICKUP -> CAR_PICKUP;
            case POLICE -> CAR_POLICE;
            case AMBULANCE -> CAR_AMBULANCE;
            case BUGGY -> CAR_BUGGY;
            case MILITARY_SUV -> CAR_MILITARY_SUV;
            case MILITARY_TRUCK -> CAR_MILITARY_TRUCK;
        };
    }

    public static final Item FUEL_CANISTER = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "fuel_canister"),
            new FuelCanisterItem(new Item.Settings())
    );

    public static final Item EMPTY_CANISTER = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "empty_canister"),
            new Item(new Item.Settings().maxCount(16))
    );

    public static final Item CAR_WHEEL = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_wheel"),
            new Item(new Item.Settings().maxCount(16))
    );

    public static final Item CAR_SEAT = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_seat"),
            new Item(new Item.Settings().maxCount(16))
    );

    public static final Item CAR_CHASSIS = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_chassis"),
            new Item(new Item.Settings().maxCount(4))
    );

    public static final Item CAR_ENGINE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_engine"),
            new Item(new Item.Settings().maxCount(4))
    );

    public static final Block CAR_WORKSHOP_BLOCK = Registry.register(
            Registries.BLOCK,
            Identifier.of(MOD_ID, "car_workshop"),
            new CarWorkshopBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.IRON_GRAY)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .strength(3.5f)
                    .sounds(BlockSoundGroup.METAL)
                    .nonOpaque())
    );

    public static final Item CAR_WORKSHOP_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "car_workshop"),
            new BlockItem(CAR_WORKSHOP_BLOCK, new Item.Settings())
    );

    public static final BlockEntityType<CarWorkshopBlockEntity> CAR_WORKSHOP_BLOCK_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(MOD_ID, "car_workshop"),
            FabricBlockEntityTypeBuilder.create(CarWorkshopBlockEntity::new, CAR_WORKSHOP_BLOCK).build()
    );

    public static final ScreenHandlerType<DayzCarScreenHandler> CAR_SCREEN_HANDLER = Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "car_screen"),
            new ExtendedScreenHandlerType<>(DayzCarScreenHandler::new, CarScreenPayload.CODEC)
    );

    public static final ScreenHandlerType<CarWorkshopScreenHandler> CAR_WORKSHOP_SCREEN_HANDLER = Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "car_workshop"),
            new ExtendedScreenHandlerType<>(CarWorkshopScreenHandler::new, WorkshopScreenPayload.CODEC)
    );

    public static final Identifier CAR_START_ID = Identifier.of(MOD_ID, "car_start");
    public static final SoundEvent CAR_START = Registry.register(Registries.SOUND_EVENT, CAR_START_ID, SoundEvent.of(CAR_START_ID));

    public static final Identifier CAR_IDLE_ID = Identifier.of(MOD_ID, "car_idle");
    public static final SoundEvent CAR_IDLE = Registry.register(Registries.SOUND_EVENT, CAR_IDLE_ID, SoundEvent.of(CAR_IDLE_ID));

    public static final Identifier CAR_DRIVE_ID = Identifier.of(MOD_ID, "car_drive");
    public static final SoundEvent CAR_DRIVE = Registry.register(Registries.SOUND_EVENT, CAR_DRIVE_ID, SoundEvent.of(CAR_DRIVE_ID));

    public static final Identifier CAR_HORN_ID = Identifier.of(MOD_ID, "car_horn");
    public static final SoundEvent CAR_HORN = Registry.register(Registries.SOUND_EVENT, CAR_HORN_ID, SoundEvent.of(CAR_HORN_ID));

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Candy Car (DayZ Vehicles lineup)...");
        CarConfig.load();

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(CAR_HATCHBACK);
            entries.add(CAR_SEDAN);
            entries.add(CAR_COUPE);
            entries.add(DAYZ_CAR_ITEM);
            entries.add(CAR_PICKUP);
            entries.add(CAR_POLICE);
            entries.add(CAR_AMBULANCE);
            entries.add(CAR_BUGGY);
            entries.add(CAR_MILITARY_SUV);
            entries.add(CAR_MILITARY_TRUCK);
            entries.add(FUEL_CANISTER);
            entries.add(EMPTY_CANISTER);
            entries.add(CAR_WHEEL);
            entries.add(CAR_SEAT);
            entries.add(CAR_CHASSIS);
            entries.add(CAR_ENGINE);
            entries.add(CAR_WORKSHOP_ITEM);
        });

        PayloadTypeRegistry.playC2S().register(CarInputC2SPacket.ID, CarInputC2SPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(CarActionC2SPacket.ID, CarActionC2SPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(CraftCarC2SPacket.ID, CraftCarC2SPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(CarScreenPayload.ID, CarScreenPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(WorkshopScreenPayload.ID, WorkshopScreenPayload.CODEC);

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (stack.getItem() instanceof DayzCarItem carItem) {
                if (!world.isClient() && world instanceof ServerWorld serverWorld) {
                    BlockPos targetPos = hitResult.getBlockPos().offset(hitResult.getSide());
                    DayzCarItem.spawnCar(serverWorld, targetPos, player.getYaw(), player, carItem.getCarType(), stack);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });

        UseEntityCallback.EVENT.addPhaseOrdering(CANDY_CAR_INTERACT_PHASE, Event.DEFAULT_PHASE);
        UseEntityCallback.EVENT.register(CANDY_CAR_INTERACT_PHASE, (player, world, hand, entity, hitResult) -> {
            if (entity instanceof DayzCarEntity car) {
                Vec3d hitPos = (hitResult instanceof EntityHitResult entityHit)
                        ? entityHit.getPos().subtract(car.getPos())
                        : null;
                ActionResult result = car.interactInternal(player, hitPos, hand);
                if (result != ActionResult.PASS) {
                    return result;
                }
            }
            return ActionResult.PASS;
        });

        ServerPlayNetworking.registerGlobalReceiver(CarInputC2SPacket.ID, (payload, context) -> {
            context.server().execute(() -> {
                if (context.player().getVehicle() instanceof DayzCarEntity car) {
                    if (car.getControllingPassenger() == context.player()) {
                        car.setInputs(payload.left(), payload.right(), payload.forward(), payload.back(), payload.handbrake());
                    }
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(CarActionC2SPacket.ID, (payload, context) -> {
            context.server().execute(() -> {
                if (payload.action() == CarActionC2SPacket.ACTION_TOGGLE_LOCK) {
                    if (context.player().getVehicle() instanceof DayzCarEntity car) {
                        car.toggleLock(context.player());
                    } else if (context.player().currentScreenHandler instanceof DayzCarScreenHandler carScreen && carScreen.getCar() != null) {
                        if (context.player().getVehicle() == carScreen.getCar()) {
                            carScreen.getCar().toggleLock(context.player());
                        }
                    }
                    return;
                }

                if (context.player().getVehicle() instanceof DayzCarEntity car) {
                    if (car.getControllingPassenger() == context.player()) {
                        if (payload.action() == CarActionC2SPacket.ACTION_HORN) {
                            car.honkHorn();
                        } else if (payload.action() == CarActionC2SPacket.ACTION_TOGGLE_LIGHTS) {
                            car.toggleHeadlights();
                        } else if (payload.action() == CarActionC2SPacket.ACTION_OPEN_TRUNK) {
                            car.openTrunk(context.player());
                        }
                    }
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(CraftCarC2SPacket.ID, (payload, context) -> {
            context.server().execute(() -> {
                net.minecraft.server.network.ServerPlayerEntity player = context.player();
                BlockPos workshopPos = payload.workshopPos();
                if (player.squaredDistanceTo(workshopPos.toCenterPos()) > 64.0) return;

                CarType carType = CarType.fromId(payload.carTypeId());
                CarConfig.CarWorkshopRecipe recipe = CarConfig.get().workshopRecipes.get(carType.getId());
                if (recipe == null || recipe.ingredients == null || recipe.ingredients.isEmpty()) return;

                for (Map.Entry<String, Integer> entry : recipe.ingredients.entrySet()) {
                    Identifier id = Identifier.tryParse(entry.getKey());
                    if (id == null) return;
                    Item item = Registries.ITEM.get(id);
                    if (item == Items.AIR) return;

                    int available = 0;
                    for (ItemStack s : player.getInventory().main) {
                        if (s.isOf(item)) available += s.getCount();
                    }

                    if (available < entry.getValue()) {
                        player.sendMessage(Text.translatable("message.candy_car.missing_ingredients"), true);
                        return;
                    }
                }

                for (Map.Entry<String, Integer> entry : recipe.ingredients.entrySet()) {
                    Identifier id = Identifier.tryParse(entry.getKey());
                    Item item = Registries.ITEM.get(id);
                    int needed = entry.getValue();

                    for (int i = 0; i < player.getInventory().main.size() && needed > 0; i++) {
                        ItemStack s = player.getInventory().main.get(i);
                        if (s.isOf(item)) {
                            int take = Math.min(needed, s.getCount());
                            s.decrement(take);
                            needed -= take;
                        }
                    }
                }

                ServerWorld world = player.getServerWorld();
                if (CarConfig.get().canTakeCarToInventory) {
                    ItemStack carItem = new ItemStack(CandyCarMod.getCarItem(carType));
                    player.giveItemStack(carItem);
                    world.playSound(null, workshopPos, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
                    player.sendMessage(Text.translatable("message.candy_car.car_crafted_item"), true);
                } else {
                    BlockState state = world.getBlockState(workshopPos);
                    Direction facing = Direction.NORTH;
                    if (state.isOf(CandyCarMod.CAR_WORKSHOP_BLOCK) && state.contains(CarWorkshopBlock.FACING)) {
                        facing = state.get(CarWorkshopBlock.FACING);
                    }

                    CarSpawnLocation spawnLoc = findCarSpawnLocation(world, workshopPos, facing, carType);

                    DayzCarEntity car = new DayzCarEntity(CandyCarMod.DAYZ_CAR_ENTITY_TYPE, world, carType);
                    car.setFuel(carType.getMaxFuel() / 3);
                    car.setLocked(true);
                    car.setOwnerUuid(player.getUuidAsString());
                    car.setOwnerName(player.getName().getString());
                    car.refreshPositionAndAngles(spawnLoc.pos().x, spawnLoc.pos().y, spawnLoc.pos().z, spawnLoc.yaw(), 0.0f);

                    world.spawnEntity(car);
                    BlockPos soundPos = BlockPos.ofFloored(spawnLoc.pos());
                    world.playSound(null, soundPos, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
                    world.playSound(null, soundPos, CandyCarMod.CAR_START, SoundCategory.PLAYERS, 1.0f, 1.0f);

                    player.closeHandledScreen();
                    car.assignDriver(player);
                    player.startRiding(car);
                    player.sendMessage(Text.translatable("message.candy_car.car_crafted_spawned"), true);
                }
            });
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            net.minecraft.server.network.ServerPlayerEntity player = handler.getPlayer();
            if (player.hasVehicle() && player.getVehicle() instanceof DayzCarEntity ridingCar) {
                player.stopRiding();
                if (ridingCar.isLocked() && player.getUuidAsString().equals(ridingCar.getOwnerUuid())) {
                    ridingCar.setLocked(false);
                    ridingCar.setOwnerUuid("");
                    ridingCar.setOwnerName("");
                }
            }
            String disconnectedUuid = player.getUuidAsString();
            for (ServerWorld world : server.getWorlds()) {
                for (Entity entity : world.iterateEntities()) {
                    if (entity instanceof DayzCarEntity car) {
                        if (car.isLocked() && disconnectedUuid.equals(car.getOwnerUuid())) {
                            car.setLocked(false);
                            car.setOwnerUuid("");
                            car.setOwnerName("");
                            car.getWorld().playSound(null, car.getX(), car.getY(), car.getZ(),
                                    SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.PLAYERS, 0.8f, 1.2f);
                        }
                    }
                }
            }
        });

        LOGGER.info("Candy Car initialized successfully.");
    }

    public record CarSpawnLocation(Vec3d pos, float yaw) {}

    public static CarSpawnLocation findCarSpawnLocation(ServerWorld world, BlockPos workshopPos, Direction facing, CarType carType) {
        int primaryDist = (carType == CarType.MILITARY_TRUCK) ? 5 : 4;
        Direction[] directionsToTry = new Direction[]{
                facing,
                facing.rotateYClockwise(),
                facing.rotateYCounterclockwise(),
                facing.getOpposite()
        };

        for (Direction dir : directionsToTry) {
            int[] dists = (dir == facing)
                    ? ((carType == CarType.MILITARY_TRUCK) ? new int[]{5, 4, 6, 3} : new int[]{4, 3, 5, 2})
                    : new int[]{4, 3, 5};

            for (int dist : dists) {
                BlockPos targetXZ = workshopPos.offset(dir, dist);
                // Scan Y from +2 down to -3 relative to workshop
                for (int dy = 2; dy >= -3; dy--) {
                    BlockPos groundPos = targetXZ.up(dy);
                    BlockState groundState = world.getBlockState(groundPos);
                    VoxelShape shape = groundState.getCollisionShape(world, groundPos);
                    if (!shape.isEmpty()) {
                        BlockPos air1 = groundPos.up();
                        BlockPos air2 = groundPos.up(2);
                        BlockState s1 = world.getBlockState(air1);
                        BlockState s2 = world.getBlockState(air2);

                        if (s1.getCollisionShape(world, air1).isEmpty() && s2.getCollisionShape(world, air2).isEmpty()) {
                            double topY = groundPos.getY() + shape.getMax(Direction.Axis.Y) + 0.05;
                            return new CarSpawnLocation(new Vec3d(targetXZ.getX() + 0.5, topY, targetXZ.getZ() + 0.5), dir.asRotation());
                        }
                    }
                }
            }
        }

        BlockPos fallback = workshopPos.offset(facing, primaryDist);
        return new CarSpawnLocation(new Vec3d(fallback.getX() + 0.5, workshopPos.getY() + 0.05, fallback.getZ() + 0.5), facing.asRotation());
    }
}
