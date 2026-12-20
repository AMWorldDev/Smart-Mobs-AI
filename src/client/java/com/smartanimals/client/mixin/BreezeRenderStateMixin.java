package com.smartanimals.client.mixin;

import com.smartanimals.client.render.BreezeRenderStateAccess;

import net.minecraft.client.renderer.entity.state.BreezeRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BreezeRenderState.class)
public class BreezeRenderStateMixin implements BreezeRenderStateAccess {

    private static final float WALL_PITCH_RATE = 420.0F;

    @Unique
    private boolean smartAnimals$breezeDecoy;

    @Unique
    private int smartAnimals$climbMode;

    @Unique
    private float smartAnimals$wallPitch;

    @Unique
    private long smartAnimals$pitchStamp;

    @Override
    public boolean smartAnimals$isDecoy() {
        return this.smartAnimals$breezeDecoy;
    }

    @Override
    public void smartAnimals$setDecoy(boolean value) {
        this.smartAnimals$breezeDecoy = value;
    }

    @Override
    public int smartAnimals$getClimbMode() {
        return this.smartAnimals$climbMode;
    }

    @Override
    public void smartAnimals$setClimbMode(int mode) {
        this.smartAnimals$climbMode = mode;
    }

    @Override
    public float smartAnimals$wallPitch() {
        return this.smartAnimals$wallPitch;
    }

    @Override
    public void smartAnimals$advanceWallPitch(float target) {
        long now = System.currentTimeMillis();
        long previous = this.smartAnimals$pitchStamp;
        this.smartAnimals$pitchStamp = now;

        if (previous == 0L) {
            this.smartAnimals$wallPitch = target;
            return;
        }

        float step = WALL_PITCH_RATE * Math.min(0.1F, (now - previous) / 1000.0F);
        float delta = target - this.smartAnimals$wallPitch;

        if (Math.abs(delta) <= step) {
            this.smartAnimals$wallPitch = target;
        } else {
            this.smartAnimals$wallPitch += Math.signum(delta) * step;
        }
    }
}
