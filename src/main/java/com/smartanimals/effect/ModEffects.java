package com.smartanimals.effect;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;

public final class ModEffects {

    public static Holder<MobEffect> GOLD_SAVE;
    public static Holder<MobEffect> GOLD_SAVE_II;
    public static Holder<MobEffect> PIGLIN_CURSE;

    private ModEffects() {
    }

    public static void register() {
        GOLD_SAVE = Registry.registerForHolder(
                BuiltInRegistries.MOB_EFFECT,
                Identifier.tryBuild("smartanimals", "gold_save"),
                new GoldSaveEffect()
        );
        GOLD_SAVE_II = Registry.registerForHolder(
                BuiltInRegistries.MOB_EFFECT,
                Identifier.tryBuild("smartanimals", "gold_save_ii"),
                new GoldSaveEffect()
        );
        PIGLIN_CURSE = Registry.registerForHolder(
                BuiltInRegistries.MOB_EFFECT,
                Identifier.tryBuild("smartanimals", "piglin_curse"),
                new PiglinCurseEffect()
        );
    }
}
