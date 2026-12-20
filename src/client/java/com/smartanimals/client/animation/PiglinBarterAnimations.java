package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class PiglinBarterAnimations {

    public static final AnimationDefinition GUI_START = new AnimationDefinition(
            0.5F, false,
            Map.ofEntries(
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -1.68F, 0F, 0F),
                                cr(0.25F, 17.76F, 0F, 0F), cr(0.5F, 16.32F, 0F, 0F))
                )),
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 0F),
                                cr(0.25F, -4.32F, 0F, 0F), cr(0.5F, -4F, 0F, 0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 1.68F),
                                cr(0.25F, -66.96F, 0F, -5.88F), cr(0.5F, -62F, 0F, -5.32F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -3.45F, 0F, -1.68F),
                                cr(0.25F, -70.41F, 0F, 5.88F), cr(0.5F, -65.45F, 0F, 5.32F))
                )),
                Map.entry("left_ear", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 5.05F),
                                cr(0.25F, 0F, 0F, 5.05F), cr(0.5F, 0F, 0F, 5.05F))
                )),
                Map.entry("right_ear", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, -0.85F),
                                cr(0.25F, 0F, 0F, -0.85F), cr(0.5F, 0F, 0F, -0.85F))
                ))
            ));

    public static final AnimationDefinition GUI_IDLE = new AnimationDefinition(
            30F, true,
            Map.ofEntries(
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 16.32F, 0F, 0F),
                                crm(2.5F, 16.22F, -4.33F, 0F), crm(5F, 17.91F, -4.33F, 0F),
                                crm(7.5F, 19.68F, 0F, 0F), crm(10F, 19.78F, 4.33F, 0F),
                                crm(12.5F, 18.09F, 4.33F, 0F), crm(15F, 16.32F, 0F, 0F),
                                crm(17.5F, 16.22F, -4.33F, 0F), crm(20F, 17.91F, -4.33F, 0F),
                                crm(22.5F, 19.68F, 0F, 0F), crm(25F, 19.78F, 4.33F, 0F),
                                crm(27.5F, 18.09F, 4.33F, 0F), crm(30F, 16.32F, 0F, 0F))
                )),
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -4F, 0F, 0F),
                                crm(2.5F, -4F, 0F, 0F), crm(5F, -4F, 0F, 0F), crm(7.5F, -4F, 0F, 0F),
                                crm(10F, -4F, 0F, 0F), crm(12.5F, -4F, 0F, 0F), crm(15F, -4F, 0F, 0F),
                                crm(17.5F, -4F, 0F, 0F), crm(20F, -4F, 0F, 0F), crm(22.5F, -4F, 0F, 0F),
                                crm(25F, -4F, 0F, 0F), crm(27.5F, -4F, 0F, 0F), crm(30F, -4F, 0F, 0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -62F, 0F, -5.32F),
                                crm(2.5F, -65.46F, 0F, -5.22F), crm(5F, -65.46F, 0F, -6.91F),
                                crm(7.5F, -62F, 0F, -8.68F), crm(10F, -58.54F, 0F, -8.78F),
                                crm(12.5F, -58.54F, 0F, -7.09F), crm(15F, -62F, 0F, -5.32F),
                                crm(17.5F, -65.46F, 0F, -5.22F), crm(20F, -65.46F, 0F, -6.91F),
                                crm(22.5F, -62F, 0F, -8.68F), crm(25F, -58.54F, 0F, -8.78F),
                                crm(27.5F, -58.54F, 0F, -7.09F), crm(30F, -62F, 0F, -5.32F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -65.45F, 0F, 5.32F),
                                crm(2.5F, -61.98F, 0F, 5.22F), crm(5F, -58.52F, 0F, 6.91F),
                                crm(7.5F, -58.55F, 0F, 8.68F), crm(10F, -62.02F, 0F, 8.78F),
                                crm(12.5F, -65.48F, 0F, 7.09F), crm(15F, -65.45F, 0F, 5.32F),
                                crm(17.5F, -61.98F, 0F, 5.22F), crm(20F, -58.52F, 0F, 6.91F),
                                crm(22.5F, -58.55F, 0F, 8.68F), crm(25F, -62.02F, 0F, 8.78F),
                                crm(27.5F, -65.48F, 0F, 7.09F), crm(30F, -65.45F, 0F, 5.32F))
                )),
                Map.entry("left_ear", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 5.05F),
                                crm(2.5F, 0F, 0F, 5.33F), crm(5F, 0F, 0F, 0.28F), crm(7.5F, 0F, 0F, -5.05F),
                                crm(10F, 0F, 0F, -5.33F), crm(12.5F, 0F, 0F, -0.28F), crm(15F, 0F, 0F, 5.05F),
                                crm(17.5F, 0F, 0F, 5.33F), crm(20F, 0F, 0F, 0.28F),
                                crm(22.5F, 0F, 0F, -5.05F), crm(25F, 0F, 0F, -5.33F),
                                crm(27.5F, 0F, 0F, -0.28F), crm(30F, 0F, 0F, 5.05F))
                )),
                Map.entry("right_ear", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, -0.85F),
                                crm(2.5F, 0F, 0F, 4.72F), crm(5F, 0F, 0F, 5.57F), crm(7.5F, 0F, 0F, 0.85F),
                                crm(10F, 0F, 0F, -4.72F), crm(12.5F, 0F, 0F, -5.57F),
                                crm(15F, 0F, 0F, -0.85F), crm(17.5F, 0F, 0F, 4.72F), crm(20F, 0F, 0F, 5.57F),
                                crm(22.5F, 0F, 0F, 0.85F), crm(25F, 0F, 0F, -4.72F),
                                crm(27.5F, 0F, 0F, -5.57F), crm(30F, 0F, 0F, -0.85F))
                ))
            ));

    public static final AnimationDefinition GUI_BUY = new AnimationDefinition(
            4F, false,
            Map.ofEntries(
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 18F, 0F, 0F),
                                crm(0.8F, 22F, 0F, 0F), crm(1F, 14F, 0F, 0F), crm(1.25F, 5F, 0F, 0F),
                                crm(1.65F, 5F, 0F, 0F), crm(2.1F, 18F, 0F, 0F), crm(2.4F, 18F, 0F, 0F),
                                crm(2.9F, 18F, 0F, 0F), crm(3.4F, 8F, 0F, 0F), crm(4F, 0F, 0F, 0F))
                )),
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -4F, 0F, 0F),
                                crm(0.8F, -4F, 0F, 0F), crm(1F, -4F, 0F, 0F), crm(1.25F, -4F, 0F, 0F),
                                crm(1.65F, -4F, 0F, 0F), crm(2.1F, -4F, 0F, 0F), crm(2.4F, -4F, 0F, 0F),
                                crm(2.9F, -8F, 0F, 0F), crm(3.4F, -5F, 0F, 0F), crm(4F, 0F, 0F, 0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -62F, 0F, -14F),
                                crm(0.8F, -62F, 0F, -14F), crm(1F, -40F, 0F, -14F),
                                crm(1.25F, -90F, 0F, -10F), crm(1.65F, -95F, 0F, -10F),
                                crm(2.1F, -62F, 0F, -14F), crm(2.4F, -62F, 0F, -14F),
                                crm(2.9F, -25F, 0F, -6F), crm(3.4F, -10F, 0F, -2F), crm(4F, 0F, 0F, 0F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -62F, 0F, 14F),
                                crm(0.8F, -40F, 0F, 10F), crm(1F, -5F, 0F, 2F), crm(1.25F, -3F, 0F, 1F),
                                crm(1.65F, -3F, 0F, 1F), crm(2.1F, -3F, 0F, 1F), crm(2.4F, -3F, 0F, 1F),
                                crm(2.9F, -3F, 0F, 1F), crm(3.4F, -2F, 0F, 1F), crm(4F, 0F, 0F, 0F))
                ))
            ));

    public static final AnimationDefinition GUI_END = new AnimationDefinition(
            0.6F, false,
            Map.ofEntries(
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 16.32F, 0F, 0F),
                                cr(0.25F, 6.42F, 0F, 0F), cr(0.6F, -1.68F, 0F, 0F))
                )),
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -4F, 0F, 0F),
                                cr(0.25F, -1.8F, 0F, 0F), cr(0.6F, 0F, 0F, 0F))
                )),
                Map.entry("right_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -62F, 0F, -5.32F),
                                cr(0.25F, -27.9F, 0F, -1.47F), cr(0.6F, 0F, 0F, 1.68F))
                )),
                Map.entry("left_arm", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, -65.45F, 0F, 5.32F),
                                cr(0.25F, -31.35F, 0F, 1.47F), cr(0.6F, -3.45F, 0F, -1.68F))
                )),
                Map.entry("left_ear", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, 5.05F),
                                cr(0.25F, 0F, 0F, 5.05F), cr(0.6F, 0F, 0F, 5.05F))
                )),
                Map.entry("right_ear", List.of(
                                new AnimationChannel(Targets.ROTATION, cr(0F, 0F, 0F, -0.85F),
                                cr(0.25F, 0F, 0F, -0.85F), cr(0.6F, 0F, 0F, -0.85F))
                ))
            ));

    private PiglinBarterAnimations() {
    }

    private static Keyframe cr(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, z), Interpolations.LINEAR);
    }

    private static Keyframe crm(float t, float x, float y, float z) {
        return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, z), Interpolations.CATMULLROM);
    }
}
