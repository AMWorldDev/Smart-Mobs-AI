package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.PiglinBarterAnimator;
import com.smartanimals.client.render.PiglinBarterAnimationRenderState;

import net.minecraft.client.model.monster.piglin.PiglinModel;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PiglinModel.class)
public class PiglinBarterModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/PiglinRenderState;)V", at = @At("TAIL"))
    private void smartAnimals$applyBarterAnimation(PiglinRenderState state, CallbackInfo ci) {
        PiglinBarterAnimationRenderState animation = (PiglinBarterAnimationRenderState) state;
        PiglinBarterAnimator.apply(
                (PiglinModel) (Object) this,
                animation.smartAnimals$barterPhase(),
                animation.smartAnimals$barterAge());
    }
}
