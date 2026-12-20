package com.smartanimals.mixin;

import com.smartanimals.ai.TrapdoorAwareness;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorTrapdoorMixin {
    @Unique
    private final BlockPos.MutableBlockPos smartAnimals$trapdoorCheckPos = new BlockPos.MutableBlockPos();

    @Inject(method = "getPathType", at = @At("RETURN"), cancellable = true)
    private void smartAnimals$avoidOpenTrapdoor(
            PathfindingContext context,
            int x,
            int y,
            int z,
            CallbackInfoReturnable<PathType> cir
    ) {
        Mob mob = ((NodeEvaluatorMobAccessor) this).smartAnimals$getMob();
        if (!TrapdoorAwareness.hasAwareness(mob)) {
            return;
        }

        if (cir.getReturnValue() == PathType.BLOCKED) {
            return;
        }

        if (TrapdoorAwareness.isOutsideDetectionRadius(mob, x, y, z)
                && TrapdoorAwareness.isOutsideDetectionRadius(mob, x, y - 1, z)) {
            return;
        }

        BlockState stateAtNode = context.getBlockState(smartAnimals$trapdoorCheckPos.set(x, y, z));
        if (TrapdoorAwareness.isOpenTrapdoor(stateAtNode)) {
            cir.setReturnValue(PathType.BLOCKED);
            return;
        }

        BlockState stateBelowNode = context.getBlockState(smartAnimals$trapdoorCheckPos.set(x, y - 1, z));
        if (TrapdoorAwareness.isOpenTrapdoor(stateBelowNode)) {
            cir.setReturnValue(PathType.BLOCKED);
        }
    }
}
