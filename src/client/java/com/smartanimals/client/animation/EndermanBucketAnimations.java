package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class EndermanBucketAnimations {

    public static final AnimationDefinition STEAL_BUCKET = new AnimationDefinition(
            1.2F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 0F),
                                crm(0.12F, 3F, 0F, 0F), crm(0.22F, 3F, 0F, 0F), crm(0.32F, 3F, 0F, 0F),
                                crm(0.42F, 22F, 0F, 0F), crm(0.52F, 28F, 0F, 0F), crm(0.6F, 26F, 0F, 0F),
                                crm(0.76F, 8F, 0F, 0F), crm(0.96F, 3F, 0F, 0F), crm(1.2F, 3F, 0F, 0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 0F),
                                crm(0.12F, -3F, 0F, 0F), crm(0.22F, -3F, 0F, 0F), crm(0.32F, -3F, 0F, 0F),
                                crm(0.42F, 5F, 0F, 0F), crm(0.52F, 10F, 0F, 0F), crm(0.6F, 8F, 0F, 0F),
                                crm(0.76F, 0F, 0F, 0F), crm(0.96F, 5F, 0F, 0F), crm(1.2F, 8F, 0F, 0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 0F),
                                crm(0.12F, -75F, 0F, 5F), crm(0.22F, -85F, 0F, 18F),
                                crm(0.32F, -85F, 0F, -8F), crm(0.42F, -100F, 0F, 5F),
                                crm(0.52F, -112F, 0F, 0F), crm(0.6F, -112F, 0F, 0F),
                                crm(0.76F, -60F, 0F, -6F), crm(0.96F, -50F, 0F, -10F),
                                crm(1.2F, -50F, 0F, -10F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 0F),
                                crm(0.12F, -5F, 0F, -2F), crm(0.22F, -8F, 0F, -3F), crm(0.32F, -8F, 0F, -3F),
                                crm(0.42F, -15F, 0F, -4F), crm(0.52F, -18F, 0F, -4F),
                                crm(0.6F, -18F, 0F, -4F), crm(0.76F, -10F, 0F, -3F), crm(0.96F, -5F, 0F, -2F),
                                crm(1.2F, -5F, 0F, -2F))
                ))
            ));

    public static final AnimationDefinition THROW_BUCKET = new AnimationDefinition(
            0.64F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 3F, 0F, 0F),
                                crm(0.16F, -2F, 0F, 0F), crm(0.26F, -2F, 0F, 0F), crm(0.312F, 10F, 0F, 0F),
                                crm(0.32F, 11F, 0F, 0F), crm(0.4F, 8F, 0F, 0F), crm(0.64F, 0F, 0F, 0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 8F, 0F, 0F),
                                crm(0.16F, 4F, 0F, 0F), crm(0.26F, 4F, 0F, 0F), crm(0.312F, 6F, 0F, 0F),
                                crm(0.32F, 6F, 0F, 0F), crm(0.4F, 4F, 0F, 0F), crm(0.64F, 0F, 0F, 0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -50F, 0F, -10F),
                                crm(0.16F, -25F, 0F, -8F), crm(0.26F, -20F, 0F, -6F),
                                crm(0.312F, -75F, 0F, -2F), crm(0.32F, -85F, 0F, -2F),
                                crm(0.4F, -70F, 0F, -2F), crm(0.64F, 0F, 0F, 0F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -5F, 0F, -2F),
                                crm(0.16F, -8F, 0F, -3F), crm(0.26F, -8F, 0F, -3F), crm(0.312F, -3F, 0F, -2F),
                                crm(0.32F, -3F, 0F, -2F), crm(0.4F, -3F, 0F, -2F), crm(0.64F, 0F, 0F, 0F))
                ))
            ));

    static final float[] STEAL_BUCKET_SCALE_T = {0F, 0.12F, 0.22F, 0.32F, 0.42F, 0.52F, 0.6F, 0.76F, 0.96F, 1.2F};
    static final float[] STEAL_BUCKET_SCALE_V = {0F, 0F, 0F, 0F, 0F, 1F, 1F, 1F, 1F, 1F};

    static final float[] THROW_BUCKET_SCALE_T = {0F, 0.16F, 0.26F, 0.312F, 0.32F, 0.4F, 0.64F};
    static final float[] THROW_BUCKET_SCALE_V = {1F, 1F, 1F, 1F, 0F, 0F, 0F};

    private EndermanBucketAnimations() {
    }

    private static Keyframe cr(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, z), Interpolations.LINEAR);
    }

    private static Keyframe crm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, z), Interpolations.CATMULLROM);
    }
}
