package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class EndermanPillarClimbGoal extends Goal {

    private static final int ACT_INTERVAL = 10;
    private static final int SEARCH_HORIZ = 3;
    private static final int SEARCH_UP = 3;
    private static final int SEARCH_DOWN = 1;
    private static final double MIN_HEIGHT_DIFF = 2.2;
    private static final double MAX_HORIZONTAL_DIST_SQ = 64.0;

    private final Enderman enderman;
    private final Level level;
    private final BlockPos.MutableBlockPos scanPos = new BlockPos.MutableBlockPos();

    private int cooldown;
    private boolean acted;
    private BlockPos takePos;

    public EndermanPillarClimbGoal(Enderman enderman) {
        this.enderman = enderman;
        this.level = enderman.level();
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (this.level.isClientSide() || this.enderman.isPassenger()) {
            return false;
        }
        if (!griefingEnabled()) {
            return false;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }

        LivingEntity target = this.enderman.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (target.getY() - this.enderman.getY() < MIN_HEIGHT_DIFF) {
            return false;
        }
        if (horizontalDistSqr(target) > MAX_HORIZONTAL_DIST_SQ) {
            return false;
        }

        if (this.enderman.getCarriedBlock() != null) {
            return canPlaceUnderSelf();
        }

        this.takePos = findTakePos();
        return this.takePos != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.acted;
    }

    @Override
    public void start() {
        this.acted = false;
    }

    @Override
    public void stop() {
        this.takePos = null;
        this.cooldown = ACT_INTERVAL;
    }

    @Override
    public void tick() {
        if (this.acted) {
            return;
        }
        this.acted = true;

        if (this.enderman.getCarriedBlock() != null) {
            tryPlaceUnderSelf();
        } else if (this.takePos != null) {
            tryTake();
        }
    }

    private boolean griefingEnabled() {
        return this.level instanceof ServerLevel serverLevel
                && serverLevel.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    private double horizontalDistSqr(LivingEntity t) {
        double dx = t.getX() - this.enderman.getX();
        double dz = t.getZ() - this.enderman.getZ();
        return dx * dx + dz * dz;
    }

    private boolean canPlaceUnderSelf() {
        BlockPos feet = this.enderman.blockPosition();
        if (!this.level.getBlockState(feet).isAir()) {
            return false;
        }
        AABB shifted = this.enderman.getBoundingBox().move(0.0, 1.0, 0.0);
        return this.level.noBlockCollision(this.enderman, shifted);
    }

    private void tryPlaceUnderSelf() {
        BlockState carried = this.enderman.getCarriedBlock();
        if (carried == null || !canPlaceUnderSelf()) {
            return;
        }
        BlockPos feet = this.enderman.blockPosition();
        carried = Block.updateFromNeighbourShapes(carried, this.level, feet);
        if (!carried.canSurvive(this.level, feet)) {
            return;
        }
        this.level.setBlockAndUpdate(feet, carried);
        this.enderman.setCarriedBlock(null);
    }

    private BlockPos findTakePos() {
        List<BlockPos> candidates = new ArrayList<>();
        BlockPos origin = this.enderman.blockPosition();
        for (int dx = -SEARCH_HORIZ; dx <= SEARCH_HORIZ; dx++) {
            for (int dy = -SEARCH_DOWN; dy <= SEARCH_UP; dy++) {
                for (int dz = -SEARCH_HORIZ; dz <= SEARCH_HORIZ; dz++) {
                    this.scanPos.set(origin).move(dx, dy, dz);
                    if (this.level.getBlockState(this.scanPos).is(BlockTags.ENDERMAN_HOLDABLE)) {
                        candidates.add(this.scanPos.immutable());
                    }
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(this.enderman.getRandom().nextInt(candidates.size()));
    }

    private void tryTake() {
        BlockState state = this.level.getBlockState(this.takePos);
        if (!state.is(BlockTags.ENDERMAN_HOLDABLE)) {
            return;
        }
        this.level.setBlock(this.takePos, Blocks.AIR.defaultBlockState(), 2);
        this.enderman.setCarriedBlock(state.getBlock().defaultBlockState());
    }
}
