package com.smartanimals.client.animation;

import com.smartanimals.entity.PiglinBarterAnimationState;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

public final class PiglinBarterAnimator {

    private PiglinBarterAnimator() {
    }

    private record Baked(
            Function<String, ModelPart> lookup,
            Map<AnimationDefinition, KeyframeAnimation> animations,
            boolean supported) {
    }

    private static final Map<Model<?>, Baked> CACHE = new WeakHashMap<>();

    public static void apply(Model<?> model, int phase, float barterAge) {
        AnimationDefinition definition = switch (phase) {
            case PiglinBarterAnimationState.OPENING -> PiglinBarterAnimations.GUI_START;
            case PiglinBarterAnimationState.IDLE -> PiglinBarterAnimations.GUI_IDLE;
            case PiglinBarterAnimationState.BUYING -> PiglinBarterAnimations.GUI_BUY;
            case PiglinBarterAnimationState.CLOSING -> PiglinBarterAnimations.GUI_END;
            default -> null;
        };
        if (definition == null) {
            return;
        }

        Baked baked = CACHE.computeIfAbsent(model, PiglinBarterAnimator::bake);
        if (!baked.supported()) {
            return;
        }

        KeyframeAnimation animation = baked.animations().get(definition);
        if (animation == null) {
            return;
        }

        float seconds = barterAge / 20.0F;
        long lengthMillis = (long) (definition.lengthInSeconds() * 1000.0F);
        long elapsedMillis = (long) (seconds * 1000.0F);
        if (definition.looping()) {
            elapsedMillis = Math.floorMod(elapsedMillis, lengthMillis);
        } else {
            elapsedMillis = Math.min(elapsedMillis, lengthMillis);
        }

        for (String bone : definition.boneAnimations().keySet()) {
            ModelPart part = baked.lookup().apply(bone);
            if (part != null) {
                part.setRotation(0.0F, 0.0F, 0.0F);
            }
        }
        animation.apply(elapsedMillis, 1.0F);
    }

    private static Baked bake(Model<?> model) {
        ModelPart root = model.root();
        Function<String, ModelPart> lookup = root.createPartLookup();

        Map<AnimationDefinition, KeyframeAnimation> animations = new HashMap<>();
        for (AnimationDefinition def : new AnimationDefinition[]{
                PiglinBarterAnimations.GUI_START,
                PiglinBarterAnimations.GUI_IDLE,
                PiglinBarterAnimations.GUI_BUY,
                PiglinBarterAnimations.GUI_END}) {
            for (String bone : def.boneAnimations().keySet()) {
                if (lookup.apply(bone) == null) {
                    return new Baked(lookup, Map.of(), false);
                }
            }
            animations.put(def, def.bake(root));
        }

        return new Baked(lookup, animations, true);
    }
}
