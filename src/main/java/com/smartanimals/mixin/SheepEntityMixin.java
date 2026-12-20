package com.smartanimals.mixin;

import com.smartanimals.ai.SheepNightGroupGoal;
import com.smartanimals.ai.SheepPanicGoal;
import com.smartanimals.ai.SheepStormShelterGoal;

import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.sheep.Sheep;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Sheep.class)
public class SheepEntityMixin {

    @Inject(
            method = "registerGoals",
            at = @At("TAIL")
    )
    private void smartAnimals$registerGoals(
            CallbackInfo ci) {

        Sheep sheep =
                (Sheep) (Object) this;

        GoalSelector goalSelector =
                ((GoalSelectorAccessor) (Object) this).smartAnimals$getGoalSelector();

        goalSelector.addGoal(
                0,
                new SheepPanicGoal(
                        sheep
                )
        );

        goalSelector.addGoal(
                3,
                new SheepStormShelterGoal(
                        sheep,
                        1.0D
                )
        );

        goalSelector.addGoal(
                4,
                new SheepNightGroupGoal(
                        sheep,
                        1.0D
                )
        );
    }
}

