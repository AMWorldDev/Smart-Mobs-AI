package com.smartanimals.client.animation;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

public final class ZombieSwordSweepAnimator {

    private ZombieSwordSweepAnimator() {
    }

    private record Baked(
            Function<String, ModelPart> lookup,
            Map<Integer, AnimationDefinition> defs,
            Map<Integer, KeyframeAnimation> animations,
            Map<ModelPart, Vector3f> basePositions,
            boolean applied,
            boolean supported) {
    }

    private static final Map<Model<?>, Baked> CACHE = new WeakHashMap<>();

    public static void apply(Model<?> model, int variant, float ageTicks) {
        Baked baked = CACHE.computeIfAbsent(model, ZombieSwordSweepAnimator::bake);

        if (!baked.supported()) {
            return;
        }

        AnimationDefinition definition = baked.defs().get(variant);
        if (definition == null || ageTicks < 0.0F) {
            if (baked.applied()) {
                baked.basePositions().forEach((part, pos) ->
                        part.setPos(pos.x, pos.y, pos.z));
                CACHE.put(model, new Baked(
                        baked.lookup(), baked.defs(), baked.animations(),
                        baked.basePositions(), false, true));
            }
            return;
        }

        float time = Math.min(ageTicks / 20.0F, definition.lengthInSeconds());
        long elapsedMillis = (long) (time * 1000.0F);
        KeyframeAnimation animation = baked.animations().get(variant);

        for (String bone : definition.boneAnimations().keySet()) {
            ModelPart part = baked.lookup().apply(bone);
            if (part != null) {
                part.resetPose();
            }
        }
        animation.apply(elapsedMillis, 1.0F);

        if (!baked.applied()) {
            CACHE.put(model, new Baked(
                    baked.lookup(), baked.defs(), baked.animations(),
                    baked.basePositions(), true, true));
        }
    }

    private static Baked bake(Model<?> model) {
        ModelPart root = model.root();
        Function<String, ModelPart> lookup = root.createPartLookup();

        Map<Integer, AnimationDefinition> defs = new HashMap<>();
        defs.put(0, ZombieSwordSweepAnimations.SWEEP_HORIZONTAL);
        defs.put(1, ZombieSwordSweepAnimations.SWEEP_BACKHAND);
        defs.put(2, ZombieSwordSweepAnimations.SWEEP_DIAGONAL);

        for (AnimationDefinition def : defs.values()) {
            for (String bone : def.boneAnimations().keySet()) {
                if (lookup.apply(bone) == null) {
                    return new Baked(lookup, defs, Map.of(), Map.of(), false, false);
                }
            }
        }

        Map<Integer, KeyframeAnimation> animations = new HashMap<>();
        for (Map.Entry<Integer, AnimationDefinition> e : defs.entrySet()) {
            animations.put(e.getKey(), e.getValue().bake(root));
        }

        Map<ModelPart, Vector3f> bases = new HashMap<>();
        for (AnimationDefinition def : defs.values()) {
            for (String bone : def.boneAnimations().keySet()) {
                ModelPart part = lookup.apply(bone);
                if (part != null && !bases.containsKey(part)) {
                    bases.put(part, new Vector3f(part.x, part.y, part.z));
                }
            }
        }
        return new Baked(lookup, defs, animations, bases, false, true);
    }
}
