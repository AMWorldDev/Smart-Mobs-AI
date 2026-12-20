package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.ChickenScareAnimator;
import com.smartanimals.client.render.AnimalScareRenderState;

import net.minecraft.client.model.animal.chicken.AdultChickenModel;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdultChickenModel.class)
public class ChickenScareAdultModelMixin {

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/ChickenRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$scarePose(ChickenRenderState state, CallbackInfo ci) {
        ChickenScareAnimator.apply(
                (net.minecraft.client.model.Model<?>) (Object) this,
                ((AnimalScareRenderState) state).sa$scareAge());
    }
}
