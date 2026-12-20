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

public final class ChickenScareAnimator {

    private ChickenScareAnimator() {
    }

    private record Baked(
            Function<String, ModelPart> lookup,
            AnimationDefinition scareDef,
            KeyframeAnimation scare,
            Map<ModelPart, Vector3f> basePositions,
            boolean applied,
            boolean supported) {
    }

    private static final Map<Model<?>, Baked> CACHE = new WeakHashMap<>();

    public static void apply(Model<?> model, float scareAgeTicks) {
        Baked baked = CACHE.computeIfAbsent(model, ChickenScareAnimator::bake);

        if (!baked.supported()) {
            return;
        }

        if (scareAgeTicks < 0.0F) {
            if (baked.applied()) {
                baked.basePositions().forEach((part, pos) ->
                        part.setPos(pos.x, pos.y, pos.z));
                CACHE.put(model, new Baked(
                        baked.lookup(), baked.scareDef(), baked.scare(),
                        baked.basePositions(), false, true));
            }
            return;
        }

        for (String bone : baked.scareDef().boneAnimations().keySet()) {
            ModelPart part = baked.lookup().apply(bone);
            if (part != null) {
                part.resetPose();
            }
        }

        baked.scare().apply((long) (scareAgeTicks * 60.0F), 1.0F);

        if (!baked.applied()) {
            CACHE.put(model, new Baked(
                    baked.lookup(), baked.scareDef(), baked.scare(),
                    baked.basePositions(), true, true));
        }
    }

    private static Baked bake(Model<?> model) {
        ModelPart root = model.root();
        Function<String, ModelPart> lookup = root.createPartLookup();

        AnimationDefinition scareDef = ChickenScareAnimations.SCARE;

        for (String bone : scareDef.boneAnimations().keySet()) {
            if (lookup.apply(bone) == null) {
                return new Baked(lookup, scareDef, null, Map.of(), false, false);
            }
        }

        KeyframeAnimation scare = scareDef.bake(root);

        Map<ModelPart, Vector3f> bases = new HashMap<>();
        for (String bone : scareDef.boneAnimations().keySet()) {
            ModelPart part = lookup.apply(bone);
            if (part != null) {
                bases.put(part, new Vector3f(part.x, part.y, part.z));
            }
        }
        return new Baked(lookup, scareDef, scare, bases, false, true);
    }
}
