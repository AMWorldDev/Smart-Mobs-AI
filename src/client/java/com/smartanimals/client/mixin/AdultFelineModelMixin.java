package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.CatSleepAnimations;
import com.smartanimals.client.render.CatSleepRenderState;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.animal.feline.AdultFelineModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.entity.state.FelineRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdultFelineModel.class)
public class AdultFelineModelMixin {

    @Unique
    private boolean saBaked;
    @Unique
    private java.util.function.Function<String, ModelPart> saPartLookup;
    @Unique
    private KeyframeAnimation saFallAsleep;
    @Unique
    private KeyframeAnimation saSleeping;
    @Unique
    private KeyframeAnimation saWakeUp;
    @Unique
    private AnimationDefinition saFallDef;
    @Unique
    private AnimationDefinition saSleepDef;
    @Unique
    private AnimationDefinition saWakeDef;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/FelineRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$sleepPose(FelineRenderState state, CallbackInfo ci) {
        if (!(state instanceof CatRenderState)) {
            return;
        }

        CatSleepRenderState sleep = (CatSleepRenderState) state;
        int phase = sleep.sa$sleepPhase();
        if (phase == CatSleepRenderState.SA_PHASE_NONE) {
            return;
        }

        if (!this.saBaked) {
            this.saBaked = true;
            ModelPart root = ((net.minecraft.client.model.Model<?>) (Object) this).root();
            this.saPartLookup = root.createPartLookup();
            this.saFallDef = CatSleepAnimations.FALL_ASLEEP;
            this.saSleepDef = CatSleepAnimations.SLEEPING;
            this.saWakeDef = CatSleepAnimations.WAKE_UP;
            this.saFallAsleep = this.saFallDef.bake(root);
            this.saSleeping = this.saSleepDef.bake(root);
            this.saWakeUp = this.saWakeDef.bake(root);
        }

        KeyframeAnimation animation;
        AnimationDefinition definition;
        switch (phase) {
            case CatSleepRenderState.SA_PHASE_FALL_ASLEEP -> {
                animation = this.saFallAsleep;
                definition = this.saFallDef;
            }
            case CatSleepRenderState.SA_PHASE_SLEEPING -> {
                animation = this.saSleeping;
                definition = this.saSleepDef;
            }
            default -> {
                animation = this.saWakeUp;
                definition = this.saWakeDef;
            }
        }
        if (animation == null) {
            return;
        }

        for (String bone : definition.boneAnimations().keySet()) {
            ModelPart part = this.saPartLookup.apply(bone);
            if (part != null) {
                part.resetPose();
            }
        }

        long elapsedMillis = (long) (sleep.sa$sleepAge() * 1000.0F);
        animation.apply(elapsedMillis, 1.0F);
    }
}
