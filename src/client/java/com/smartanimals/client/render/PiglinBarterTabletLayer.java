package com.smartanimals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.smartanimals.network.PiglinBarterGuiSyncS2C;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.piglin.PiglinModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class PiglinBarterTabletLayer extends RenderLayer<PiglinRenderState, PiglinModel> {
    private static final float UI_SCALE = 0.0025F;
    private static final float CENTER_X = PiglinBarterGuiDisplay.WIDTH * 0.5F;
    private static final float CENTER_Y = PiglinBarterGuiDisplay.HEIGHT * 0.5F;
    private static final float SURFACE_Z = 1.0F;
    private static final int LIGHT = 0x00F000F0;

    public PiglinBarterTabletLayer(PiglinRenderer renderer) {
        super(renderer);
    }

    @Override
    public void submit(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            PiglinRenderState state,
            float limbSwing,
            float limbSwingAmount
    ) {
        if (!(state instanceof PiglinBarterAnimationRenderState animation)
                || animation.smartAnimals$piglinUuid() == null) {
            return;
        }

        PiglinBarterGuiSyncS2C.Snapshot snapshot =
                PiglinBarterGuiClient.snapshot(animation.smartAnimals$piglinUuid());
        if (snapshot == null) {
            return;
        }

        Identifier texture = PiglinBarterGuiDisplay.update(animation.smartAnimals$piglinUuid(), snapshot);
        if (texture == null) {
            return;
        }
        RenderType renderType = RenderTypes.entityTranslucentEmissive(texture);

        poseStack.pushPose();
        Vector3f anchor = handMidpoint(poseStack);
        poseStack.translate(anchor.x, anchor.y, anchor.z - 0.14F);
        poseStack.rotateDegrees(Axis.XP, -8.0F);
        submitSide(poseStack, collector, renderType, true);
        submitSide(poseStack, collector, renderType, false);
        poseStack.popPose();
    }

    private static void submitSide(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            RenderType renderType,
            boolean front
    ) {
        poseStack.pushPose();
        if (front) {
            poseStack.rotateDegrees(Axis.YP, 180.0F);
        }
        poseStack.scale(UI_SCALE, UI_SCALE, UI_SCALE);
        poseStack.translate(-CENTER_X, -CENTER_Y, front ? -1.0F : 1.0F);

        collector.order(1).submitCustomGeometry(
                poseStack,
                renderType,
                (pose, vertices) -> drawScreen(vertices, pose)
        );
        poseStack.popPose();
    }

    private Vector3f handMidpoint(PoseStack poseStack) {
        Matrix4f inverseBase = new Matrix4f(poseStack.last().pose()).invert();
        Vector3f right = handPosition(poseStack, getParentModel().rightArm, inverseBase);
        Vector3f left = handPosition(poseStack, getParentModel().leftArm, inverseBase);
        return right.add(left).mul(0.5F);
    }

    private static Vector3f handPosition(PoseStack poseStack, ModelPart arm, Matrix4f inverseBase) {
        poseStack.pushPose();
        arm.translateAndRotate(poseStack);
        poseStack.translate(0.0F, 0.75F, 0.0F);
        Vector3f hand = poseStack.last().pose().transformPosition(0.0F, 0.0F, 0.0F, new Vector3f());
        poseStack.popPose();
        return inverseBase.transformPosition(hand);
    }

    private static void drawScreen(VertexConsumer vertices, PoseStack.Pose pose) {
        addVertex(vertices, pose, 0.0F, 0.0F, 0.0F, 1.0F);
        addVertex(vertices, pose, 0.0F, PiglinBarterGuiDisplay.HEIGHT, 0.0F, 0.0F);
        addVertex(
                vertices,
                pose,
                PiglinBarterGuiDisplay.WIDTH,
                PiglinBarterGuiDisplay.HEIGHT,
                1.0F,
                0.0F
        );
        addVertex(vertices, pose, PiglinBarterGuiDisplay.WIDTH, 0.0F, 1.0F, 1.0F);
    }

    private static void addVertex(
            VertexConsumer vertices,
            PoseStack.Pose pose,
            float x,
            float y,
            float u,
            float v
    ) {
        vertices.addVertex(pose, x, y, SURFACE_Z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(0)
                .setLight(LIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }
}
