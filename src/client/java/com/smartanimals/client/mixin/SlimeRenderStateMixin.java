package com.smartanimals.client.mixin;

import com.smartanimals.client.render.SlimeStickyRenderState;

import net.minecraft.client.renderer.entity.state.SlimeRenderState;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(SlimeRenderState.class)
public class SlimeRenderStateMixin implements SlimeStickyRenderState {
    private int smartAnimals$stickyPhase;
    private float smartAnimals$stickyAge;

    @Override
    public int sa$stickyPhase() {
        return smartAnimals$stickyPhase;
    }

    @Override
    public void sa$setStickyPhase(int phase) {
        smartAnimals$stickyPhase = phase;
    }

    @Override
    public float sa$stickyAge() {
        return smartAnimals$stickyAge;
    }

    @Override
    public void sa$setStickyAge(float age) {
        smartAnimals$stickyAge = age;
    }
}
