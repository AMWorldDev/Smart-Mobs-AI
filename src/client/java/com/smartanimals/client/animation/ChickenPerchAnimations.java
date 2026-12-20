package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class ChickenPerchAnimations {

    public static final AnimationDefinition SITTING = new AnimationDefinition(
            1.04167F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, -2.5F, 0.0F, 0.0F),
                                cr(0.875F, -7.5F, 0.0F, 0.0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                cr(0.875F, 7.5F, 0.0F, 0.0F))
                )),
                Map.entry("left_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                cr(1.04167F, -62.5F, 0.0F, 0.0F))
                )),
                Map.entry("left_wing", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                cr(0.75F, -15.93F, 0.0F, 0.0F), cr(0.875F, -10.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                cr(1.04167F, -60.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_wing", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, -5.0F, 0.0F, 0.0F),
                                cr(0.16667F, -10.05F, 0.0F, 0.0F), cr(0.54167F, -10.05F, 0.0F, 0.0F),
                                cr(0.625F, -10.71F, 0.0F, 0.0F), cr(0.70833F, -10.0F, 0.0F, 0.0F),
                                cr(0.79167F, -8.2F, 0.0F, 0.0F), cr(0.875F, -12.5F, 0.0F, 0.0F))
                ))
            ));

    public static final AnimationDefinition FENCE = new AnimationDefinition(
            4.0F, true,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, -5.0F, 0.0F, 0.0F),
                                crm(0.5F, -6.0F, 0.0F, 0.0F), crm(1.0F, -7.0F, 0.0F, 0.0F),
                                crm(1.5F, -6.0F, 0.0F, 0.0F), crm(2.0F, -5.0F, 0.0F, 0.0F),
                                crm(2.5F, -6.0F, 0.0F, 0.0F), crm(3.0F, -7.0F, 0.0F, 0.0F),
                                crm(3.5F, -6.0F, 0.0F, 0.0F), crm(4.0F, -5.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(0.5F, 0.0F, -0.178125F, 0.0F), cpm(1.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(1.5F, 0.0F, -0.178125F, 0.0F), cpm(2.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(2.5F, 0.0F, -0.178125F, 0.0F), cpm(3.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(3.5F, 0.0F, -0.178125F, 0.0F), cpm(4.0F, 0.0F, -0.1875F, 0.0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.5F, 0.0F, 0.0F, 0.0F), crm(1.0F, 4.0F, -25.0F, 0.0F),
                                crm(1.5F, 4.0F, -25.0F, 0.0F), crm(2.0F, 0.0F, 0.0F, 0.0F),
                                crm(2.5F, -6.0F, 25.0F, 0.0F), crm(3.0F, -6.0F, 25.0F, 0.0F),
                                crm(3.5F, 0.0F, 0.0F, 0.0F), crm(4.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(0.5F, 0.0F, -0.178125F, 0.0F), cpm(1.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(1.5F, 0.0F, -0.178125F, 0.0F), cpm(2.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(2.5F, 0.0F, -0.178125F, 0.0F), cpm(3.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(3.5F, 0.0F, -0.178125F, 0.0F), cpm(4.0F, 0.0F, -0.1875F, 0.0F))
                )),
                Map.entry("left_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, -62.0F, 0.0F, 0.0F),
                                crm(0.5F, -62.0F, 0.0F, 0.0F), crm(1.0F, -62.0F, 0.0F, 0.0F),
                                crm(1.5F, -62.0F, 0.0F, 0.0F), crm(2.0F, -62.0F, 0.0F, 0.0F),
                                crm(2.5F, -62.0F, 0.0F, 0.0F), crm(3.0F, -62.0F, 0.0F, 0.0F),
                                crm(3.5F, -62.0F, 0.0F, 0.0F), crm(4.0F, -62.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -0.125F, 0.0F),
                                cpm(0.5F, 0.0F, -0.125F, 0.0F), cpm(1.0F, 0.0F, -0.125F, 0.0F),
                                cpm(1.5F, 0.0F, -0.125F, 0.0F), cpm(2.0F, 0.0F, -0.125F, 0.0F),
                                cpm(2.5F, 0.0F, -0.125F, 0.0F), cpm(3.0F, 0.0F, -0.125F, 0.0F),
                                cpm(3.5F, 0.0F, -0.125F, 0.0F), cpm(4.0F, 0.0F, -0.125F, 0.0F))
                )),
                Map.entry("left_wing", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, -5.0F),
                                cr(0.25F, 0.0F, 0.0F, -95.0F), cr(0.5F, 0.0F, 0.0F, -5.0F),
                                cr(0.75F, 0.0F, 0.0F, -95.0F), cr(1.0F, 0.0F, 0.0F, -5.0F),
                                cr(1.25F, 0.0F, 0.0F, -95.0F), cr(1.5F, 0.0F, 0.0F, -5.0F),
                                cr(1.75F, 0.0F, 0.0F, -95.0F), cr(2.0F, 0.0F, 0.0F, -5.0F),
                                cr(2.25F, 0.0F, 0.0F, -95.0F), cr(2.5F, 0.0F, 0.0F, -5.0F),
                                cr(2.75F, 0.0F, 0.0F, -95.0F), cr(3.0F, 0.0F, 0.0F, -5.0F),
                                cr(3.25F, 0.0F, 0.0F, -95.0F), cr(3.5F, 0.0F, 0.0F, -5.0F),
                                cr(3.75F, 0.0F, 0.0F, -95.0F), cr(4.0F, 0.0F, 0.0F, -5.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(0.5F, 0.0F, -0.178125F, 0.0F), cpm(1.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(1.5F, 0.0F, -0.178125F, 0.0F), cpm(2.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(2.5F, 0.0F, -0.178125F, 0.0F), cpm(3.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(3.5F, 0.0F, -0.178125F, 0.0F), cpm(4.0F, 0.0F, -0.1875F, 0.0F))
                )),
                Map.entry("right_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, -62.0F, 0.0F, 0.0F),
                                crm(0.5F, -62.0F, 0.0F, 0.0F), crm(1.0F, -62.0F, 0.0F, 0.0F),
                                crm(1.5F, -62.0F, 0.0F, 0.0F), crm(2.0F, -62.0F, 0.0F, 0.0F),
                                crm(2.5F, -62.0F, 0.0F, 0.0F), crm(3.0F, -62.0F, 0.0F, 0.0F),
                                crm(3.5F, -62.0F, 0.0F, 0.0F), crm(4.0F, -62.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -0.125F, 0.0F),
                                cpm(0.5F, 0.0F, -0.125F, 0.0F), cpm(1.0F, 0.0F, -0.125F, 0.0F),
                                cpm(1.5F, 0.0F, -0.125F, 0.0F), cpm(2.0F, 0.0F, -0.125F, 0.0F),
                                cpm(2.5F, 0.0F, -0.125F, 0.0F), cpm(3.0F, 0.0F, -0.125F, 0.0F),
                                cpm(3.5F, 0.0F, -0.125F, 0.0F), cpm(4.0F, 0.0F, -0.125F, 0.0F))
                )),
                Map.entry("right_wing", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 5.0F),
                                cr(0.25F, 0.0F, 0.0F, 95.0F), cr(0.5F, 0.0F, 0.0F, 5.0F),
                                cr(0.75F, 0.0F, 0.0F, 95.0F), cr(1.0F, 0.0F, 0.0F, 5.0F),
                                cr(1.25F, 0.0F, 0.0F, 95.0F), cr(1.5F, 0.0F, 0.0F, 5.0F),
                                cr(1.75F, 0.0F, 0.0F, 95.0F), cr(2.0F, 0.0F, 0.0F, 5.0F),
                                cr(2.25F, 0.0F, 0.0F, 95.0F), cr(2.5F, 0.0F, 0.0F, 5.0F),
                                cr(2.75F, 0.0F, 0.0F, 95.0F), cr(3.0F, 0.0F, 0.0F, 5.0F),
                                cr(3.25F, 0.0F, 0.0F, 95.0F), cr(3.5F, 0.0F, 0.0F, 5.0F),
                                cr(3.75F, 0.0F, 0.0F, 95.0F), cr(4.0F, 0.0F, 0.0F, 5.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(0.5F, 0.0F, -0.178125F, 0.0F), cpm(1.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(1.5F, 0.0F, -0.178125F, 0.0F), cpm(2.0F, 0.0F, -0.1875F, 0.0F),
                                cpm(2.5F, 0.0F, -0.178125F, 0.0F), cpm(3.0F, 0.0F, -0.16875F, 0.0F),
                                cpm(3.5F, 0.0F, -0.178125F, 0.0F), cpm(4.0F, 0.0F, -0.1875F, 0.0F))
                ))
            ));

    private ChickenPerchAnimations() {
    }

    private static Keyframe cr(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, z), Interpolations.LINEAR);
    }

    private static Keyframe crm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, z), Interpolations.CATMULLROM);
    }

    private static Keyframe cp(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.posVec(x, y, z), Interpolations.LINEAR);
    }

    private static Keyframe cpm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.posVec(x, y, z), Interpolations.CATMULLROM);
    }

    private static Keyframe cs(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.scaleVec(x, y, z), Interpolations.LINEAR);
    }

    private static Keyframe csm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.scaleVec(x, y, z), Interpolations.CATMULLROM);
    }
}
