package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.EnumSet;

public class CatFurnaceSleepGoal extends Goal {

    private final Cat cat;
    private final double speed;
    private final NavigationRepath<BlockPos> repath = new NavigationRepath<>();

    private BlockPos furnacePos;

    private int sleepTime;

    private boolean checkedThisNight = false;
    private boolean bannedThisNight = false;
    private boolean wasBright = true;

    private static final int SEARCH_RADIUS = 6;

    private static final int MIN_SLEEP_TIME = 1200;
    private static final int MAX_SLEEP_TIME = 3600;

    private static final int STUCK_TICKS = 120;
    private BlockPos lastTravelPos;
    private int stuckTicks;

    public CatFurnaceSleepGoal(
            Cat cat,
            double speed) {

        this.cat = cat;
        this.speed = speed;

        this.setFlags(
                EnumSet.of(
                        Flag.MOVE,
                        Flag.LOOK
                )
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_FURNACE_SLEEP)) {
            return false;
        }

        boolean bright = cat.level().isBrightOutside();

        if (bright) {
            wasBright = true;
            return false;
        }

        if (wasBright) {
            wasBright = false;
            checkedThisNight = false;
            bannedThisNight = cat.getRandom().nextInt(100) < 5;
        }

        if (bannedThisNight) {
            return false;
        }

        if (checkedThisNight) {
            return false;
        }

        checkedThisNight = true;

        if (cat.getRandom().nextInt(100) >= 10) {
            return false;
        }

        if (cat.isLying()) {
            return false;
        }

        furnacePos = findNearestFurnace();

        return furnacePos != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_FURNACE_SLEEP)) {
            return false;
        }

        if (!cat.isAlive()) {
            return false;
        }

        if (cat.level().isBrightOutside()) {
            return false;
        }

        if (this.furnacePos == null) {
            return false;
        }

        if (cat.distanceToSqr(
                furnacePos.getX() + 0.5D,
                furnacePos.getY() + 1.0D,
                furnacePos.getZ() + 0.5D
        ) <= 2.5D) {
            return true;
        }

        return makeTravelProgress();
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
        com.smartanimals.mechanics.Mechanics.witness(this.cat, com.smartanimals.mechanics.Mechanic.CAT_FURNACE_SLEEP);

        this.repath.reset();
        this.lastTravelPos = this.cat.blockPosition();
        this.stuckTicks = 0;

        sleepTime =
                MIN_SLEEP_TIME
                        + cat.getRandom().nextInt(
                        MAX_SLEEP_TIME
                                - MIN_SLEEP_TIME
                );

        moveToFurnace();
    }

    @Override
    public void tick() {

        if (furnacePos == null) {
            return;
        }

        double distance =
                cat.distanceToSqr(
                        furnacePos.getX() + 0.5D,
                        furnacePos.getY() + 1.0D,
                        furnacePos.getZ() + 0.5D
                );

        if (distance <= 2.5D) {

            cat.getNavigation().stop();

            cat.setLying(true);

            sleepTime--;

            if (sleepTime <= 0) {
                stop();
            }

            return;
        }

        if (cat.getNavigation().isDone()) {
            moveToFurnace();
        }
    }

    @Override
    public void stop() {

        cat.setLying(false);

        cat.getNavigation().stop();

        this.repath.reset();
        furnacePos = null;
        this.lastTravelPos = null;
        this.stuckTicks = 0;
    }

    private void moveToFurnace() {

        if (furnacePos == null) {
            return;
        }

        if (!this.repath.shouldRepath(
                this.furnacePos, this.cat.level().getGameTime(), this.cat.getNavigation())) {
            return;
        }

        cat.getNavigation().moveTo(
                furnacePos.getX() + 0.5D,
                furnacePos.getY() + 1.0D,
                furnacePos.getZ() + 0.5D,
                speed
        );
    }

    private BlockPos findNearestFurnace() {

        BlockPos catPos =
                cat.blockPosition();
        Level level = cat.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        double catX = cat.getX();
        double catY = cat.getY();
        double catZ = cat.getZ();

        int closestX = 0;
        int closestY = 0;
        int closestZ = 0;
        boolean found = false;
        double closestDistance =
                Double.MAX_VALUE;

        for (int x = -SEARCH_RADIUS;
             x <= SEARCH_RADIUS;
             x++) {

            for (int y = -2;
                 y <= 2;
                 y++) {

                for (int z = -SEARCH_RADIUS;
                     z <= SEARCH_RADIUS;
                     z++) {

                    pos.set(catPos.getX() + x, catPos.getY() + y, catPos.getZ() + z);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    var state = level.getBlockState(pos);
                    if (!state.is(Blocks.FURNACE)
                            && !state.is(Blocks.BLAST_FURNACE)
                            && !state.is(Blocks.SMOKER)) {
                        continue;
                    }

                    double dx = catX - (pos.getX() + 0.5D);
                    double dy = catY - (pos.getY() + 1.0D);
                    double dz = catZ - (pos.getZ() + 0.5D);
                    double distance = dx * dx + dy * dy + dz * dz;

                    if (distance <
                            closestDistance) {

                        closestDistance =
                                distance;

                        closestX = pos.getX();
                        closestY = pos.getY();
                        closestZ = pos.getZ();
                        found = true;
                    }
                }
            }
        }

        return found ? new BlockPos(closestX, closestY, closestZ) : null;
    }
}

