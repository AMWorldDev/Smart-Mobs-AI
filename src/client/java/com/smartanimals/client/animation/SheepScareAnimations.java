package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class SheepScareAnimations {

    public static final AnimationDefinition SCARE = new AnimationDefinition(
            0.4F, false,
            Map.ofEntries(
                Map.entry("body", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -4.0F, 0.0F, 0.0F), crm(0.05F, 2.0F, 0.0F, 0.0F),
                                crm(0.075F, -5.0F, 0.0F, 0.0F), crm(0.1F, -11.0F, 0.0F, 0.0F),
                                crm(0.15F, -9.0F, 0.0F, 0.0F), crm(0.2F, -2.0F, 0.0F, 0.0F),
                                crm(0.25F, 4.0F, 0.0F, 0.0F), cr(0.3F, 3.0F, 0.0F, 0.8F),
                                cr(0.35F, 3.0F, 0.0F, -0.56F), cr(0.4F, 3.0F, 0.0F, 0.32F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.3F, 0.4F), cpm(0.05F, 0.0F, -0.5F, 0.6F),
                                cpm(0.075F, 0.0F, 1.0F, 0.9F), cpm(0.1F, 0.0F, 2.0F, 1.2F),
                                cpm(0.15F, 0.0F, 2.8F, 1.5F), cpm(0.2F, 0.0F, 1.4F, 1.6F),
                                cpm(0.25F, 0.0F, -1.0F, 1.8F), cp(0.3F, 0.3F, -0.94F, 1.8F),
                                cp(0.35F, -0.21F, -1.042F, 1.7F), cp(0.4F, 0.12F, -0.876F, 1.5F))
                )),
                Map.entry("head", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -24.0F, 0.0F, 0.0F), crm(0.05F, -12.0F, 0.0F, 0.0F),
                                crm(0.075F, -20.0F, 0.0F, 0.0F), crm(0.1F, -27.0F, 0.0F, 0.0F),
                                crm(0.15F, -19.0F, 0.0F, 0.0F), crm(0.2F, -2.0F, 0.0F, 0.0F),
                                crm(0.25F, 12.0F, 0.0F, 0.0F), cr(0.3F, 11.0F, -5.0F, 2.0F),
                                cr(0.35F, 10.0F, 5.9F, -1.4F), cr(0.4F, 8.0F, 1.2F, 0.8F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 1.4F, 1.155F), cpm(0.05F, 0.0F, -0.648F, 1.241F),
                                cpm(0.075F, 0.0F, 2.075F, 1.651F), cpm(0.1F, 0.0F, 4.126F, 2.193F),
                                cpm(0.15F, 0.0F, 4.477F, 2.267F), cpm(0.2F, 0.0F, 1.75F, 2.171F),
                                cpm(0.25F, 0.0F, -1.995F, 2.394F), cp(0.3F, 0.3F, -1.762F, 2.366F),
                                cp(0.35F, -0.21F, -1.864F, 2.166F), cp(0.4F, 0.12F, -1.498F, 1.766F))
                )),
                Map.entry("left_front_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -3.66F, 0.0F, 0.0F), crm(0.05F, -10.055F, 0.0F, 0.0F),
                                crm(0.075F, -26.512F, 0.0F, 0.0F), crm(0.1F, -41.966F, 0.0F, 0.0F),
                                crm(0.15F, -47.346F, 0.0F, 0.0F), crm(0.2F, -40.507F, 0.0F, 0.0F),
                                crm(0.25F, -21.076F, 0.0F, 0.0F), cr(0.3F, -17.247F, 0.0F, 0.0F),
                                cr(0.35F, -18.802F, 0.0F, 0.0F), cr(0.4F, -14.514F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.805F, -0.071F), cpm(0.05F, 0.0F, 0.0F, 0.849F),
                                cpm(0.075F, 0.0F, 2.337F, 0.317F), cpm(0.1F, 0.0F, 4.964F, -0.007F),
                                cpm(0.15F, 0.0F, 5.981F, 0.491F), cpm(0.2F, 0.0F, 2.649F, 1.36F),
                                cpm(0.25F, 0.0F, 0.0F, 2.305F), cp(0.3F, 0.3F, 0.0F, 2.176F),
                                cp(0.35F, -0.21F, 0.0F, 2.076F), cp(0.4F, 0.12F, 0.0F, 1.876F))
                )),
                Map.entry("left_hind_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, 0.48F, 0.0F, 0.0F), crm(0.05F, -4.02F, 0.0F, 0.0F),
                                crm(0.075F, 6.707F, 0.0F, 0.0F), crm(0.1F, 17.086F, 0.0F, 0.0F),
                                crm(0.15F, 18.36F, 0.0F, 0.0F), crm(0.2F, 5.528F, 0.0F, 0.0F),
                                crm(0.25F, -10.934F, 0.0F, 0.0F), cr(0.3F, -11.567F, 0.0F, 0.0F),
                                cr(0.35F, -9.042F, 0.0F, 0.0F), cr(0.4F, -9.394F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.0F, -0.1F), cpm(0.05F, 0.0F, 0.0F, 0.841F),
                                cpm(0.075F, 0.0F, 0.591F, 0.271F), cpm(0.1F, 0.0F, 1.175F, -0.228F),
                                cpm(0.15F, 0.0F, 2.104F, 0.343F), cpm(0.2F, 0.0F, 1.23F, 1.353F),
                                cpm(0.25F, 0.0F, 0.0F, 2.276F), cp(0.3F, 0.3F, 0.0F, 2.159F),
                                cp(0.35F, -0.21F, 0.0F, 2.059F), cp(0.4F, 0.12F, 0.0F, 1.859F))
                )),
                Map.entry("right_front_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, -3.66F, 0.0F, 0.0F), crm(0.05F, -10.055F, 0.0F, 0.0F),
                                crm(0.075F, -26.512F, 0.0F, 0.0F), crm(0.1F, -41.966F, 0.0F, 0.0F),
                                crm(0.15F, -47.346F, 0.0F, 0.0F), crm(0.2F, -40.507F, 0.0F, 0.0F),
                                crm(0.25F, -21.076F, 0.0F, 0.0F), cr(0.3F, -19.647F, 0.0F, 0.0F),
                                cr(0.35F, -17.122F, 0.0F, 0.0F), cr(0.4F, -15.474F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.805F, -0.071F), cpm(0.05F, 0.0F, 0.0F, 0.849F),
                                cpm(0.075F, 0.0F, 2.337F, 0.317F), cpm(0.1F, 0.0F, 4.964F, -0.007F),
                                cpm(0.15F, 0.0F, 5.981F, 0.491F), cpm(0.2F, 0.0F, 2.649F, 1.36F),
                                cpm(0.25F, 0.0F, 0.0F, 2.305F), cp(0.3F, 0.3F, 0.0F, 2.176F),
                                cp(0.35F, -0.21F, 0.0F, 2.076F), cp(0.4F, 0.12F, 0.0F, 1.876F))
                )),
                Map.entry("right_hind_leg", List.of(
                                new AnimationChannel(Targets.ROTATION, crm(0.0F, 0.0F, 0.0F, 0.0F),
                                crm(0.025F, 0.48F, 0.0F, 0.0F), crm(0.05F, -4.02F, 0.0F, 0.0F),
                                crm(0.075F, 6.707F, 0.0F, 0.0F), crm(0.1F, 17.086F, 0.0F, 0.0F),
                                crm(0.15F, 18.36F, 0.0F, 0.0F), crm(0.2F, 5.528F, 0.0F, 0.0F),
                                crm(0.25F, -10.934F, 0.0F, 0.0F), cr(0.3F, -9.167F, 0.0F, 0.0F),
                                cr(0.35F, -10.722F, 0.0F, 0.0F), cr(0.4F, -8.434F, 0.0F, 0.0F)),
                                new AnimationChannel(Targets.POSITION, cpm(0.0F, 0.0F, 0.0F, 0.0F),
                                cpm(0.025F, 0.0F, 0.0F, -0.1F), cpm(0.05F, 0.0F, 0.0F, 0.841F),
                                cpm(0.075F, 0.0F, 0.591F, 0.271F), cpm(0.1F, 0.0F, 1.175F, -0.228F),
                                cpm(0.15F, 0.0F, 2.104F, 0.343F), cpm(0.2F, 0.0F, 1.23F, 1.353F),
                                cpm(0.25F, 0.0F, 0.0F, 2.276F), cp(0.3F, 0.3F, 0.0F, 2.159F),
                                cp(0.35F, -0.21F, 0.0F, 2.059F), cp(0.4F, 0.12F, 0.0F, 1.859F))
                ))
            ));

    private SheepScareAnimations() {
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
