package com.smartanimals.mixin;

import com.smartanimals.ai.SilverfishGnawGoal;
import com.smartanimals.ai.SilverfishSwarmAlert;

import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.Silverfish;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Silverfish.class)
public class SilverfishSwarmMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$detectSwarmTarget(CallbackInfo ci) {
        SilverfishSwarmAlert.onSilverfishTick((Silverfish) (Object) this);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void smartAnimals$registerGnawGoal(CallbackInfo ci) {
        GoalSelector goalSelector =
                ((GoalSelectorAccessor) (Object) this).smartAnimals$getGoalSelector();
        goalSelector.addGoal(3, new SilverfishGnawGoal((Silverfish) (Object) this));
    }
}
