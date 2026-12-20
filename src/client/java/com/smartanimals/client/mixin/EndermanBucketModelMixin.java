package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.EndermanBucketAnimator;
import com.smartanimals.client.render.EndermanBucketAnimationRenderState;

import net.minecraft.client.model.monster.enderman.EndermanModel;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndermanModel.class)
public class EndermanBucketModelMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/EndermanRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$playBucketAnimation(
            EndermanRenderState state,
            CallbackInfo ci) {
        EndermanBucketAnimationRenderState animation = (EndermanBucketAnimationRenderState) state;
        EndermanBucketAnimator.apply(
                (EndermanModel<?>) (Object) this,
                animation.smartAnimals$bucketAnimationPhase(),
                animation.smartAnimals$bucketAnimationAge()
        );
    }
}
