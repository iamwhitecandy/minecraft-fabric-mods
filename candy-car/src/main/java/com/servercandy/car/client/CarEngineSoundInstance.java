package com.servercandy.car.client;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.entity.DayzCarEntity;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

public class CarEngineSoundInstance extends MovingSoundInstance {
    private final DayzCarEntity car;

    public CarEngineSoundInstance(DayzCarEntity car) {
        super(CandyCarMod.CAR_DRIVE, SoundCategory.NEUTRAL, Random.create());
        this.car = car;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = 0.1f;
        this.x = (float) car.getX();
        this.y = (float) car.getY();
        this.z = (float) car.getZ();
    }

    @Override
    public void tick() {
        if (this.car.isRemoved() || !this.car.hasPassengers()) {
            this.setDone();
            return;
        }

        this.x = (float) this.car.getX();
        this.y = (float) this.car.getY();
        this.z = (float) this.car.getZ();

        float speed = Math.abs(this.car.getCarSpeed());
        float speedRatio = MathHelper.clamp(speed / 0.65f, 0.0f, 1.0f);

        float targetVolume = 0.55f + (speedRatio * 0.45f);
        float targetPitch = 0.70f + (speedRatio * 0.75f);

        this.volume = MathHelper.lerp(0.15f, this.volume, targetVolume);
        this.pitch = MathHelper.lerp(0.15f, this.pitch, targetPitch);
    }
}
