package com.smartanimals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smartanimals.client.render.BreezeRenderStateAccess;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.BreezeRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class BreezeClingPoseMixin {

    @Inject(
            method = "setupRotations("
                    + "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL")
    )
    private void smartAnimals$layOnWall(
            LivingEntityRenderState state,
            PoseStack poseStack,
            float bodyRot,
            float scale,
            CallbackInfo ci) {

        if (!(state instanceof BreezeRenderState breezeState)
                || ((BreezeRenderStateAccess) breezeState).smartAnimals$getClimbMode()
                        != BreezeRenderStateAccess.SURFACE_WALL) {
            return;
        }

        float pitch = ((BreezeRenderStateAccess) breezeState).smartAnimals$wallPitch();
        if (pitch < 0.5F) {
            return;
        }

        float pivot = (breezeState.boundingBoxHeight * 0.5F + 0.1F) / scale;

        poseStack.translate(0.0F, pivot, 0.0F);
        poseStack.rotateDegrees(Axis.XP, pitch);
        poseStack.translate(0.0F, -pivot, 0.0F);
    }
}
