package com.smartanimals.potion;

import com.smartanimals.ai.PiglinTrust;
import com.smartanimals.effect.ModEffects;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;

public final class ModPotions {

    public static Potion GOLD_SAVE;
    public static Potion GOLD_SAVE_II;

    private ModPotions() {
    }

    public static void register() {
        GOLD_SAVE = Registry.register(
                BuiltInRegistries.POTION,
                Identifier.tryBuild("smartanimals", "gold_save"),
                new Potion(
                        "gold_save",
                        new MobEffectInstance(
                                ModEffects.GOLD_SAVE,
                                PiglinTrust.GOLD_SAVE_I_DURATION_TICKS,
                                0,
                                false,
                                true,
                                true
                        )
                )
        );

        GOLD_SAVE_II = Registry.register(
                BuiltInRegistries.POTION,
                Identifier.tryBuild("smartanimals", "gold_save_ii"),
                new Potion(
                        "gold_save_ii",
                        new MobEffectInstance(
                                ModEffects.GOLD_SAVE_II,
                                PiglinTrust.GOLD_SAVE_II_DURATION_TICKS,
                                0,
                                false,
                                true,
                                true
                        )
                )
        );
    }
}
