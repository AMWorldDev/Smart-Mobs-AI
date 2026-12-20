package com.smartanimals.client.mixin;

import com.smartanimals.client.render.CatSleepRenderState;

import net.minecraft.client.renderer.entity.state.CatRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@SuppressWarnings("AddedMixinMissesClass")
@Mixin(CatRenderState.class)
public class CatRenderStateMixin implements CatSleepRenderState {

    @Unique
    private int saSleepPhase;
    @Unique
    private float saSleepAge;
    @Unique
    private boolean saManualSleep;

    @Override
    public int sa$sleepPhase() {
        return this.saSleepPhase;
    }

    @Override
    public float sa$sleepAge() {
        return this.saSleepAge;
    }

    @Override
    public boolean sa$isManualSleep() {
        return this.saManualSleep;
    }

    @Override
    public void sa$setSleepPhase(int phase) {
        this.saSleepPhase = phase;
    }

    @Override
    public void sa$setSleepAge(float age) {
        this.saSleepAge = age;
    }

    @Override
    public void sa$setManualSleep(boolean manual) {
        this.saManualSleep = manual;
    }
}
