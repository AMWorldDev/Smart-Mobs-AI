package com.smartanimals.client.mixin;

import com.smartanimals.client.render.FallingSpikeRenderStateAccess;

import net.minecraft.client.renderer.entity.state.FallingBlockRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(FallingBlockRenderState.class)
public class FallingSpikeRenderStateMixin implements FallingSpikeRenderStateAccess {
    @Unique
    private float smartAnimals$tiltAxisX;

    @Unique
    private float smartAnimals$tiltAxisZ;

    @Unique
    private float smartAnimals$tiltAngle;

    @Override
    public void smartAnimals$setFlightTilt(float axisX, float axisZ, float angle) {
        this.smartAnimals$tiltAxisX = axisX;
        this.smartAnimals$tiltAxisZ = axisZ;
        this.smartAnimals$tiltAngle = angle;
    }

    @Override
    public float smartAnimals$getTiltAxisX() {
        return this.smartAnimals$tiltAxisX;
    }

    @Override
    public float smartAnimals$getTiltAxisZ() {
        return this.smartAnimals$tiltAxisZ;
    }

    @Override
    public float smartAnimals$getTiltAngle() {
        return this.smartAnimals$tiltAngle;
    }
}
