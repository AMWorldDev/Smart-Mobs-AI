package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.SheepScareAnimator;
import com.smartanimals.client.render.AnimalScareRenderState;

import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(QuadrupedModel.class)
public class QuadrupedScareModelMixin {

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$scarePose(LivingEntityRenderState state, CallbackInfo ci) {
        SheepScareAnimator.apply(
                (net.minecraft.client.model.Model<?>) (Object) this,
                ((AnimalScareRenderState) state).sa$scareAge());
    }
}
