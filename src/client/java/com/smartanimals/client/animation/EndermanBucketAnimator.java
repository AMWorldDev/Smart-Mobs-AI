package com.smartanimals.client.animation;

import com.smartanimals.entity.EndermanBucketAnimationState;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

public final class EndermanBucketAnimator {

    private EndermanBucketAnimator() {
    }

    private record Baked(
            Function<String, ModelPart> lookup,
            Map<Integer, AnimationDefinition> defs,
            Map<Integer, KeyframeAnimation> animations,
            boolean supported) {
    }

    private static final Map<Model<?>, Baked> CACHE = new WeakHashMap<>();

    public static void apply(Model<?> model, int phase, float ageTicks) {
        AnimationDefinition definition = definition(phase);
        if (definition == null || ageTicks < 0.0F) {
            return;
        }

        Baked baked = CACHE.computeIfAbsent(model, EndermanBucketAnimator::bake);
        if (!baked.supported()) {
            return;
        }

        float time = Math.min(ageTicks / 20.0F, definition.lengthInSeconds());
        long elapsedMillis = (long) (time * 1000.0F);
        baked.animations().get(phase).apply(elapsedMillis, 1.0F);
    }

    public static boolean itemVisible(int phase, float ageTicks) {
        float[] times;
        float[] values;
        switch (phase) {
            case EndermanBucketAnimationState.STEAL -> {
                times = EndermanBucketAnimations.STEAL_BUCKET_SCALE_T;
                values = EndermanBucketAnimations.STEAL_BUCKET_SCALE_V;
            }
            case EndermanBucketAnimationState.THROW -> {
                times = EndermanBucketAnimations.THROW_BUCKET_SCALE_T;
                values = EndermanBucketAnimations.THROW_BUCKET_SCALE_V;
            }
            default -> {
                return false;
            }
        }

        float t = Math.max(0.0F, Math.min(ageTicks / 20.0F, times[times.length - 1]));
        int i = 0;
        while (i < times.length - 2 && times[i + 1] < t) {
            i++;
        }
        float span = times[i + 1] - times[i];
        float f = span <= 0.0F ? 0.0F : (t - times[i]) / span;
        float scaleX = values[i] + (values[i + 1] - values[i]) * f;
        return scaleX > 0.5F;
    }

    private static AnimationDefinition definition(int phase) {
        return switch (phase) {
            case EndermanBucketAnimationState.STEAL -> EndermanBucketAnimations.STEAL_BUCKET;
            case EndermanBucketAnimationState.THROW -> EndermanBucketAnimations.THROW_BUCKET;
            default -> null;
        };
    }

    private static Baked bake(Model<?> model) {
        ModelPart root = model.root();
        Function<String, ModelPart> lookup = root.createPartLookup();

        Map<Integer, AnimationDefinition> defs = new HashMap<>();
        defs.put(EndermanBucketAnimationState.STEAL, EndermanBucketAnimations.STEAL_BUCKET);
        defs.put(EndermanBucketAnimationState.THROW, EndermanBucketAnimations.THROW_BUCKET);

        for (AnimationDefinition def : defs.values()) {
            for (String bone : def.boneAnimations().keySet()) {
                if (lookup.apply(bone) == null) {
                    return new Baked(lookup, defs, Map.of(), false);
                }
            }
        }

        Map<Integer, KeyframeAnimation> animations = new HashMap<>();
        for (Map.Entry<Integer, AnimationDefinition> e : defs.entrySet()) {
            animations.put(e.getKey(), e.getValue().bake(root));
        }
        return new Baked(lookup, defs, animations, true);
    }
}
