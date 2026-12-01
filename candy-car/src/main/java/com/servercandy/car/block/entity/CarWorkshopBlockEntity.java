package com.servercandy.car.block.entity;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.config.CarConfig;
import com.servercandy.car.network.WorkshopScreenPayload;
import com.servercandy.car.screen.CarWorkshopScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public class CarWorkshopBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<WorkshopScreenPayload> {
    public CarWorkshopBlockEntity(BlockPos pos, BlockState state) {
        super(CandyCarMod.CAR_WORKSHOP_BLOCK_ENTITY, pos, state);
    }

    @Override
    public WorkshopScreenPayload getScreenOpeningData(ServerPlayerEntity player) {
        return new WorkshopScreenPayload(this.pos, CarConfig.get().toJson());
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("container.candy_car.car_workshop");
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new CarWorkshopScreenHandler(
                syncId,
                playerInventory,
                ScreenHandlerContext.create(this.world, this.pos),
                this.pos,
                CarConfig.get()
        );
    }
}
