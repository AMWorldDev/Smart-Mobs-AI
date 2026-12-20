package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

public class CatThunderFleeGoal extends Goal {

    private final Cat cat;
    private final double speed;
    private BlockPos targetBed;

    private static final int CHECK_COOLDOWN = 10;
    private static final int REPATH_COOLDOWN = 10;
    private long nextCheckTime = -1L;
    private int repathTimer;
    private long targetBedExpiresAt;

    private static final int STUCK_TICKS = 120;
    private BlockPos lastTravelPos;
    private int stuckTicks;

    public CatThunderFleeGoal(Cat cat, double speed) {
        this.cat = cat;
        this.speed = speed;
        this.nextCheckTime = -1L;

        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_THUNDER_FLEE)) {
            return false;
        }

        if (this.cat.isOrderedToSit()) {
            return false;
        }

        if (!this.cat.level().isThundering()) {
            return false;
        }

        if (!this.cat.isTame()) {
            return false;
        }

        if (this.targetBed != null
                && (this.cat.level().getGameTime() >= this.targetBedExpiresAt
                || !isBedStillValid(this.targetBed)
                || !isBedInSearchRange(this.targetBed))) {
            this.targetBed = null;
        }

        if (this.targetBed != null && !isNearTargetBed()) {
            return true;
        }

        long now = this.cat.level().getGameTime();
        if (this.nextCheckTime < 0L) {
            this.nextCheckTime = now + CHECK_COOLDOWN;
            return false;
        }
        if (now < this.nextCheckTime) {
            return false;
        }
        this.nextCheckTime = now + CHECK_COOLDOWN;

        this.targetBed = findNearbyBed();
        this.targetBedExpiresAt = this.cat.level().getGameTime() + CHECK_COOLDOWN;

        return this.targetBed != null && !isNearTargetBed();
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_THUNDER_FLEE)) {
            return false;
        }

        if (this.cat.isOrderedToSit()) {
            stop();
            return false;
        }

        if (!this.cat.level().isThundering()) {
            stop();
            return false;
        }

        if (!this.cat.isTame()) {
            stop();
            return false;
        }

        if (this.targetBed == null) {
            return false;
        }

        if (!isBedStillValid(this.targetBed)) {
            return false;
        }

        double distance = this.cat.distanceToSqr(
                this.targetBed.getX() + 0.5,
                this.targetBed.getY(),
                this.targetBed.getZ() + 0.5
        );

        if (distance <= 6.25) {
            return false;
        }

        BlockPos pos = this.cat.blockPosition();
        if (this.lastTravelPos == null || !pos.equals(this.lastTravelPos)) {
            this.lastTravelPos = pos;
            this.stuckTicks = 0;
            return true;
        }
        return ++this.stuckTicks <= STUCK_TICKS;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.cat, com.smartanimals.mechanics.Mechanic.CAT_THUNDER_FLEE);
        this.repathTimer = 0;
        this.lastTravelPos = this.cat.blockPosition();
        this.stuckTicks = 0;
        moveToBed();
    }

    @Override
    public void tick() {

        if (this.cat.isOrderedToSit()) {
            stop();
            return;
        }

        if (!this.cat.level().isThundering()) {
            stop();
            return;
        }

        if (this.repathTimer > 0) {
            this.repathTimer--;
        }

        if (this.repathTimer == 0 && this.cat.getNavigation().isDone()) {
            moveToBed();
        }
    }

    @Override
    public void stop() {
        this.nextCheckTime = 0L;
        this.lastTravelPos = null;
        this.stuckTicks = 0;
        this.cat.getNavigation().stop();
    }

    private boolean isNearTargetBed() {
        return this.targetBed != null && this.cat.distanceToSqr(
                this.targetBed.getX() + 0.5,
                this.targetBed.getY(),
                this.targetBed.getZ() + 0.5
        ) <= 6.25;
    }

    private boolean isBedStillValid(BlockPos pos) {
        return this.cat.level().isLoaded(pos)
                && this.cat.level().getBlockState(pos).getBlock() instanceof BedBlock;
    }

    private boolean isBedInSearchRange(BlockPos pos) {
        BlockPos catPos = this.cat.blockPosition();
        return Math.abs(pos.getX() - catPos.getX()) <= 12
                && Math.abs(pos.getY() - catPos.getY()) <= 4
                && Math.abs(pos.getZ() - catPos.getZ()) <= 12;
    }

    private void moveToBed() {

        if (this.targetBed == null) {
            return;
        }

        double x = this.targetBed.getX() + 1.5;
        double y = this.targetBed.getY();
        double z = this.targetBed.getZ() + 0.5;

        this.cat.getNavigation().moveTo(
                x,
                y,
                z,
                this.speed
        );
        this.repathTimer = REPATH_COOLDOWN;
    }

    private BlockPos findNearbyBed() {

        BlockPos catPos = this.cat.blockPosition();
        var level = this.cat.level();

        for (BlockPos pos : BlockPos.betweenClosed(
                catPos.offset(-12, -4, -12),
                catPos.offset(12, 4, 12)
        )) {

            if (!level.isLoaded(pos)) {
                continue;
            }

            BlockState state = level.getBlockState(pos);

            if (state.getBlock() instanceof BedBlock) {
                return pos.immutable();
            }
        }

        return null;
    }
}

