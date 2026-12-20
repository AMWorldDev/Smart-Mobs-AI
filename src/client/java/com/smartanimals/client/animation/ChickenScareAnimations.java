package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class ChickenScareAnimations {

    public static final AnimationDefinition SCARE = new AnimationDefinition(
            0.3F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -3.0F, 0.0F, 0.0F), crm(0.05F, -12.0F, 0.0F, 3.5F),
                                crm(0.1F, -10.0F, 0.0F, -3.5F), crm(0.15F, -12.0F, 0.0F, 3.5F),
                                crm(0.2F, -2.0F, 0.0F, -2.0F), crm(0.25F, 4.0F, 0.0F, 1.5F),
                                crm(0.3F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.3F, 0.3F), cpm(0.05F, 0.0F, 1.0F, 0.8F),
                                cpm(0.1F, 0.0F, 2.0F, 1.2F), cpm(0.15F, 0.0F, 2.1F, 1.3F),
                                cpm(0.2F, 0.0F, 0.6F, 1.3F), cpm(0.25F, 0.0F, -0.6F, 1.2F),
                                cpm(0.3F, 0.0F, -0.5F, 1.1F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -13.0F, 0.0F, 0.0F), crm(0.05F, -20.0F, -12.0F, 0.0F),
                                crm(0.1F, -16.0F, 20.0F, 0.0F), crm(0.15F, -17.0F, -18.0F, 0.0F),
                                crm(0.2F, -2.0F, 12.0F, 0.0F), crm(0.25F, 12.0F, -10.0F, 0.0F),
                                crm(0.3F, 2.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 1.508F, 0.358F), cpm(0.05F, 0.0F, 2.31F, 1.095F),
                                cpm(0.1F, 0.0F, 2.979F, 1.434F), cpm(0.15F, 0.0F, 3.11F, 1.595F),
                                cpm(0.2F, 0.0F, 0.739F, 1.337F), cpm(0.25F, 0.0F, -1.181F, 1.14F),
                                cpm(0.3F, 0.0F, -0.5F, 1.1F))
                )),
                Map.entry("left_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -1.623F, 0.0F, 0.0F), crm(0.05F, -35.0F, 0.0F, 0.0F),
                                crm(0.1F, 35.0F, 0.0F, 0.0F), crm(0.15F, -35.0F, 0.0F, 0.0F),
                                crm(0.2F, 10.588F, 0.0F, 0.0F), crm(0.25F, -16.342F, 0.0F, 0.0F),
                                crm(0.3F, -12.709F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.252F, 0.142F), cpm(0.05F, 0.0F, 0.858F, 0.154F),
                                cpm(0.1F, 0.0F, 1.872F, 0.664F), cpm(0.15F, 0.0F, 1.958F, 0.654F),
                                cpm(0.2F, 0.0F, 0.567F, 1.195F), cpm(0.25F, 0.0F, 0.0F, 1.407F),
                                cpm(0.3F, 0.0F, 0.0F, 1.1F))
                )),
                Map.entry("left_wing", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                cr(0.025F, -3.0F, 0.0F, -12.0F), cr(0.05F, -12.0F, 0.0F, -80.0F),
                                cr(0.1F, -10.0F, 0.0F, -35.0F), cr(0.15F, -12.0F, 0.0F, -85.0F),
                                cr(0.2F, -2.0F, 0.0F, -45.0F), cr(0.25F, 4.0F, 0.0F, -45.0F),
                                cr(0.3F, 0.0F, 0.0F, -38.0F)),
                                new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                cp(0.025F, 0.0F, 0.296F, 0.457F), cp(0.05F, 0.0F, 0.934F, 1.424F),
                                cp(0.1F, 0.0F, 1.954F, 1.721F), cp(0.15F, 0.0F, 2.034F, 1.924F),
                                cp(0.2F, 0.0F, 0.598F, 1.405F), cp(0.25F, 0.0F, -0.607F, 0.991F),
                                cp(0.3F, 0.0F, -0.5F, 1.1F))
                )),
                Map.entry("right_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -1.623F, 0.0F, 0.0F), crm(0.05F, 35.0F, 0.0F, 0.0F),
                                crm(0.1F, -35.0F, 0.0F, 0.0F), crm(0.15F, 35.0F, 0.0F, 0.0F),
                                crm(0.2F, -24.412F, 0.0F, 0.0F), crm(0.25F, -16.342F, 0.0F, 0.0F),
                                crm(0.3F, -12.709F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.252F, 0.142F), cpm(0.05F, 0.0F, 0.858F, 0.154F),
                                cpm(0.1F, 0.0F, 1.872F, 0.664F), cpm(0.15F, 0.0F, 1.958F, 0.654F),
                                cpm(0.2F, 0.0F, 0.567F, 1.195F), cpm(0.25F, 0.0F, 0.0F, 1.407F),
                                cpm(0.3F, 0.0F, 0.0F, 1.1F))
                )),
                Map.entry("right_wing", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                cr(0.025F, -3.0F, 0.0F, 12.0F), cr(0.05F, -12.0F, 0.0F, 80.0F),
                                cr(0.1F, -10.0F, 0.0F, 35.0F), cr(0.15F, -12.0F, 0.0F, 85.0F),
                                cr(0.2F, -2.0F, 0.0F, 45.0F), cr(0.25F, 4.0F, 0.0F, 45.0F),
                                cr(0.3F, 0.0F, 0.0F, 38.0F)),
                                new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                cp(0.025F, 0.0F, 0.296F, 0.457F), cp(0.05F, 0.0F, 0.934F, 1.424F),
                                cp(0.1F, 0.0F, 1.954F, 1.721F), cp(0.15F, 0.0F, 2.034F, 1.924F),
                                cp(0.2F, 0.0F, 0.598F, 1.405F), cp(0.25F, 0.0F, -0.607F, 0.991F),
                                cp(0.3F, 0.0F, -0.5F, 1.1F))
                ))
            ));

    private ChickenScareAnimations() {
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
