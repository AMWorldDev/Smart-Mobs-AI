package com.smartanimals.mixin;

import com.smartanimals.ai.BeeScoutData;
import com.smartanimals.ai.BeeScoutMovementGoal;
import com.smartanimals.ai.BeeScoutSystem;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bee.class)
public abstract class BeeScoutMixin implements BeeScoutData {
    @Unique
    private int smartAnimals$role;
    @Unique
    private String smartAnimals$colonyDimension = "";
    @Unique
    private long smartAnimals$hivePos;
    @Unique
    private int smartAnimals$scoutPhase;
    @Unique
    private long smartAnimals$scoutTarget;
    @Unique
    private double smartAnimals$scoutScore;
    @Unique
    private long smartAnimals$scoutDeadline;

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void smartAnimals$registerMovementGoal(CallbackInfo ci) {
        Bee bee = (Bee) (Object) this;
        GoalSelector selector =
                ((GoalSelectorAccessor) (Object) this).smartAnimals$getGoalSelector();
        selector.addGoal(3, new BeeScoutMovementGoal(bee));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$observeColony(CallbackInfo ci) {
        Bee bee = (Bee) (Object) this;
        if (bee.tickCount % 100 == 0) {
            BeeScoutSystem.observeBee(bee);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$saveScoutData(ValueOutput output, CallbackInfo ci) {
        if (smartAnimals$role != 0) {
            output.putInt("SmartAnimalsBeeRole", smartAnimals$role);
            output.putString("SmartAnimalsBeeColonyDimension", smartAnimals$colonyDimension);
            output.putLong("SmartAnimalsBeeHive", smartAnimals$hivePos);
            output.putInt("SmartAnimalsBeeScoutPhase", smartAnimals$scoutPhase);
            output.putLong("SmartAnimalsBeeScoutTarget", smartAnimals$scoutTarget);
            output.putDouble("SmartAnimalsBeeScoutScore", smartAnimals$scoutScore);
            output.putLong("SmartAnimalsBeeScoutDeadline", smartAnimals$scoutDeadline);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$loadScoutData(ValueInput input, CallbackInfo ci) {
        smartAnimals$role = input.getIntOr("SmartAnimalsBeeRole", 0);
        smartAnimals$colonyDimension =
                input.getStringOr("SmartAnimalsBeeColonyDimension", "");
        smartAnimals$hivePos = input.getLongOr("SmartAnimalsBeeHive", 0L);
        smartAnimals$scoutPhase = input.getIntOr("SmartAnimalsBeeScoutPhase", 0);
        smartAnimals$scoutTarget = input.getLongOr("SmartAnimalsBeeScoutTarget", 0L);
        smartAnimals$scoutScore = input.getDoubleOr("SmartAnimalsBeeScoutScore", 0.0D);
        smartAnimals$scoutDeadline = input.getLongOr("SmartAnimalsBeeScoutDeadline", 0L);
    }

    @Override
    public int smartAnimals$getRole() {
        return smartAnimals$role;
    }

    @Override
    public String smartAnimals$getColonyDimension() {
        return smartAnimals$colonyDimension;
    }

    @Override
    public long smartAnimals$getHivePos() {
        return smartAnimals$hivePos;
    }

    @Override
    public int smartAnimals$getScoutPhase() {
        return smartAnimals$scoutPhase;
    }

    @Override
    public long smartAnimals$getScoutTarget() {
        return smartAnimals$scoutTarget;
    }

    @Override
    public double smartAnimals$getScoutScore() {
        return smartAnimals$scoutScore;
    }

    @Override
    public long smartAnimals$getScoutDeadline() {
        return smartAnimals$scoutDeadline;
    }

    @Override
    public void smartAnimals$setColony(int role, String dimension, long hivePos) {
        smartAnimals$role = role;
        smartAnimals$colonyDimension = dimension;
        smartAnimals$hivePos = hivePos;
        smartAnimals$scoutPhase = 0;
        smartAnimals$scoutTarget = 0L;
        smartAnimals$scoutScore = 0.0D;
        smartAnimals$scoutDeadline = 0L;
    }

    @Override
    public void smartAnimals$setScoutTrip(int phase, BlockPos target, double score, long deadline) {
        smartAnimals$scoutPhase = phase;
        smartAnimals$scoutTarget = target.asLong();
        smartAnimals$scoutScore = score;
        smartAnimals$scoutDeadline = deadline;
    }

    @Override
    public void smartAnimals$setScoutPhase(int phase) {
        smartAnimals$scoutPhase = phase;
        if (phase == 0) {
            smartAnimals$scoutTarget = 0L;
            smartAnimals$scoutScore = 0.0D;
            smartAnimals$scoutDeadline = 0L;
        }
    }
}
