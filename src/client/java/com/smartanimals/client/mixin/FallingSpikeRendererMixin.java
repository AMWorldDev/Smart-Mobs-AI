package com.smartanimals.client.mixin;

import com.smartanimals.client.render.FallingSpikeRenderStateAccess;
import com.smartanimals.entity.FallingSpikeCompat;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.client.renderer.entity.state.FallingBlockRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.vertex.PoseStack;

import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlockRenderer.class)
public class FallingSpikeRendererMixin {
    @Unique
    private static final String MOVING_BLOCK_SUBMIT =
            "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitMovingBlock("
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/block/MovingBlockRenderState;"
                    + "I)V";

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/item/FallingBlockEntity;"
                    + "Lnet/minecraft/client/renderer/entity/state/FallingBlockRenderState;"
                    + "F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractFlightTilt(
            FallingBlockEntity entity,
            FallingBlockRenderState state,
            float partialTick,
            CallbackInfo ci
    ) {
        FallingSpikeRenderStateAccess tilt = (FallingSpikeRenderStateAccess) state;
        if (!FallingSpikeCompat.isFallingSpike(entity)) {
            tilt.smartAnimals$setFlightTilt(0.0F, 0.0F, 0.0F);
            return;
        }

        Vec3 velocity = entity.getDeltaMovement();
        double horizontalSpeed = Math.hypot(velocity.x, velocity.z);
        if (horizontalSpeed < 1.0E-6D) {
            tilt.smartAnimals$setFlightTilt(0.0F, 0.0F, 0.0F);
            return;
        }

        double downwardSpeed = Math.max(-velocity.y, 0.1D);
        float angle = (float) Math.min(
                Math.atan2(horizontalSpeed, downwardSpeed),
                Math.toRadians(70.0D)
        );
        float axisX = (float) (-velocity.z / horizontalSpeed);
        float axisZ = (float) (velocity.x / horizontalSpeed);
        tilt.smartAnimals$setFlightTilt(axisX, axisZ, angle);
    }

    @Inject(
            method = "submit("
                    + "Lnet/minecraft/client/renderer/entity/state/FallingBlockRenderState;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                    + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(
                    value = "INVOKE",
                    target = MOVING_BLOCK_SUBMIT,
                    shift = At.Shift.BEFORE
            )
    )
    private void smartAnimals$tiltSpikeBeforeSubmit(
            FallingBlockRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState,
            CallbackInfo ci
    ) {
        FallingSpikeRenderStateAccess tilt = (FallingSpikeRenderStateAccess) state;
        if (tilt.smartAnimals$getTiltAngle() == 0.0F) {
            return;
        }

        poseStack.rotateAround(
                new Quaternionf().rotationAxis(
                        tilt.smartAnimals$getTiltAngle(),
                        tilt.smartAnimals$getTiltAxisX(),
                        0.0F,
                        tilt.smartAnimals$getTiltAxisZ()
                ),
                0.0F,
                0.5F,
                0.0F
        );
    }

    @Inject(
            method = "submit("
                    + "Lnet/minecraft/client/renderer/entity/state/FallingBlockRenderState;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                    + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(
                    value = "INVOKE",
                    target = MOVING_BLOCK_SUBMIT,
                    shift = At.Shift.AFTER
            )
    )
    private void smartAnimals$restoreSpikePose(
            FallingBlockRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState,
            CallbackInfo ci
    ) {
        FallingSpikeRenderStateAccess tilt = (FallingSpikeRenderStateAccess) state;
        if (tilt.smartAnimals$getTiltAngle() == 0.0F) {
            return;
        }

        poseStack.rotateAround(
                new Quaternionf().rotationAxis(
                        -tilt.smartAnimals$getTiltAngle(),
                        tilt.smartAnimals$getTiltAxisX(),
                        0.0F,
                        tilt.smartAnimals$getTiltAxisZ()
                ),
                0.0F,
                0.5F,
                0.0F
        );
    }
}
