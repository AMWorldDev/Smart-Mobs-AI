package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.WardenUltraAnimations;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.animation.definitions.WardenAnimation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.warden.WardenModel;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.world.entity.AnimationState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WardenModel.class)
public abstract class WardenUltraModelMixin {

    @Redirect(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/animation/AnimationDefinition;"
                            + "bake(Lnet/minecraft/client/model/geom/ModelPart;)"
                            + "Lnet/minecraft/client/animation/KeyframeAnimation;"
            )
    )
    private KeyframeAnimation smartAnimals$swapUltraAnimations(
            AnimationDefinition definition,
            ModelPart root) {
        if (definition == WardenAnimation.WARDEN_SNIFF) {
            return WardenUltraAnimations.SNIFF.bake(root);
        }
        if (definition == WardenAnimation.WARDEN_ROAR) {
            return WardenUltraAnimations.ROAR.bake(root);
        }
        return definition.bake(root);
    }

    @Shadow
    private KeyframeAnimation attackAnimation;

    @Redirect(
            method = "setupAnim",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/animation/KeyframeAnimation;"
                            + "apply(Lnet/minecraft/world/entity/AnimationState;F)V"
            )
    )
    private void smartAnimals$suppressAttackWhileSniffing(
            KeyframeAnimation animation,
            AnimationState state,
            float ageInTicks,
            WardenRenderState renderState) {
        if (animation == this.attackAnimation
                && (renderState.sniffAnimationState.isStarted()
                || renderState.roarAnimationState.isStarted())) {
            return;
        }
        animation.apply(state, ageInTicks);
    }
}
