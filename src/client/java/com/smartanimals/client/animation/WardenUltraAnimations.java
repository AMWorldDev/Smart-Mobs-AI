package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class WardenUltraAnimations {

    public static final AnimationDefinition SNIFF = new AnimationDefinition(
            4.8F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.5F, 1.0F, 1.0F, 0.0F), krm(1.06F, 60.0F, -4.0F, 0.0F),
                                krm(1.48F, 56.0F, -17.0F, 0.0F), krm(2.06F, 56.0F, 11.0F, 0.0F),
                                krm(3.26F, 76.0F, -2.0F, 0.0F), krm(4.34F, 6.0F, 0.0F, 0.0F),
                                krm(4.8F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, ksm(0.0F, 1.0F, 1.0F, 1.0F),
                                ksm(1.46F, 0.95F, 0.95F, 0.95F), ksm(4.8F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("bone", List.of(
                                new AnimationChannel(Targets.POSITION, kpm(0.0F, 0.0F, 0.0F, 0.0F),
                                kpm(1.04F, 0.0F, -6.2F, 0.0F), kpm(1.32F, 0.9F, -5.3F, 0.0F),
                                kpm(2.44F, -0.7F, -5.9F, 0.0F), kpm(3.6F, -0.1F, -5.5F, 0.0F),
                                kpm(4.08F, 0.0F, -1.5F, 0.0F), kpm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.72F, -1.0F, -1.0F, 0.0F), krm(1.28F, -23.0F, -42.0F, -13.0F),
                                krm(2.04F, -22.0F, 38.0F, 11.0F), krm(3.52F, 24.0F, 0.0F, 0.0F),
                                krm(4.16F, 5.0F, 0.0F, 0.0F), krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(1.6F, -50.0F, 0.0F, -16.0F), krm(2.2F, -27.0F, 0.0F, -11.0F),
                                krm(2.68F, -38.0F, 0.0F, -11.0F), krm(3.5F, -12.0F, 0.0F, -6.0F),
                                krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_ribcage", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.88F, 0.0F, -3.0F, 0.0F), krm(1.48F, 0.0F, -24.0F, 0.0F),
                                krm(2.56F, 0.0F, -20.0F, 0.0F), krm(3.2F, 0.0F, -47.0F, 0.0F),
                                krm(3.82F, 0.0F, -5.0F, 0.0F), krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_tendril", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.92F, 1.0F, 0.0F, 0.0F), krm(1.08F, 17.0F, 0.0F, -10.0F),
                                krm(1.3F, -20.0F, 0.0F, 6.0F), krm(1.54F, 20.0F, 0.0F, -13.0F),
                                krm(1.74F, -14.0F, 0.0F, 6.0F), krm(2.08F, 13.0F, 0.0F, -3.0F),
                                krm(2.34F, -16.0F, 0.0F, 11.0F), krm(2.58F, 20.0F, 0.0F, -7.0F),
                                krm(2.8F, -22.0F, 0.0F, 12.0F), krm(3.02F, 18.0F, 0.0F, -8.0F),
                                krm(3.26F, -11.0F, 0.0F, 5.0F), krm(3.54F, 1.0F, 0.0F, -1.0F),
                                krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.84F, -34.0F, 0.0F, 11.0F), krm(2.16F, -41.0F, 0.0F, 11.0F),
                                krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_ribcage", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.88F, 0.0F, 3.0F, 0.0F), krm(1.48F, 0.0F, 24.0F, 0.0F),
                                krm(2.56F, 0.0F, 20.0F, 0.0F), krm(3.2F, 0.0F, 47.0F, 0.0F),
                                krm(3.82F, 0.0F, 5.0F, 0.0F), krm(4.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_tendril", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.96F, 0.0F, 0.0F, 0.0F), krm(1.16F, 17.0F, 0.0F, 11.0F),
                                krm(1.38F, -21.0F, 0.0F, -7.0F), krm(1.6F, 20.0F, 0.0F, 12.0F),
                                krm(1.84F, -16.0F, 0.0F, -8.0F), krm(2.12F, 13.0F, 0.0F, 3.0F),
                                krm(2.42F, -15.0F, 0.0F, -10.0F), krm(2.66F, 19.0F, 0.0F, 7.0F),
                                krm(2.88F, -22.0F, 0.0F, -12.0F), krm(3.1F, 19.0F, 0.0F, 8.0F),
                                krm(3.34F, -11.0F, 0.0F, -6.0F), krm(3.58F, 1.0F, 0.0F, 0.0F),
                                krm(4.8F, 0.0F, 0.0F, 0.0F))
                ))
            ));

    public static final AnimationDefinition ROAR = new AnimationDefinition(
            3.8F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.32F, 13.0F, 0.0F, 0.0F), krm(0.6F, 42.0F, 0.0F, 0.0F),
                                krm(0.78F, -14.0F, 0.0F, 0.0F), krm(0.96F, -39.0F, 0.0F, 0.0F),
                                krm(2.08F, -36.0F, 0.0F, 0.0F), krm(2.2F, -3.0F, 0.0F, 0.0F),
                                krm(2.3F, 46.0F, 0.0F, 0.0F), krm(3.12F, 49.0F, 0.0F, 0.0F),
                                krm(3.44F, 15.0F, 0.0F, 0.0F), krm(3.8F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, ksm(0.0F, 1.0F, 1.0F, 1.0F),
                                ksm(0.58F, 0.96F, 0.99F, 0.96F), ksm(0.88F, 1.09F, 1.04F, 1.09F),
                                ksm(2.06F, 1.11F, 1.04F, 1.11F), ksm(2.4F, 0.94F, 0.98F, 0.94F),
                                ksm(3.8F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("bone", List.of(
                                new AnimationChannel(Targets.POSITION, kpm(0.0F, 0.0F, 0.0F, 0.0F),
                                kpm(0.18F, 0.0F, 0.3F, -0.2F), kpm(0.32F, 0.0F, -2.8F, -0.5F),
                                kpm(0.6F, 0.0F, -5.7F, -0.5F), kpm(0.78F, 0.0F, -1.2F, 1.3F),
                                kpm(0.96F, 0.0F, 1.6F, 3.3F), kpm(2.08F, 0.0F, 0.2F, 2.2F),
                                kpm(2.22F, 0.0F, -5.9F, 0.7F), kpm(2.34F, 0.0F, -8.9F, -0.1F),
                                kpm(2.52F, 0.0F, -7.1F, -0.1F), kpm(3.16F, 0.0F, -7.6F, -0.1F),
                                kpm(3.44F, 0.0F, -3.2F, 0.0F), kpm(3.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.58F, 18.0F, 0.0F, 0.0F), krm(0.84F, -24.0F, 0.0F, 0.0F),
                                krm(2.0F, -18.0F, 0.0F, 0.0F), krm(2.34F, 21.0F, 0.0F, 0.0F),
                                krm(2.74F, 33.0F, 0.0F, 0.0F), krm(3.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.32F, -21.0F, 0.0F, -7.0F), krm(0.58F, -57.0F, 0.0F, -13.0F),
                                krm(0.76F, 23.0F, 0.0F, -42.0F), krm(0.9F, 66.0F, 0.0F, -48.0F),
                                krm(2.02F, 72.0F, 0.0F, -50.0F), krm(2.34F, -9.0F, 0.0F, -23.0F),
                                krm(3.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(2.84F, 8.0F, 0.0F, -11.0F), krm(3.8F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, ksm(0.0F, 1.0F, 1.0F, 1.0F),
                                ksm(2.14F, 1.08F, 1.08F, 1.08F), ksm(2.38F, 1.0F, 1.0F, 1.0F),
                                ksm(3.8F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("left_ribcage", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.6F, 0.0F, 1.0F, 0.0F), krm(0.76F, 0.0F, -54.0F, 0.0F),
                                krm(0.96F, 0.0F, -85.0F, 0.0F), krm(2.06F, 0.0F, -84.0F, 0.0F),
                                krm(2.3F, 0.0F, -10.0F, 0.0F), krm(3.1F, 0.0F, -21.0F, 0.0F),
                                krm(3.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_tendril", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.6F, -19.0F, 0.0F, 12.0F), krm(1.12F, 67.0F, 0.0F, -40.0F),
                                krm(1.36F, 15.0F, 0.0F, -9.0F), krm(1.62F, 76.0F, 0.0F, -45.0F),
                                krm(1.88F, 15.0F, 0.0F, -9.0F), krm(2.1F, 45.0F, 0.0F, -27.0F),
                                krm(2.3F, -31.0F, 0.0F, 19.0F), krm(3.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.32F, -21.0F, 0.0F, 7.0F), krm(0.58F, -57.0F, 0.0F, 13.0F),
                                krm(0.76F, 23.0F, 0.0F, 42.0F), krm(0.9F, 66.0F, 0.0F, 48.0F),
                                krm(2.02F, 72.0F, 0.0F, 50.0F), krm(2.34F, -9.0F, 0.0F, 23.0F),
                                krm(3.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(2.84F, 8.0F, 0.0F, 11.0F), krm(3.8F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, ksm(0.0F, 1.0F, 1.0F, 1.0F),
                                ksm(2.14F, 1.08F, 1.08F, 1.08F), ksm(2.38F, 1.0F, 1.0F, 1.0F),
                                ksm(3.8F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("right_ribcage", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.6F, 0.0F, -1.0F, 0.0F), krm(0.76F, 0.0F, 54.0F, 0.0F),
                                krm(0.96F, 0.0F, 85.0F, 0.0F), krm(2.06F, 0.0F, 84.0F, 0.0F),
                                krm(2.3F, 0.0F, 10.0F, 0.0F), krm(3.1F, 0.0F, 21.0F, 0.0F),
                                krm(3.8F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_tendril", List.of(
                                new AnimationChannel(Targets.ROTATION, krm(0.0F, 0.0F, 0.0F, 0.0F),
                                krm(0.6F, -23.0F, 0.0F, -14.0F), krm(0.82F, 23.0F, 0.0F, 14.0F),
                                krm(1.04F, 40.0F, 0.0F, 24.0F), krm(1.18F, 72.0F, 0.0F, 43.0F),
                                krm(1.46F, 15.0F, 0.0F, 9.0F), krm(1.7F, 77.0F, 0.0F, 46.0F),
                                krm(1.94F, 17.0F, 0.0F, 10.0F), krm(2.14F, 23.0F, 0.0F, 14.0F),
                                krm(2.3F, -32.0F, 0.0F, -19.0F), krm(3.8F, 0.0F, 0.0F, 0.0F))
                ))
            ));

    private WardenUltraAnimations() {
    }

    private static Keyframe kr(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, -z), Interpolations.LINEAR);
    }

    private static Keyframe krm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, -z), Interpolations.CATMULLROM);
    }

    private static Keyframe kp(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.posVec(x, y, z), Interpolations.LINEAR);
    }

    private static Keyframe kpm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.posVec(x, y, z), Interpolations.CATMULLROM);
    }

    private static Keyframe ks(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.scaleVec(x, y, z), Interpolations.LINEAR);
    }

    private static Keyframe ksm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.scaleVec(x, y, z), Interpolations.CATMULLROM);
    }
}
