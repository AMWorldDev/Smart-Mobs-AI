package com.smartanimals.client.mixin;

import com.smartanimals.client.render.AnimalScareRenderState;
import com.smartanimals.entity.ChickenScareState;
import com.smartanimals.entity.CowScareState;
import com.smartanimals.entity.PigScareState;
import com.smartanimals.entity.SheepScareState;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class AnimalScareExtractMixin {

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractScareState(
            LivingEntity entity,
            LivingEntityRenderState state,
            float partialTick,
            CallbackInfo ci
    ) {
        AnimalScareRenderState scare = (AnimalScareRenderState) state;
        if (entity instanceof Sheep sheep) {
            scare.sa$setScareAge(SheepScareState.scareAgeTicks(sheep, partialTick));
        } else if (entity instanceof Cow cow) {
            scare.sa$setScareAge(CowScareState.scareAgeTicks(cow, partialTick));
        } else if (entity instanceof Pig pig) {
            scare.sa$setScareAge(PigScareState.scareAgeTicks(pig, partialTick));
        } else if (entity instanceof Chicken chicken) {
            scare.sa$setScareAge(ChickenScareState.scareAgeTicks(chicken, partialTick));
        }
    }
}
