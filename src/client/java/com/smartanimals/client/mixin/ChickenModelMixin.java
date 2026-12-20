package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.ChickenPerchAnimator;
import com.smartanimals.client.render.ChickenPerchRenderState;

import net.minecraft.client.model.animal.chicken.ChickenModel;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChickenModel.class)
public class ChickenModelMixin {

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/ChickenRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$perchPose(ChickenRenderState state, CallbackInfo ci) {

        ChickenPerchRenderState perch = (ChickenPerchRenderState) state;
        ChickenPerchAnimator.apply(
                (net.minecraft.client.model.Model<?>) (Object) this,
                perch.sa$isPerching(),
                perch.sa$perchAge());
    }
}
