package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class SlimeStickyAnimations {

    public static final AnimationDefinition ENTER_INNER = new AnimationDefinition(
            0.9F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.posVec(0F, -0.119F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.15F, KeyframeAnimations.posVec(0F, -0.626F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.2F, KeyframeAnimations.posVec(0F, -0.83F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.275F, KeyframeAnimations.posVec(0F, -0.95F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.9F, KeyframeAnimations.posVec(0F, -0.949F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.025F, KeyframeAnimations.scaleVec(1.01F, 0.974F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(1.02F, 0.907F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.15F, KeyframeAnimations.scaleVec(1.2F, 0.513F, 1.09F), Interpolations.LINEAR),
                                    new Keyframe(0.2F, KeyframeAnimations.scaleVec(1.34F, 0.354F, 1.2F), Interpolations.LINEAR),
                                    new Keyframe(0.275F, KeyframeAnimations.scaleVec(1.56F, 0.221F, 1.42F), Interpolations.LINEAR),
                                    new Keyframe(0.35F, KeyframeAnimations.scaleVec(1.65F, 0.19F, 1.61F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1.48F, 0.261F, 1.5F), Interpolations.LINEAR),
                                    new Keyframe(0.9F, KeyframeAnimations.scaleVec(1.48F, 0.261F, 1.48F), Interpolations.LINEAR))
                )),
                Map.entry("eyes", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.025F, KeyframeAnimations.posVec(0F, -0.139F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.posVec(0F, -0.492F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.15F, KeyframeAnimations.posVec(0F, -2.57F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.2F, KeyframeAnimations.posVec(0F, -3.41F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.275F, KeyframeAnimations.posVec(0F, -4.06F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.35F, KeyframeAnimations.posVec(0F, -4.19F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.posVec(0F, -3.9F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.9F, KeyframeAnimations.posVec(0F, -3.91F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.025F, KeyframeAnimations.scaleVec(1F, 0.989F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(1F, 0.955F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.15F, KeyframeAnimations.scaleVec(1.04F, 0.605F, 1.09F), Interpolations.LINEAR),
                                    new Keyframe(0.2F, KeyframeAnimations.scaleVec(1.11F, 0.42F, 1.2F), Interpolations.LINEAR),
                                    new Keyframe(0.275F, KeyframeAnimations.scaleVec(1.25F, 0.259F, 1.42F), Interpolations.LINEAR),
                                    new Keyframe(0.35F, KeyframeAnimations.scaleVec(1.32F, 0.222F, 1.58F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1.19F, 0.308F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.9F, KeyframeAnimations.scaleVec(1.19F, 0.307F, 1.48F), Interpolations.LINEAR))
                )),
                Map.entry("mouth", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.025F, KeyframeAnimations.posVec(0F, -0.073F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.posVec(0F, -0.259F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.15F, KeyframeAnimations.posVec(0F, -1.36F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.2F, KeyframeAnimations.posVec(0F, -1.8F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.275F, KeyframeAnimations.posVec(0F, -2.12F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.35F, KeyframeAnimations.posVec(0F, -2.17F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.posVec(0F, -2.06F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.9F, KeyframeAnimations.posVec(0F, -2.06F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.025F, KeyframeAnimations.scaleVec(1.02F, 1F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(1.06F, 0.998F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.15F, KeyframeAnimations.scaleVec(1.43F, 0.783F, 1.09F), Interpolations.LINEAR),
                                    new Keyframe(0.2F, KeyframeAnimations.scaleVec(1.69F, 0.601F, 1.2F), Interpolations.LINEAR),
                                    new Keyframe(0.275F, KeyframeAnimations.scaleVec(2.03F, 0.398F, 1.42F), Interpolations.LINEAR),
                                    new Keyframe(0.35F, KeyframeAnimations.scaleVec(2.14F, 0.342F, 1.58F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1.92F, 0.47F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.9F, KeyframeAnimations.scaleVec(1.92F, 0.469F, 1.48F), Interpolations.LINEAR))
                ))
            ));

    public static final AnimationDefinition ENTER_OUTER = new AnimationDefinition(
            0.9F, false,
            Map.ofEntries(
                Map.entry("shell", List.of(
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.025F, KeyframeAnimations.scaleVec(1.01F, 0.975F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(1.03F, 0.912F, 1F), Interpolations.LINEAR),
                                    new Keyframe(0.15F, KeyframeAnimations.scaleVec(1.13F, 0.537F, 1.07F), Interpolations.LINEAR),
                                    new Keyframe(0.2F, KeyframeAnimations.scaleVec(1.21F, 0.386F, 1.13F), Interpolations.LINEAR),
                                    new Keyframe(0.275F, KeyframeAnimations.scaleVec(1.31F, 0.26F, 1.25F), Interpolations.LINEAR),
                                    new Keyframe(0.35F, KeyframeAnimations.scaleVec(1.32F, 0.23F, 1.32F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1.24F, 0.298F, 1.24F), Interpolations.LINEAR),
                                    new Keyframe(0.9F, KeyframeAnimations.scaleVec(1.24F, 0.298F, 1.24F), Interpolations.LINEAR))
                ))
            ));

    public static final AnimationDefinition IDLE_INNER = new AnimationDefinition(
            1F, true,
            Map.ofEntries(
                Map.entry("body", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -0.95F, 0F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.posVec(0F, -0.95F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.48F, 0.26F, 1.49F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(1.45F, 0.279F, 1.44F), Interpolations.LINEAR),
                                    new Keyframe(0.75F, KeyframeAnimations.scaleVec(1.52F, 0.24F, 1.52F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(1.48F, 0.26F, 1.49F), Interpolations.LINEAR))
                )),
                Map.entry("eyes", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -3.91F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.posVec(0F, -3.81F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.75F, KeyframeAnimations.posVec(0F, -3.99F, 0F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.posVec(0F, -3.91F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.19F, 0.306F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(1.17F, 0.329F, 1.44F), Interpolations.LINEAR),
                                    new Keyframe(0.75F, KeyframeAnimations.scaleVec(1.22F, 0.281F, 1.5F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(1.19F, 0.306F, 1.48F), Interpolations.LINEAR))
                )),
                Map.entry("mouth", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -2.06F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.posVec(0F, -2.01F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.75F, KeyframeAnimations.posVec(0F, -2.09F, 0F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.posVec(0F, -2.06F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.92F, 0.468F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(1.86F, 0.496F, 1.44F), Interpolations.LINEAR),
                                    new Keyframe(0.75F, KeyframeAnimations.scaleVec(1.98F, 0.432F, 1.5F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(1.92F, 0.468F, 1.48F), Interpolations.LINEAR))
                ))
            ));

    public static final AnimationDefinition IDLE_OUTER = new AnimationDefinition(
            1F, true,
            Map.ofEntries(
                Map.entry("shell", List.of(
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.24F, 0.297F, 1.24F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(1.22F, 0.315F, 1.22F), Interpolations.LINEAR),
                                    new Keyframe(0.75F, KeyframeAnimations.scaleVec(1.26F, 0.278F, 1.26F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(1.24F, 0.297F, 1.24F), Interpolations.LINEAR))
                ))
            ));

    public static final AnimationDefinition EXIT_INNER = new AnimationDefinition(
            2F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -0.95F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.125F, KeyframeAnimations.posVec(0F, -0.949F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.175F, KeyframeAnimations.posVec(0F, -0.805F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.375F, KeyframeAnimations.posVec(0F, 0.483F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.425F, KeyframeAnimations.posVec(0F, 0.61F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.725F, KeyframeAnimations.posVec(0F, -0.188F, 0F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR),
                                    new Keyframe(2F, KeyframeAnimations.posVec(0F, -0.006F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.48F, 0.26F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(1.59F, 0.212F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.125F, KeyframeAnimations.scaleVec(1.48F, 0.261F, 1.58F), Interpolations.LINEAR),
                                    new Keyframe(0.175F, KeyframeAnimations.scaleVec(1.32F, 0.373F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.996F, 1.02F, 1.08F), Interpolations.LINEAR),
                                    new Keyframe(0.375F, KeyframeAnimations.scaleVec(0.942F, 1.28F, 0.971F), Interpolations.LINEAR),
                                    new Keyframe(0.425F, KeyframeAnimations.scaleVec(0.934F, 1.33F, 0.942F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1F, 1F, 0.973F), Interpolations.LINEAR),
                                    new Keyframe(0.725F, KeyframeAnimations.scaleVec(1.04F, 0.854F, 1.03F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(0.985F, 1.06F, 0.991F), Interpolations.LINEAR),
                                    new Keyframe(2F, KeyframeAnimations.scaleVec(1F, 0.995F, 1F), Interpolations.LINEAR))
                )),
                Map.entry("eyes", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -3.91F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.posVec(0.287F, -4.1F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.125F, KeyframeAnimations.posVec(-0.15F, -3.9F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.175F, KeyframeAnimations.posVec(-0.123F, -3.31F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.posVec(0F, 0.072F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.375F, KeyframeAnimations.posVec(-0.055F, 1.61F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.425F, KeyframeAnimations.posVec(0.045F, 1.93F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.posVec(0F, 0.001F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.725F, KeyframeAnimations.posVec(-0.014F, -0.772F, 0F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.posVec(0F, 0.244F, 0F), Interpolations.LINEAR),
                                    new Keyframe(2F, KeyframeAnimations.posVec(0F, -0.025F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.19F, 0.306F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(1.27F, 0.248F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.125F, KeyframeAnimations.scaleVec(1.19F, 0.308F, 1.51F), Interpolations.LINEAR),
                                    new Keyframe(0.175F, KeyframeAnimations.scaleVec(1.1F, 0.443F, 1.44F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.996F, 1.04F, 1.08F), Interpolations.LINEAR),
                                    new Keyframe(0.375F, KeyframeAnimations.scaleVec(0.942F, 1.64F, 0.971F), Interpolations.LINEAR),
                                    new Keyframe(0.425F, KeyframeAnimations.scaleVec(0.934F, 1.73F, 0.942F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1F, 1F, 0.973F), Interpolations.LINEAR),
                                    new Keyframe(0.725F, KeyframeAnimations.scaleVec(1F, 0.921F, 1.03F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(0.985F, 1.13F, 0.991F), Interpolations.LINEAR),
                                    new Keyframe(2F, KeyframeAnimations.scaleVec(1F, 0.998F, 1F), Interpolations.LINEAR))
                )),
                Map.entry("mouth", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -2.06F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.posVec(0F, -2.13F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.125F, KeyframeAnimations.posVec(0F, -2.06F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.175F, KeyframeAnimations.posVec(0F, -1.75F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.posVec(0F, 0.027F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.375F, KeyframeAnimations.posVec(0F, 0.905F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.425F, KeyframeAnimations.posVec(0F, 1.1F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR),
                                    new Keyframe(0.725F, KeyframeAnimations.posVec(0F, -0.407F, 0F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.posVec(0F, 0.092F, 0F), Interpolations.LINEAR),
                                    new Keyframe(2F, KeyframeAnimations.posVec(0F, -0.013F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.92F, 0.468F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(2.06F, 0.381F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(0.125F, KeyframeAnimations.scaleVec(1.92F, 0.469F, 1.51F), Interpolations.LINEAR),
                                    new Keyframe(0.175F, KeyframeAnimations.scaleVec(1.65F, 0.626F, 1.44F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.996F, 1.07F, 1.08F), Interpolations.LINEAR),
                                    new Keyframe(0.375F, KeyframeAnimations.scaleVec(0.942F, 2.24F, 0.971F), Interpolations.LINEAR),
                                    new Keyframe(0.425F, KeyframeAnimations.scaleVec(0.934F, 2.39F, 0.942F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1F, 1F, 0.973F), Interpolations.LINEAR),
                                    new Keyframe(0.725F, KeyframeAnimations.scaleVec(1.1F, 0.989F, 1.03F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(0.985F, 1.23F, 0.991F), Interpolations.LINEAR),
                                    new Keyframe(2F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR))
                ))
            ));

    public static final AnimationDefinition EXIT_OUTER = new AnimationDefinition(
            2F, false,
            Map.ofEntries(
                Map.entry("shell", List.of(
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.27F, 0.297F, 1.24F), Interpolations.LINEAR),
                                    new Keyframe(0.05F, KeyframeAnimations.scaleVec(1.29F, 0.251F, 1.27F), Interpolations.LINEAR),
                                    new Keyframe(0.125F, KeyframeAnimations.scaleVec(1.21F, 0.298F, 1.27F), Interpolations.LINEAR),
                                    new Keyframe(0.175F, KeyframeAnimations.scaleVec(1.11F, 0.404F, 1.21F), Interpolations.LINEAR),
                                    new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.985F, 1.02F, 1.02F), Interpolations.LINEAR),
                                    new Keyframe(0.375F, KeyframeAnimations.scaleVec(0.968F, 1.27F, 0.977F), Interpolations.LINEAR),
                                    new Keyframe(0.425F, KeyframeAnimations.scaleVec(0.968F, 1.31F, 0.968F), Interpolations.LINEAR),
                                    new Keyframe(0.6F, KeyframeAnimations.scaleVec(1.01F, 1F, 0.993F), Interpolations.LINEAR),
                                    new Keyframe(0.725F, KeyframeAnimations.scaleVec(1.02F, 0.861F, 1.02F), Interpolations.LINEAR),
                                    new Keyframe(1F, KeyframeAnimations.scaleVec(0.992F, 1.06F, 0.994F), Interpolations.LINEAR),
                                    new Keyframe(2F, KeyframeAnimations.scaleVec(1F, 0.995F, 1F), Interpolations.LINEAR))
                ))
            ));

    public static final AnimationDefinition MELT_INNER = new AnimationDefinition(
            4.8F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -0.95F, 0F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.posVec(0F, -0.95F, -2.16F), Interpolations.LINEAR),
                                    new Keyframe(2.58F, KeyframeAnimations.posVec(0F, 0.493F, -1.01F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.posVec(0F, -0.014F, 0.008F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.posVec(0F, -0.358F, 0.18F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.posVec(0F, 1.93F, 0.136F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.posVec(0F, -0.371F, -0.021F), Interpolations.LINEAR),
                                    new Keyframe(4.26F, KeyframeAnimations.posVec(0F, 0.026F, -0.003F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.48F, 0.26F, 1.49F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.scaleVec(2.02F, 0.034F, 2.37F), Interpolations.LINEAR),
                                    new Keyframe(2.58F, KeyframeAnimations.scaleVec(1.28F, 1.38F, 1.49F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.scaleVec(1.09F, 0.989F, 1.12F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.scaleVec(1.19F, 0.634F, 1.17F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.scaleVec(0.939F, 1.35F, 0.965F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.scaleVec(1.06F, 0.711F, 1.03F), Interpolations.LINEAR),
                                    new Keyframe(4.26F, KeyframeAnimations.scaleVec(1.01F, 1.02F, 1.02F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR))
                )),
                Map.entry("eyes", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -3.91F, 0F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.posVec(0F, -4.89F, -2.16F), Interpolations.LINEAR),
                                    new Keyframe(2.58F, KeyframeAnimations.posVec(0F, -2.93F, -1.01F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.posVec(0F, 0.748F, 0.008F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.posVec(0F, -1.73F, 0.18F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.posVec(0F, 1.48F, 0.136F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.posVec(0F, -1.27F, -0.021F), Interpolations.LINEAR),
                                    new Keyframe(4.26F, KeyframeAnimations.posVec(0F, -0.307F, -0.003F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.19F, 0.306F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.scaleVec(1.41F, 0.04F, 2.29F), Interpolations.LINEAR),
                                    new Keyframe(2.58F, KeyframeAnimations.scaleVec(1.11F, 0.48F, 1.49F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.scaleVec(1.04F, 1.14F, 1.12F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.scaleVec(1.08F, 1.15F, 1.17F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.scaleVec(0.976F, 0.999F, 0.965F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.scaleVec(1.03F, 1.14F, 1.03F), Interpolations.LINEAR),
                                    new Keyframe(4.26F, KeyframeAnimations.scaleVec(1F, 0.076F, 1.02F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR))
                )),
                Map.entry("mouth", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, -2.06F, 0F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.posVec(0F, -2.4F, -2.16F), Interpolations.LINEAR),
                                    new Keyframe(2.58F, KeyframeAnimations.posVec(0F, 1.07F, -1.01F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.posVec(0F, -0.03F, 0.008F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.posVec(0F, -0.906F, 0.18F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.posVec(0F, 2.45F, 0.136F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.posVec(0F, -0.804F, -0.021F), Interpolations.LINEAR),
                                    new Keyframe(4.26F, KeyframeAnimations.posVec(0F, 0.057F, -0.003F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.92F, 0.468F, 1.48F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.scaleVec(2.94F, 0.062F, 2.29F), Interpolations.LINEAR),
                                    new Keyframe(2.58F, KeyframeAnimations.scaleVec(1.53F, 1.28F, 1.49F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.scaleVec(1.18F, 0.992F, 1.12F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.scaleVec(1.36F, 0.738F, 1.17F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.scaleVec(0.883F, 1.25F, 0.965F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.scaleVec(1.12F, 0.793F, 1.03F), Interpolations.LINEAR),
                                    new Keyframe(4.26F, KeyframeAnimations.scaleVec(1.01F, 1.01F, 1.02F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR))
                ))
            ));

    public static final AnimationDefinition MELT_OUTER = new AnimationDefinition(
            4.8F, false,
            Map.ofEntries(
                Map.entry("shell", List.of(
                                    new AnimationChannel(Targets.POSITION,
                                    new Keyframe(0F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.posVec(0F, 0F, -2.16F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.posVec(0F, 0F, 0.008F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.posVec(0F, 0.112F, 0.18F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.posVec(0F, 1.49F, 0.136F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.posVec(0F, 0F, -0.021F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.posVec(0F, 0F, 0F), Interpolations.LINEAR)),
                                    new AnimationChannel(Targets.SCALE,
                                    new Keyframe(0F, KeyframeAnimations.scaleVec(1.24F, 0.297F, 1.24F), Interpolations.LINEAR),
                                    new Keyframe(2.3F, KeyframeAnimations.scaleVec(1.64F, 0.094F, 1.9F), Interpolations.LINEAR),
                                    new Keyframe(2.58F, KeyframeAnimations.scaleVec(1.17F, 1.33F, 1.33F), Interpolations.LINEAR),
                                    new Keyframe(2.84F, KeyframeAnimations.scaleVec(1.07F, 0.99F, 1.09F), Interpolations.LINEAR),
                                    new Keyframe(2.96F, KeyframeAnimations.scaleVec(1.14F, 0.667F, 1.12F), Interpolations.LINEAR),
                                    new Keyframe(3.28F, KeyframeAnimations.scaleVec(0.954F, 1.31F, 0.974F), Interpolations.LINEAR),
                                    new Keyframe(3.78F, KeyframeAnimations.scaleVec(1.05F, 0.737F, 1.02F), Interpolations.LINEAR),
                                    new Keyframe(4.26F, KeyframeAnimations.scaleVec(1F, 1.02F, 1.01F), Interpolations.LINEAR),
                                    new Keyframe(4.8F, KeyframeAnimations.scaleVec(1F, 1F, 1F), Interpolations.LINEAR))
                ))
            ));

    private SlimeStickyAnimations() {
    }
}
