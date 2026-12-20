package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class CatSleepAnimations {

    public static final AnimationDefinition SLEEPING = new AnimationDefinition(
            8.0F, true,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -4.0F, 0.0F),
                                cpm(8.0F, 0.0F, -4.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, csm(0.0F, 1.0F, 1.0F, 1.0F),
                                csm(2.0F, 1.04F, 1.0F, 1.05F), csm(4.0F, 1.0F, 1.0F, 1.0F),
                                csm(6.0F, 1.04F, 1.0F, 1.05F), csm(8.0F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 12.0F, 28.0F, 9.0F),
                                crm(8.0F, 12.0F, 28.0F, 9.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -6.5F, 0.0F),
                                cpm(8.0F, 0.0F, -6.5F, 0.0F))
                )),
                Map.entry("left_front_leg", List.of(
                        new AnimationChannel(Targets.ROTATION, crm(0.0F, 90.0F, 0.0F, 0.0F)),
                        new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -9.9F, 0.0F))
                )),
                Map.entry("left_hind_leg", List.of(
                        new AnimationChannel(Targets.ROTATION, crm(0.0F, -90.0F, 0.0F, 0.0F)),
                        new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -3.0F, 0.0F))
                )),
                Map.entry("right_front_leg", List.of(
                        new AnimationChannel(Targets.ROTATION, crm(0.0F, 90.0F, 0.0F, 0.0F)),
                        new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -9.9F, 0.0F))
                )),
                Map.entry("right_hind_leg", List.of(
                        new AnimationChannel(Targets.ROTATION, crm(0.0F, -90.0F, 0.0F, 0.0F)),
                        new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -3.0F, 0.0F))
                )),
                Map.entry("tail1", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, -20.0F, 0.0F),
                                crm(8.0F, 0.0F, -20.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -7.5F, 0.0F),
                                cpm(8.0F, 0.0F, -7.5F, 0.0F))
                )),
                Map.entry("tail2", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, -165.0F, 0.0F),
                                crm(4.0F, 0.0F, -165.0F, 0.0F), crm(4.6F, 0.0F, -150.0F, 0.0F),
                                crm(5.0F, 0.0F, -176.0F, 0.0F), crm(5.4F, 0.0F, -152.0F, 0.0F),
                                crm(5.9F, 0.0F, -165.0F, 0.0F), crm(8.0F, 0.0F, -165.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, -2.7F, -7.5F, -0.5F),
                                cpm(8.0F, -2.7F, -7.5F, -0.5F))
                ))
            ));

    public static final AnimationDefinition WAKE_UP = new AnimationDefinition(
            5.0F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.9F, 0.0F, 0.0F, 0.0F), crm(2.0F, 19.0F, 0.0F, 0.0F),
                                crm(3.4F, 19.0F, 0.0F, 0.0F), crm(4.2F, 0.0F, 0.0F, 0.0F),
                                crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -4.0F, 0.0F),
                                cpm(3.4F, 0.0F, -3.5F, 0.0F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, csm(0.0F, 1.0F, 1.0F, 1.0F),
                                csm(3.4F, 1.0F, 1.07F, 1.0F), csm(5.0F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 12.0F, 28.0F, 9.0F),
                                crm(0.9F, -8.0F, 12.0F, 0.0F), crm(2.0F, -10.0F, 0.0F, 0.0F),
                                crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -6.5F, 0.0F),
                                cpm(0.9F, 0.0F, -3.5F, 0.0F), cpm(2.0F, 0.0F, -2.0F, 0.0F),
                                cpm(3.4F, 0.0F, -2.0F, 0.0F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_front_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 90.0F, 0.0F, 0.0F),
                                crm(0.9F, 90.0F, 0.0F, 0.0F), crm(2.0F, -50.0F, 0.0F, 0.0F),
                                crm(3.4F, -50.0F, 0.0F, 0.0F), crm(4.2F, 0.0F, 0.0F, 0.0F),
                                crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -9.9F, 0.0F),
                                cpm(0.9F, 0.0F, -9.9F, 0.0F), cpm(2.0F, 0.0F, -3.5F, 0.0F),
                                cpm(3.4F, 0.0F, -3.5F, 0.0F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_hind_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, -90.0F, 0.0F, 0.0F),
                                crm(0.9F, -90.0F, 0.0F, 0.0F), crm(2.0F, 0.0F, 0.0F, 0.0F),
                                crm(3.4F, 0.0F, 0.0F, 0.0F), crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -3.0F, 0.0F),
                                cpm(0.9F, 0.0F, -3.0F, 0.0F), cpm(2.0F, 0.0F, 1.8F, 0.0F),
                                cpm(3.4F, 0.0F, 1.8F, 0.0F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, csm(0.0F, 1.0F, 1.0F, 1.0F),
                                csm(0.9F, 1.0F, 1.0F, 1.0F), csm(2.0F, 1.0F, 1.3F, 1.0F),
                                csm(3.4F, 1.0F, 1.3F, 1.0F), csm(4.2F, 1.0F, 1.0F, 1.0F),
                                csm(5.0F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("right_front_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 90.0F, 0.0F, 0.0F),
                                crm(0.9F, 90.0F, 0.0F, 0.0F), crm(2.0F, -50.0F, 0.0F, 0.0F),
                                crm(3.4F, -50.0F, 0.0F, 0.0F), crm(4.2F, 0.0F, 0.0F, 0.0F),
                                crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -9.9F, 0.0F),
                                cpm(0.9F, 0.0F, -9.9F, 0.0F), cpm(2.0F, 0.0F, -3.5F, 0.0F),
                                cpm(3.4F, 0.0F, -3.5F, 0.0F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_hind_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, -90.0F, 0.0F, 0.0F),
                                crm(0.9F, -90.0F, 0.0F, 0.0F), crm(2.0F, 0.0F, 0.0F, 0.0F),
                                crm(3.4F, 0.0F, 0.0F, 0.0F), crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -3.0F, 0.0F),
                                cpm(0.9F, 0.0F, -3.0F, 0.0F), cpm(2.0F, 0.0F, 1.8F, 0.0F),
                                cpm(3.4F, 0.0F, 1.8F, 0.0F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.SCALE, csm(0.0F, 1.0F, 1.0F, 1.0F),
                                csm(0.9F, 1.0F, 1.0F, 1.0F), csm(2.0F, 1.0F, 1.3F, 1.0F),
                                csm(3.4F, 1.0F, 1.3F, 1.0F), csm(4.2F, 1.0F, 1.0F, 1.0F),
                                csm(5.0F, 1.0F, 1.0F, 1.0F))
                )),
                Map.entry("tail1", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, -20.0F, 0.0F),
                                crm(0.9F, 0.0F, -20.0F, 0.0F), crm(2.0F, 50.0F, 0.0F, 0.0F),
                                crm(3.4F, 50.0F, 0.0F, 0.0F), crm(4.2F, 0.0F, 0.0F, 0.0F),
                                crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, -7.5F, 0.0F),
                                cpm(0.9F, 0.0F, -7.5F, 0.0F), cpm(2.0F, 0.0F, 1.8F, 0.0F),
                                cpm(3.4F, 0.0F, 1.8F, 0.0F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("tail2", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, -165.0F, 0.0F),
                                crm(0.9F, 0.0F, -165.0F, 0.0F), crm(2.0F, 85.0F, 0.0F, 0.0F),
                                crm(2.7F, 92.0F, 0.0F, 0.0F), crm(3.4F, 85.0F, 0.0F, 0.0F),
                                crm(4.2F, 0.0F, 0.0F, 0.0F), crm(5.0F, 0.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, -2.7F, -7.5F, -0.5F),
                                cpm(0.9F, -2.7F, -7.5F, -0.5F), cpm(2.0F, 0.0F, 7.9F, -2.9F),
                                cpm(3.4F, 0.0F, 7.9F, -2.9F), cpm(4.2F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, 0.0F, 0.0F))
                ))
            ));

    public static final AnimationDefinition FALL_ASLEEP = new AnimationDefinition(
            5.0F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.8F, 0.0F, 0.0F, 0.0F), cpm(4.0F, 0.0F, -4.0F, 0.0F),
                                cpm(5.0F, 0.0F, -4.0F, 0.0F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.8F, -16.0F, 0.0F, 0.0F), crm(1.6F, 0.0F, 0.0F, 0.0F),
                                crm(2.6F, -10.0F, 8.0F, 0.0F), crm(3.2F, 4.0F, 16.0F, 5.0F),
                                crm(5.0F, 12.0F, 28.0F, 9.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(1.6F, 0.0F, 0.0F, 0.0F), cpm(4.0F, 0.0F, -6.5F, 0.0F),
                                cpm(5.0F, 0.0F, -6.5F, 0.0F))
                )),
                Map.entry("left_front_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(1.6F, -10.0F, 0.0F, 0.0F), crm(2.6F, -40.0F, 0.0F, 0.0F),
                                crm(4.0F, 90.0F, 0.0F, 0.0F), crm(5.0F, 90.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(1.6F, 0.0F, -1.0F, 0.0F), cpm(4.0F, 0.0F, -9.9F, 0.0F),
                                cpm(5.0F, 0.0F, -9.9F, 0.0F))
                )),
                Map.entry("left_hind_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(1.6F, -10.0F, 0.0F, 0.0F), crm(2.6F, -40.0F, 0.0F, 0.0F),
                                crm(3.2F, -70.0F, 0.0F, 0.0F), crm(4.0F, -90.0F, 0.0F, 0.0F),
                                crm(5.0F, -90.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, -3.0F, 0.0F))
                )),
                Map.entry("right_front_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(1.6F, -10.0F, 0.0F, 0.0F), crm(2.6F, -40.0F, 0.0F, 0.0F),
                                crm(4.0F, 90.0F, 0.0F, 0.0F), crm(5.0F, 90.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(1.6F, 0.0F, -1.0F, 0.0F), cpm(4.0F, 0.0F, -9.9F, 0.0F),
                                cpm(5.0F, 0.0F, -9.9F, 0.0F))
                )),
                Map.entry("right_hind_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(1.6F, -10.0F, 0.0F, 0.0F), crm(2.6F, -40.0F, 0.0F, 0.0F),
                                crm(3.2F, -70.0F, 0.0F, 0.0F), crm(4.0F, -90.0F, 0.0F, 0.0F),
                                crm(5.0F, -90.0F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(5.0F, 0.0F, -3.0F, 0.0F))
                )),
                Map.entry("tail1", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(5.0F, 0.0F, -20.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.8F, 0.0F, 0.0F, 0.0F), cpm(4.0F, 0.0F, -7.5F, 0.0F),
                                cpm(5.0F, 0.0F, -7.5F, 0.0F))
                )),
                Map.entry("tail2", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.8F, 0.0F, 0.0F, 0.0F), crm(2.6F, 0.0F, -80.0F, 0.0F),
                                crm(3.2F, 0.0F, -130.0F, 0.0F), crm(4.0F, 0.0F, -165.0F, 0.0F),
                                crm(5.0F, 0.0F, -165.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.8F, 0.0F, 0.0F, 0.0F), cpm(4.0F, -2.7F, -7.5F, -0.5F),
                                cpm(5.0F, -2.7F, -7.5F, -0.5F))
                ))
            ));

    public static final float FALL_LENGTH = 5.0F;
    public static final float SLEEP_LENGTH = 8.0F;
    public static final float WAKE_LENGTH = 5.0F;

    private CatSleepAnimations() {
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
