package com.smartanimals.client.mixin;

import com.smartanimals.client.render.AnimalScareRenderState;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntityRenderState.class)
public class AnimalScareRenderStateMixin implements AnimalScareRenderState {

    private float saScareAge = -1.0F;

    @Override
    public float sa$scareAge() {
        return this.saScareAge;
    }

    @Override
    public void sa$setScareAge(float age) {
        this.saScareAge = age;
    }
}
