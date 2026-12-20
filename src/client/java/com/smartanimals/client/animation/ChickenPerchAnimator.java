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

public final class ChickenPerchAnimator {

    private ChickenPerchAnimator() {
    }

    private record Baked(
            Function<String, ModelPart> lookup,
            AnimationDefinition sittingDef,
            KeyframeAnimation sitting,
            AnimationDefinition fenceDef,
            KeyframeAnimation fence,
            Map<ModelPart, Vector3f> basePositions,
            boolean applied,
            boolean supported) {
    }

    private static final Map<Model<?>, Baked> CACHE = new WeakHashMap<>();

    public static void apply(Model<?> model, boolean perching, float ageSeconds) {
        Baked baked = CACHE.computeIfAbsent(model, ChickenPerchAnimator::bake);

        if (!baked.supported()) {
            return;
        }

        if (!perching) {
            if (baked.applied()) {
                baked.basePositions().forEach((part, pos) ->
                        part.setPos(pos.x, pos.y, pos.z));
                CACHE.put(model, new Baked(
                        baked.lookup(), baked.sittingDef(), baked.sitting(),
                        baked.fenceDef(), baked.fence(), baked.basePositions(),
                        false, true));
            }
            return;
        }

        float sittingLength = baked.sittingDef().lengthInSeconds();
        AnimationDefinition definition;
        KeyframeAnimation animation;
        long elapsedMillis;
        if (ageSeconds < sittingLength) {
            definition = baked.sittingDef();
            animation = baked.sitting();
            elapsedMillis = (long) (ageSeconds * 1000.0F);
        } else {
            definition = baked.fenceDef();
            animation = baked.fence();
            elapsedMillis = (long) ((ageSeconds - sittingLength) * 1000.0F);
        }

        for (String bone : definition.boneAnimations().keySet()) {
            ModelPart part = baked.lookup().apply(bone);
            if (part != null) {
                part.resetPose();
            }
        }
        animation.apply(elapsedMillis, 1.0F);

        if (!baked.applied()) {
            CACHE.put(model, new Baked(
                    baked.lookup(), baked.sittingDef(), baked.sitting(),
                    baked.fenceDef(), baked.fence(), baked.basePositions(),
                    true, true));
        }
    }

    private static Baked bake(Model<?> model) {
        ModelPart root = model.root();
        Function<String, ModelPart> lookup = root.createPartLookup();

        AnimationDefinition sittingDef = ChickenPerchAnimations.SITTING;
        AnimationDefinition fenceDef = ChickenPerchAnimations.FENCE;

        for (String bone : sittingDef.boneAnimations().keySet()) {
            if (lookup.apply(bone) == null) {
                return new Baked(lookup, sittingDef, null, fenceDef, null,
                        Map.of(), false, false);
            }
        }
        for (String bone : fenceDef.boneAnimations().keySet()) {
            if (lookup.apply(bone) == null) {
                return new Baked(lookup, sittingDef, null, fenceDef, null,
                        Map.of(), false, false);
            }
        }

        KeyframeAnimation sitting = sittingDef.bake(root);
        KeyframeAnimation fence = fenceDef.bake(root);

        Map<ModelPart, Vector3f> bases = new HashMap<>();
        Map<String, AnimationDefinition> defs = Map.of(
                "sitting", sittingDef, "fence", fenceDef);
        for (AnimationDefinition def : defs.values()) {
            for (String bone : def.boneAnimations().keySet()) {
                ModelPart part = lookup.apply(bone);
                if (part != null && !bases.containsKey(part)) {
                    bases.put(part, new Vector3f(part.x, part.y, part.z));
                }
            }
        }
        return new Baked(lookup, sittingDef, sitting, fenceDef, fence, bases, false, true);
    }
}
