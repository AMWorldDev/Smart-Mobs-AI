package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.SlimeStickyAnimator;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(SlimeModel.class)
public abstract class SlimeStickyModelMixin {

    public void setupAnim(Object state) {
        if (state instanceof SlimeRenderState slimeState) {
            SlimeStickyAnimator.apply((Model<?>) (Object) this, slimeState);
        }
    }
}
