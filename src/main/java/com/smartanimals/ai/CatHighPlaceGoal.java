package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;
import java.util.Random;

public class CatHighPlaceGoal extends Goal {

    private final Cat cat;
    private final double speed;

    private BlockPos target;

    private long nextCheckTime = -1L;

    private int sitTime;

    private static final int STUCK_TICKS = 120;
    private BlockPos lastTravelPos;
    private int stuckTicks;

    private static final Random RANDOM = new Random();

    private static final int CHECK_INTERVAL = 4800;

    private static final int CHANCE = 4;

    private static final int MIN_HEIGHT = 1;
    private static final int MAX_HEIGHT = 3;

    private static final int MIN_SIT_TIME = 1200;
    private static final int MAX_SIT_TIME = 3600;

    private static final int SEARCH_RADIUS = 8;

    public CatHighPlaceGoal(
            Cat cat,
            double speed) {

        this.cat = cat;
        this.speed = speed;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_HIGH_PLACE)) {
            return false;
        }

        long now = this.cat.level().getGameTime();
        if (this.nextCheckTime < 0L) {
            this.nextCheckTime = now + CHECK_INTERVAL;
            return false;
        }
        if (now < this.nextCheckTime) {
            return false;
        }
        this.nextCheckTime = now + CHECK_INTERVAL;

        int roll = RANDOM.nextInt(100);
        if (roll >= CHANCE) {
            return false;
        }

        if (!this.cat.isTame()) {
            return false;
        }

        if (!this.cat.getNavigation().isDone()) {
            return false;
        }

        this.target = findHighPlace();

        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_HIGH_PLACE)) {
            return false;
        }

        if (!this.cat.isAlive()) {
            return false;
        }

        if (this.target == null) {
            return false;
        }

        if (!this.cat.getNavigation().isDone()) {
            return makeTravelProgress();
        }

        return this.sitTime > 0 && hasArrived();
    }

    private boolean hasArrived() {
        return this.cat.distanceToSqr(
                this.target.getX() + 0.5D,
                this.target.getY() + 1.0D,
                this.target.getZ() + 0.5D
        ) <= 4.0D;
    }

    private boolean makeTravelProgress() {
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
        com.smartanimals.mechanics.Mechanics.witness(this.cat, com.smartanimals.mechanics.Mechanic.CAT_HIGH_PLACE);

        this.sitTime =
                MIN_SIT_TIME
                        + RANDOM.nextInt(
                        MAX_SIT_TIME
                                - MIN_SIT_TIME
                                + 1
                );

        this.lastTravelPos = this.cat.blockPosition();
        this.stuckTicks = 0;

        moveToTarget();
    }

    @Override
    public void tick() {

        if (!this.cat.getNavigation().isDone()) {
            return;
        }

        this.cat.getNavigation().stop();

        if (this.target != null && !hasArrived()) {
            this.target = null;
            return;
        }

        if (this.sitTime > 0) {
            this.sitTime--;
        }
    }

    @Override
    public void stop() {

        this.target = null;
        this.sitTime = 0;
        this.lastTravelPos = null;
        this.stuckTicks = 0;
    }

    private BlockPos findHighPlace() {

        BlockPos catPos =
                this.cat.blockPosition();
        Level level = this.cat.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        boolean found = false;

        double bestDistance =
                Double.MAX_VALUE;

        for (int x = -SEARCH_RADIUS;
             x <= SEARCH_RADIUS;
             x++) {

            for (int y = MIN_HEIGHT;
                 y <= MAX_HEIGHT;
                 y++) {

                for (int z = -SEARCH_RADIUS;
                     z <= SEARCH_RADIUS;
                     z++) {

                    if (x * x + z * z
                            > SEARCH_RADIUS
                            * SEARCH_RADIUS) {

                        continue;
                    }

                    pos.set(catPos.getX() + x, catPos.getY() + y, catPos.getZ() + z);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }

                    if (!isValidHighPlace(level, pos)) {
                        continue;
                    }

                    double distance =
                            this.cat.distanceToSqr(
                                    pos.getX() + 0.5D,
                                    pos.getY() + 1.0D,
                                    pos.getZ() + 0.5D
                            );

                    if (distance < bestDistance) {

                        bestDistance =
                                distance;
                        bestX = pos.getX();
                        bestY = pos.getY();
                        bestZ = pos.getZ();
                        found = true;
                    }
                }
            }
        }

        return found ? new BlockPos(bestX, bestY, bestZ) : null;
    }

    private boolean isValidHighPlace(Level level, BlockPos.MutableBlockPos pos) {

        BlockState state = level.getBlockState(pos);

        if (state.isAir()) {

            return false;
        }

        if (!level.getBlockState(pos.setY(pos.getY() + 1)).isAir()) {

            return false;
        }

        if (!level.getBlockState(pos.setY(pos.getY() + 1)).isAir()) {

            return false;
        }

        pos.setY(pos.getY() - 2);
        if (state.is(Blocks.WATER)) {

            return false;
        }

        if (state.is(Blocks.LAVA)) {

            return false;
        }

        return true;
    }

    private void moveToTarget() {

        if (this.target == null) {
            return;
        }

        this.cat.getNavigation().moveTo(
                this.target.getX() + 0.5D,
                this.target.getY() + 1.0D,
                this.target.getZ() + 0.5D,
                this.speed
        );
    }
}

