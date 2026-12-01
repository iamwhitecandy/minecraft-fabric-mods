package com.servercandy.car.item;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.entity.CarType;
import com.servercandy.car.entity.DayzCarEntity;
import com.servercandy.car.config.CarConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public class DayzCarItem extends Item {
    private final CarType carType;

    public DayzCarItem(Settings settings, CarType carType) {
        super(settings);
        this.carType = carType;
    }

    public DayzCarItem(CarType carType, Settings settings) {
        this(settings, carType);
    }

    public DayzCarItem(Settings settings) {
        this(settings, CarType.OFFROADER);
    }

    public CarType getCarType() {
        return this.carType;
    }

    public static boolean spawnCar(ServerWorld serverWorld, BlockPos targetPos, float yaw, PlayerEntity player, CarType carType, ItemStack stack) {
        DayzCarEntity car = new DayzCarEntity(CandyCarMod.DAYZ_CAR_ENTITY_TYPE, serverWorld, carType);
        car.setFuel(carType.getMaxFuel() / 3);
        if (player != null) {
            car.setLocked(true);
            car.setOwnerUuid(player.getUuidAsString());
            car.setOwnerName(player.getName().getString());
        }
        car.refreshPositionAndAngles(
                targetPos.getX() + 0.5,
                targetPos.getY(),
                targetPos.getZ() + 0.5,
                yaw,
                0.0f
        );
        serverWorld.spawnEntity(car);
        serverWorld.playSound(null, targetPos, SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.BLOCKS, 0.8f, 1.0f);

        if (player == null || !player.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        return true;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!context.getWorld().isClient() && context.getWorld() instanceof ServerWorld serverWorld) {
            BlockPos targetPos = context.getBlockPos().offset(context.getSide());
            spawnCar(serverWorld, targetPos, context.getPlayerYaw(), context.getPlayer(), this.carType, context.getStack());
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public net.minecraft.util.TypedActionResult<ItemStack> use(net.minecraft.world.World world, PlayerEntity user, net.minecraft.util.Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        net.minecraft.util.hit.HitResult hit = user.raycast(5.0, 0.0f, false);
        if (hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && hit instanceof net.minecraft.util.hit.BlockHitResult blockHit) {
            if (!world.isClient() && world instanceof ServerWorld serverWorld) {
                BlockPos targetPos = blockHit.getBlockPos().offset(blockHit.getSide());
                spawnCar(serverWorld, targetPos, user.getYaw(), user, this.carType, stack);
            }
            return net.minecraft.util.TypedActionResult.success(stack, world.isClient());
        }
        return net.minecraft.util.TypedActionResult.pass(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.world.World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient() && world instanceof ServerWorld serverWorld && entity instanceof ServerPlayerEntity player) {
            if (!player.isCreative() && !CarConfig.get().canTakeCarToInventory) {
                if (stack.getCount() > 0) {
                    stack.decrement(1);
                    DayzCarEntity car = new DayzCarEntity(CandyCarMod.DAYZ_CAR_ENTITY_TYPE, serverWorld, this.carType);
                    car.setFuel(this.carType.getMaxFuel() / 3);
                    car.setLocked(true);
                    car.setOwnerUuid(player.getUuidAsString());
                    car.setOwnerName(player.getName().getString());
                    car.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0.0f);
                    world.spawnEntity(car);
                    serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
                    serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(), CandyCarMod.CAR_START, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    car.assignDriver(player);
                    player.startRiding(car);
                    player.sendMessage(Text.translatable("message.candy_car.auto_spawned"), true);
                }
            }
        }
    }
}
