package com.smartanimals.client.mixin;

import com.smartanimals.client.render.EndermanBucketAnimationRenderState;

import net.minecraft.client.renderer.entity.state.EndermanRenderState;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(EndermanRenderState.class)
public class EndermanBucketRenderStateMixin implements EndermanBucketAnimationRenderState {
    private int smartAnimals$bucketAnimationPhase;
    private float smartAnimals$bucketAnimationAge = -1.0F;

    @Override
    public int smartAnimals$bucketAnimationPhase() {
        return smartAnimals$bucketAnimationPhase;
    }

    @Override
    public void smartAnimals$setBucketAnimationPhase(int phase) {
        smartAnimals$bucketAnimationPhase = phase;
    }

    @Override
    public float smartAnimals$bucketAnimationAge() {
        return smartAnimals$bucketAnimationAge;
    }

    @Override
    public void smartAnimals$setBucketAnimationAge(float age) {
        smartAnimals$bucketAnimationAge = age;
    }
}
