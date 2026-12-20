package com.smartanimals.mixin;

import com.smartanimals.effect.ModEffects;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RemoveStatusEffectsConsumeEffect.class)
public class RemoveStatusEffectsConsumeEffectMixin {

    @Redirect(
            method = "apply",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;removeEffect(Lnet/minecraft/core/Holder;)Z"
            )
    )
    private boolean smartAnimals$keepPiglinCurseWhenDrinkingMilk(
            LivingEntity entity,
            Holder<MobEffect> effect,
            Level level,
            ItemStack stack,
            LivingEntity user
    ) {
        if (stack.is(Items.MILK_BUCKET) && effect.equals(ModEffects.PIGLIN_CURSE)) {
            return false;
        }

        return entity.removeEffect(effect);
    }
}
