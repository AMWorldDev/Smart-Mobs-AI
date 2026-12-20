package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.EndermanBucketAnimator;
import com.smartanimals.client.render.EndermanBucketAnimationRenderState;
import com.smartanimals.client.render.ItemModelResolverAccess;
import com.smartanimals.client.render.LivingEntityRendererLayerAccess;
import com.smartanimals.entity.EndermanBucketAnimationState;

import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndermanRenderer.class)
public abstract class EndermanBucketRendererMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void smartAnimals$addBucketItemLayer(
            EntityRendererProvider.Context context,
            CallbackInfo ci) {
        ((LivingEntityRendererLayerAccess) (Object) this)
                .smartAnimals$addLayer(new ItemInHandLayer<>((EndermanRenderer) (Object) this));
    }

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/monster/Enderman;"
                    + "Lnet/minecraft/client/renderer/entity/state/EndermanRenderState;F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractBucketAnimation(
            Enderman enderman,
            EndermanRenderState state,
            float partialTick,
            CallbackInfo ci) {
        int phase = EndermanBucketAnimationState.phase(enderman);
        float age = EndermanBucketAnimationState.age(enderman) + partialTick;
        EndermanBucketAnimationRenderState animation = (EndermanBucketAnimationRenderState) state;
        animation.smartAnimals$setBucketAnimationPhase(phase);
        animation.smartAnimals$setBucketAnimationAge(age);

        if (phase == EndermanBucketAnimationState.NONE
                || !EndermanBucketAnimator.itemVisible(phase, age)) {
            return;
        }

        ItemStack bucket = new ItemStack(
                phase == EndermanBucketAnimationState.STEAL ? Items.BUCKET : Items.WATER_BUCKET
        );
        ItemModelResolver resolver =
                ((ItemModelResolverAccess) (Object) this).smartAnimals$itemModelResolver();
        if (state.mainArm == HumanoidArm.RIGHT) {
            state.rightHandItemStack = bucket;
            resolver.updateForLiving(
                    state.rightHandItemState,
                    bucket,
                    ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                    enderman
            );
        } else {
            state.leftHandItemStack = bucket;
            resolver.updateForLiving(
                    state.leftHandItemState,
                    bucket,
                    ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                    enderman
            );
        }
    }
}
