package com.smartanimals.client.mixin;

import com.smartanimals.client.render.ChickenPerchRenderState;

import net.minecraft.client.renderer.entity.state.ChickenRenderState;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(ChickenRenderState.class)
public class ChickenRenderStateMixin implements ChickenPerchRenderState {

    private boolean saPerching;
    private float saPerchAge;

    @Override
    public boolean sa$isPerching() {
        return this.saPerching;
    }

    @Override
    public float sa$perchAge() {
        return this.saPerchAge;
    }

    @Override
    public void sa$setPerching(boolean perching) {
        this.saPerching = perching;
    }

    @Override
    public void sa$setPerchAge(float perchAge) {
        this.saPerchAge = perchAge;
    }
}
