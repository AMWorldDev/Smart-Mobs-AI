package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.SheepScareAnimator;
import com.smartanimals.client.render.AnimalScareRenderState;

import net.minecraft.client.model.animal.sheep.SheepFurModel;
import net.minecraft.client.renderer.entity.state.SheepRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SheepFurModel.class)
public class SheepScareFurModelMixin {

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/SheepRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$scarePose(SheepRenderState state, CallbackInfo ci) {
        SheepScareAnimator.apply(
                (net.minecraft.client.model.Model<?>) (Object) this,
                ((AnimalScareRenderState) state).sa$scareAge());
    }
}
