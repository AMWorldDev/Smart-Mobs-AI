package com.smartanimals.mixin;

import com.smartanimals.ai.EndermanDisarmGoal;
import com.smartanimals.ai.EndermanPillarClimbGoal;
import com.smartanimals.ai.EndermanTntGoal;
import com.smartanimals.ai.EndermanTrapEscapeGoal;
import com.smartanimals.ai.EndermanWaterBucketGoal;
import com.smartanimals.entity.EndermanBucketAnimationState;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.material.FluidState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Enderman.class)
public abstract class EndermanEntityMixin {

    private static final int BOAT_CHECK_INTERVAL = 20;
    private static final int WATER_ESCAPE_INTERVAL = 10;

    @Unique
    private final BlockPos.MutableBlockPos smartAnimals$dryLandProbe = new BlockPos.MutableBlockPos();

    @Inject(method = "customServerAiStep", at = @At("HEAD"))
    private void smartAnimals$leaveBoat(ServerLevel level, CallbackInfo ci) {
        Enderman self = (Enderman) (Object) this;

        if (self.isInWater()
                && self.tickCount % WATER_ESCAPE_INTERVAL == 0) {
            BlockPos dry = smartAnimals$findDryLand(level, self);
            if (dry != null) {
                self.teleport(dry.getX() + 0.5, dry.getY(), dry.getZ() + 0.5);
            }
        }

        if (self.isPassenger()
                && self.tickCount % BOAT_CHECK_INTERVAL == 0
                && self.getVehicle() instanceof AbstractBoat) {
            self.stopRiding();
        }
    }

    @Inject(method = "customServerAiStep", at = @At("TAIL"))
    private void smartAnimals$tickBucketAnimation(ServerLevel level, CallbackInfo ci) {
        EndermanBucketAnimationState.tick((Enderman) (Object) this);
    }

    @Unique
    private BlockPos smartAnimals$findDryLand(ServerLevel level, Enderman enderman) {
        BlockPos origin = enderman.blockPosition();
        for (int i = 0; i < 48; i++) {
            int dx = enderman.getRandom().nextInt(17) - 8;
            int dz = enderman.getRandom().nextInt(17) - 8;
            int dy = enderman.getRandom().nextInt(7) - 3;
            this.smartAnimals$dryLandProbe.set(origin).move(dx, dy, dz);
            if (smartAnimals$isDrySpot(level, this.smartAnimals$dryLandProbe)) {
                return this.smartAnimals$dryLandProbe.immutable();
            }
        }
        return null;
    }

    @Unique
    private static boolean smartAnimals$isDrySpot(ServerLevel level, BlockPos.MutableBlockPos feet) {
        int feetY = feet.getY();
        for (int dy = 0; dy <= 2; dy++) {
            feet.setY(feetY + dy);
            if (smartAnimals$isWet(level, feet) || !smartAnimals$passable(level, feet)) {
                feet.setY(feetY);
                return false;
            }
        }
        feet.setY(feetY - 1);
        boolean dry = !smartAnimals$isWet(level, feet) && !smartAnimals$passable(level, feet);
        feet.setY(feetY);
        return dry;
    }

    @Unique
    private static boolean smartAnimals$isWet(ServerLevel level, BlockPos pos) {
        FluidState fluid = level.getFluidState(pos);
        return fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA);
    }

    @Unique
    private static boolean smartAnimals$passable(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void smartAnimals$registerGoals(CallbackInfo ci) {
        Enderman self = (Enderman) (Object) this;
        GoalSelector goals = ((GoalSelectorAccessor) (Object) this).smartAnimals$getGoalSelector();

        goals.addGoal(1, new EndermanTrapEscapeGoal(self));
        goals.addGoal(2, new EndermanDisarmGoal(self));
        goals.addGoal(2, new EndermanWaterBucketGoal(self));
        goals.addGoal(2, new EndermanTntGoal(self));
        goals.addGoal(3, new EndermanPillarClimbGoal(self));
    }
}
