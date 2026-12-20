package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

import java.util.List;
import java.util.Map;

public final class ZombieAxeAnimations {

    public static final AnimationDefinition JUMP_ATTACK = new AnimationDefinition(
            1.05F, false,
            Map.ofEntries(
                Map.entry("root", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.15F, 24.0F, -14.0F, 0.0F), crm(0.27F, 4.0F, -22.0F, 0.0F),
                                        cr(0.42F, -20.0F, -30.0F, 0.0F), crm(0.5F, -24.0F, -32.0F, 0.0F),
                                        cr(0.6F, 40.0F, 20.0F, 0.0F), cr(0.68F, 48.0F, 26.0F, 0.0F),
                                        cr(0.8F, 40.0F, 20.0F, 0.0F), cr(1.05F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.15F, 0.0F, 1.8F, 0.0F), cpm(0.27F, 0.0F, -4.0F, 0.0F),
                                        cp(0.42F, 0.0F, -11.0F, 0.0F), cpm(0.5F, 0.0F, -10.0F, 0.0F),
                                        cp(0.6F, 0.0F, 1.2F, 0.0F), cp(0.68F, 0.0F, 2.0F, 0.0F),
                                        cp(0.8F, 0.0F, 1.5F, 0.0F), cp(1.05F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("head", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.15F, 5.3324F, -4.8371F, 4.0646F),
                                        crm(0.27F, 1.7176F, -4.0401F, 1.2382F),
                                        cr(0.42F, -3.3062F, -5.3162F, -8.6605F),
                                        crm(0.5F, -4.2929F, -5.9798F, -11.0693F),
                                        cr(0.6F, 9.5332F, 7.4901F, -10.2941F),
                                        cr(0.68F, 6.779F, 10.4372F, -16.4436F),
                                        cr(0.8F, 9.5332F, 7.4901F, -10.2941F), cr(1.05F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.15F, 1.1808F, -1.0375F, -4.7359F),
                                        cpm(0.27F, 0.3136F, -0.0292F, -0.7761F),
                                        cp(0.42F, -2.0521F, -0.7237F, 3.5544F),
                                        cpm(0.5F, -2.5865F, -1.0375F, 4.1392F),
                                        cp(0.6F, -2.6382F, -2.8075F, -7.2483F),
                                        cp(0.68F, -3.9093F, -3.9704F, -8.0152F),
                                        cp(0.8F, -2.6382F, -2.8075F, -7.2483F), cp(1.05F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_arm", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.15F, -8.5253F, -8.005F, -12.896F),
                                        crm(0.27F, -107.781F, -18.8505F, -23.2581F),
                                        cr(0.42F, 156.1168F, -34.5454F, -20.6429F),
                                        crm(0.5F, 133.076F, -36.7F, -16.0005F),
                                        cr(0.6F, -13.106F, 14.7515F, 6.3295F),
                                        cr(0.68F, 21.4286F, 15.2934F, 9.6611F),
                                        cr(0.8F, 8.6F, 12.0616F, 9.3732F), cr(1.05F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.15F, 1.1325F, -0.8645F, -5.1562F),
                                        cpm(0.27F, 0.6254F, -0.0244F, -2.5198F),
                                        cp(0.42F, -1.0402F, -0.6031F, 0.462F),
                                        cpm(0.5F, -1.3956F, -0.8645F, 0.7997F),
                                        cp(0.6F, -1.8969F, -2.3396F, -4.3301F),
                                        cp(0.68F, -2.7517F, -3.3087F, -4.4875F),
                                        cp(0.8F, -1.8969F, -2.3396F, -4.3301F), cp(1.05F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_arm", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.15F, 50.1015F, -19.2816F, 13.541F),
                                        crm(0.27F, -50.7589F, -21.6248F, 25.8786F),
                                        cr(0.42F, -116.8985F, -16.5537F, 29.3512F),
                                        crm(0.5F, -116.503F, -15.4627F, 30.1514F),
                                        cr(0.6F, 78.9481F, 1.0551F, 21.0816F),
                                        cr(0.68F, 100.6659F, 7.4002F, 15.929F),
                                        cr(0.8F, 79.3758F, 7.9684F, 13.8292F), cr(1.05F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.15F, 0.8355F, -0.8645F, -2.7369F),
                                        cpm(0.27F, -0.1028F, -0.0244F, 1.2263F),
                                        cp(0.42F, -2.38F, -0.6031F, 5.462F),
                                        cpm(0.5F, -2.9151F, -0.8645F, 6.0989F),
                                        cp(0.6F, -2.5F, -2.3396F, -7.7503F),
                                        cp(0.68F, -3.7638F, -3.3087F, -8.8712F),
                                        cp(0.8F, -2.5F, -2.3396F, -7.7503F), cp(1.05F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_leg", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.15F, -38.0F, 0.0F, -3.0F), crm(0.27F, 12.0F, 0.0F, 0.0F),
                                        cr(0.42F, -48.0F, 0.0F, -4.0F), crm(0.5F, -52.0F, 0.0F, -4.0F),
                                        cr(0.6F, -40.0F, 0.0F, -4.0F), cr(0.68F, -44.0F, 0.0F, -4.0F),
                                        cr(0.8F, -40.0F, 0.0F, -3.0F), cr(1.05F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_leg", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.15F, 38.0F, 0.0F, 3.0F), crm(0.27F, 34.0F, 0.0F, 2.0F),
                                        cr(0.42F, 20.0F, 0.0F, 4.0F), crm(0.5F, 12.0F, 0.0F, 4.0F),
                                        cr(0.6F, 40.0F, 0.0F, 4.0F), cr(0.68F, 44.0F, 0.0F, 4.0F),
                                        cr(0.8F, 40.0F, 0.0F, 3.0F), cr(1.05F, 0.0F, 0.0F, 0.0F))
                ))
            ));

    public static final AnimationDefinition OVERHEAD_ATTACK = new AnimationDefinition(
            0.85F, false,
            Map.ofEntries(
                Map.entry("root", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.14F, -16.0F, 0.0F, 0.0F), crm(0.32F, -22.0F, 0.0F, 0.0F),
                                        cr(0.42F, 10.0F, 0.0F, 0.0F), cr(0.5F, 38.0F, 0.0F, 0.0F),
                                        cr(0.62F, 34.0F, 0.0F, 0.0F), cr(0.85F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.14F, 0.0F, 1.8F, 0.0F), cpm(0.32F, 0.0F, -11.0F, 0.0F),
                                        cp(0.42F, 0.0F, -7.0F, 0.0F), cp(0.5F, 0.0F, 1.8F, 0.0F),
                                        cp(0.62F, 0.0F, 1.5F, 0.0F), cp(0.85F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("head", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.14F, -6.0F, 0.0F, 0.0F), crm(0.32F, -8.0F, 0.0F, 0.0F),
                                        cr(0.42F, 4.0F, 0.0F, 0.0F), cr(0.5F, 10.0F, 0.0F, 0.0F),
                                        cr(0.62F, 10.0F, 0.0F, 0.0F), cr(0.85F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.14F, 0.0F, -0.4649F, 3.3076F),
                                        cpm(0.32F, 0.0F, -0.8738F, 4.4953F),
                                        cp(0.42F, 0.0F, -0.1823F, -2.0838F),
                                        cp(0.5F, 0.0F, -2.5439F, -7.3879F),
                                        cp(0.62F, 0.0F, -2.0515F, -6.7103F), cp(0.85F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_arm", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.14F, 169.452F, -3.8235F, -13.4778F),
                                        crm(0.32F, 133.9806F, -6.6475F, -16.7655F),
                                        cr(0.42F, -119.7771F, 15.5158F, -7.3892F),
                                        cr(0.5F, -15.259F, 15.6354F, 12.6303F),
                                        cr(0.62F, -14.3293F, 16.472F, 11.5043F), cr(0.85F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.14F, 0.0F, -0.3874F, 2.7564F),
                                        cpm(0.32F, 0.0F, -0.7282F, 3.7461F),
                                        cp(0.42F, 0.0F, -0.1519F, -1.7365F),
                                        cp(0.5F, 0.0F, -2.1199F, -6.1566F),
                                        cp(0.62F, 0.0F, -1.7096F, -5.5919F), cp(0.85F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_arm", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.14F, 169.452F, 3.8235F, 13.4778F),
                                        crm(0.32F, 133.9806F, 6.6475F, 16.7655F),
                                        cr(0.42F, -119.7771F, -15.5158F, 7.3892F),
                                        cr(0.5F, -15.259F, -15.6354F, -12.6303F),
                                        cr(0.62F, -14.3293F, -16.472F, -11.5043F), cr(0.85F, 0.0F, 0.0F, 0.0F)),
                                        new AnimationChannel(Targets.POSITION, cp(0.0F, 0.0F, 0.0F, 0.0F),
                                        cp(0.14F, 0.0F, -0.3874F, 2.7564F),
                                        cpm(0.32F, 0.0F, -0.7282F, 3.7461F),
                                        cp(0.42F, 0.0F, -0.1519F, -1.7365F),
                                        cp(0.5F, 0.0F, -2.1199F, -6.1566F),
                                        cp(0.62F, 0.0F, -1.7096F, -5.5919F), cp(0.85F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("left_leg", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.14F, -36.0F, 0.0F, -3.0F), crm(0.32F, -48.0F, 0.0F, -4.0F),
                                        cr(0.42F, -45.0F, 0.0F, -4.0F), cr(0.5F, -42.0F, 0.0F, -4.0F),
                                        cr(0.62F, -36.0F, 0.0F, -4.0F), cr(0.85F, 0.0F, 0.0F, 0.0F))
                )),
                Map.entry("right_leg", List.of(
                                        new AnimationChannel(Targets.ROTATION, cr(0.0F, 0.0F, 0.0F, 0.0F),
                                        cr(0.14F, 36.0F, 0.0F, 3.0F), crm(0.32F, 20.0F, 0.0F, 4.0F),
                                        cr(0.42F, 28.0F, 0.0F, 4.0F), cr(0.5F, 42.0F, 0.0F, 4.0F),
                                        cr(0.62F, 36.0F, 0.0F, 4.0F), cr(0.85F, 0.0F, 0.0F, 0.0F))
                ))
            ));

    private ZombieAxeAnimations() {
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
}
