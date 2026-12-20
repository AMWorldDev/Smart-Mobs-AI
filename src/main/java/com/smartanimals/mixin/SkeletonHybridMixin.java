package com.smartanimals.mixin;

import com.smartanimals.ai.SkeletonHybridAxeGoal;
import com.smartanimals.ai.UndeadDoorGoal;
import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSkeleton.class)
public class SkeletonHybridMixin {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void smartAnimals$registerHybridCombat(CallbackInfo ci) {
        Object self = this;
        if (self instanceof AbstractSkeleton skeleton) {
            GoalSelector goals =
                    ((GoalSelectorAccessor) (Object) skeleton).smartAnimals$getGoalSelector();
            if (self instanceof Stray) {
                goals.removeAllGoals(
                        goal -> goal instanceof FleeSunGoal || goal instanceof RestrictSunGoal
                );
            }
            if (self instanceof Skeleton plainSkeleton
                    && plainSkeleton.getType() == EntityTypes.SKELETON) {
                goals.addGoal(3, new SkeletonHybridAxeGoal(plainSkeleton));
            }
            goals.addGoal(2, new UndeadDoorGoal(skeleton));
        }
    }

    @Inject(
            method = "finalizeSpawn(Lnet/minecraft/world/level/ServerLevelAccessor;"
                    + "Lnet/minecraft/world/DifficultyInstance;"
                    + "Lnet/minecraft/world/entity/EntitySpawnReason;"
                    + "Lnet/minecraft/world/entity/SpawnGroupData;)"
                    + "Lnet/minecraft/world/entity/SpawnGroupData;",
            at = @At("TAIL")
    )
    private void smartAnimals$rollHybridVariant(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            EntitySpawnReason spawnType,
            SpawnGroupData spawnData,
            CallbackInfoReturnable<SpawnGroupData> cir) {

        Object self = this;
        if (!(self instanceof Skeleton skeleton)
                || skeleton.getType() != EntityTypes.SKELETON
                || spawnType == EntitySpawnReason.CONVERSION
                || spawnType == EntitySpawnReason.LOAD
                || spawnType == EntitySpawnReason.DIMENSION_TRAVEL
                || difficulty.getDifficulty() == Difficulty.PEACEFUL
                || !Mechanics.enabled(Mechanic.SKELETON_HYBRID)
                || level.getRandom().nextFloat() >= 0.10F) {
            return;
        }

        ItemStack bow = skeleton.getMainHandItem();
        if (!bow.is(Items.BOW)) {
            bow = new ItemStack(Items.BOW);
        }
        skeleton.setItemSlot(EquipmentSlot.OFFHAND, bow);
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        skeleton.addTag(SkeletonHybridAxeGoal.VARIANT_TAG);
    }
}
