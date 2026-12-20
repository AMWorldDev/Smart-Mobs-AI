package com.smartanimals.client.animation;

import com.smartanimals.client.render.SlimeStickyRenderState;
import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

public final class SlimeStickyAnimator {

    private SlimeStickyAnimator() {
    }

    private record Baked(
            Function<String, ModelPart> lookup,
            boolean outer,
            Map<AnimationDefinition, KeyframeAnimation> animations,
            java.util.Set<ModelPart> animatedParts,
            boolean applied,
            boolean supported) {
    }

    private static final Map<Model<?>, Baked> CACHE = new WeakHashMap<>();

    private static final AnimationDefinition[] INNER_DEFS = {
            SlimeStickyAnimations.ENTER_INNER,
            SlimeStickyAnimations.IDLE_INNER,
            SlimeStickyAnimations.EXIT_INNER,
            SlimeStickyAnimations.MELT_INNER};
    private static final AnimationDefinition[] OUTER_DEFS = {
            SlimeStickyAnimations.ENTER_OUTER,
            SlimeStickyAnimations.IDLE_OUTER,
            SlimeStickyAnimations.EXIT_OUTER,
            SlimeStickyAnimations.MELT_OUTER};

    private static int clipIndex(int phase) {
        return switch (phase) {
            case SlimeStickyState.ENTER -> 0;
            case SlimeStickyState.IDLE -> 1;
            case SlimeStickyState.EXIT -> 2;
            case SlimeStickyState.MELT -> 3;
            default -> -1;
        };
    }

    public static void apply(Model<?> model, SlimeRenderState state) {
        if (!(state instanceof SlimeStickyRenderState sticky)) {
            return;
        }
        int phase = sticky.sa$stickyPhase();
        Baked baked = CACHE.computeIfAbsent(model, SlimeStickyAnimator::bake);
        if (!baked.supported()) {
            return;
        }

        int clip = clipIndex(phase);
        if (clip < 0) {
            if (baked.applied()) {
                baked.animatedParts().forEach(ModelPart::resetPose);
                CACHE.put(model, new Baked(baked.lookup(), baked.outer(),
                        baked.animations(), baked.animatedParts(), false, true));
            }
            return;
        }

        AnimationDefinition definition = (baked.outer() ? OUTER_DEFS : INNER_DEFS)[clip];
        KeyframeAnimation animation = baked.animations().get(definition);
        if (animation == null) {
            return;
        }

        float seconds = sticky.sa$stickyAge() / 20.0F;
        long lengthMillis = (long) (definition.lengthInSeconds() * 1000.0F);
        long elapsedMillis = (long) (seconds * 1000.0F);
        elapsedMillis = definition.looping()
                ? Math.floorMod(elapsedMillis, lengthMillis)
                : Math.min(elapsedMillis, lengthMillis);

        baked.animatedParts().forEach(ModelPart::resetPose);
        animation.apply(elapsedMillis, 1.0F);

        if (!baked.applied()) {
            CACHE.put(model, new Baked(baked.lookup(), baked.outer(),
                    baked.animations(), baked.animatedParts(), true, true));
        }
    }

    private static Baked bake(Model<?> model) {
        ModelPart root = model.root();
        Function<String, ModelPart> lookup = root.createPartLookup();
        boolean outer = lookup.apply("shell") != null;
        AnimationDefinition[] defs = outer ? OUTER_DEFS : INNER_DEFS;

        Map<AnimationDefinition, KeyframeAnimation> animations = new HashMap<>();
        Map<ModelPart, Boolean> parts = new java.util.LinkedHashMap<>();
        for (AnimationDefinition def : defs) {
            boolean missing = false;
            for (String bone : def.boneAnimations().keySet()) {
                ModelPart part = lookup.apply(bone);
                if (part == null) {
                    missing = true;
                    break;
                }
                parts.put(part, Boolean.TRUE);
            }
            if (missing) {
                return new Baked(lookup, outer, Map.of(), java.util.Set.of(), false, false);
            }
            animations.put(def, def.bake(root));
        }
        return new Baked(lookup, outer, animations,
                java.util.Set.copyOf(parts.keySet()), false, true);
    }
}
