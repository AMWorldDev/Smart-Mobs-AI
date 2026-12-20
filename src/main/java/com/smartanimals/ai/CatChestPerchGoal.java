package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.EnumSet;

public class CatChestPerchGoal extends Goal {

    private final Cat cat;
    private final double speed;
    private final NavigationRepath<BlockPos> repath = new NavigationRepath<>();

    private BlockPos chestTarget;

    private int perchTime;
    private long nextCheckTime = -1L;
    private int approachTime;
    private boolean sceneActive;

    private static final int CHECK_INTERVAL = 600;
    private static final int CHANCE = 100;

    private static final int PERCH_TIME = 1200;

    private static final int MAX_APPROACH_TIME = 400;

    private static final int SEARCH_RADIUS = 8;

    public CatChestPerchGoal(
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
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_CHEST_PERCH)) {
            return false;
        }
        if (!this.cat.isTame()) {
            return false;
        }
        if (this.cat.isOrderedToSit()
                || this.cat.isLeashed()
                || CatManualSleep.isRequested(this.cat)) {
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

        if (this.cat.getRandom().nextInt(CHANCE) != 0) {
            return false;
        }

        if (!this.cat.getNavigation().isDone()) {
            return false;
        }

        this.chestTarget = findChest();

        return this.chestTarget != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_CHEST_PERCH)) {
            return false;
        }

        if (this.chestTarget == null) {
            return false;
        }

        if (!this.cat.isAlive()) {
            return false;
        }
        if (!this.cat.isTame()) {
            return false;
        }
        if (this.cat.isOrderedToSit() || CatManualSleep.isRequested(this.cat)) {
            return false;
        }

        if (this.cat.hurtTime > 0 || this.cat.isLeashed()) {
            return false;
        }

        return this.perchTime > 0;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.cat, com.smartanimals.mechanics.Mechanic.CAT_CHEST_PERCH);

        this.perchTime = PERCH_TIME;
        this.approachTime = MAX_APPROACH_TIME;
        this.sceneActive = false;
        this.repath.reset();

        moveToChest();
    }

    @Override
    public void tick() {

        if (this.chestTarget == null) {
            return;
        }

        BlockPos perchPos =
                this.chestTarget.above();

        double distance =
                this.cat.distanceToSqr(
                        perchPos.getX() + 0.5D,
                        perchPos.getY(),
                        perchPos.getZ() + 0.5D
                );

        if (distance > 1.5D) {
            if (--this.approachTime <= 0) {
                this.chestTarget = null;
                return;
            }

            if (this.cat.getNavigation().isDone()) {
                moveToChest();
            }

            return;
        }

        this.cat.getNavigation().stop();
        this.repath.reset();

        if (!this.sceneActive) {
            com.smartanimals.network.CatSleepSyncS2C.sendToTracking(this.cat, true);
            this.sceneActive = true;
        }

        this.cat.setPos(
                perchPos.getX() + 0.5D,
                perchPos.getY(),
                perchPos.getZ() + 0.5D
        );

        this.perchTime--;
    }

    @Override
    public void stop() {

        this.chestTarget = null;
        this.perchTime = 0;
        this.approachTime = 0;

        if (this.sceneActive) {
            com.smartanimals.network.CatSleepSyncS2C.sendToTracking(this.cat, false);
            this.sceneActive = false;
        }

        this.cat.getNavigation().stop();
    }

    private void moveToChest() {

        if (this.chestTarget == null) {
            return;
        }

        BlockPos perchPos =
                this.chestTarget.above();

        if (!this.repath.shouldRepath(
                perchPos, this.cat.level().getGameTime(), this.cat.getNavigation())) {
            return;
        }

        this.cat.getNavigation().moveTo(
                perchPos.getX() + 0.5D,
                perchPos.getY(),
                perchPos.getZ() + 0.5D,
                this.speed
        );
    }

    private BlockPos findChest() {

        BlockPos catPos =
                this.cat.blockPosition();
        Level level = this.cat.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        double catX = this.cat.getX();
        double catY = this.cat.getY();
        double catZ = this.cat.getZ();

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

                    if (x * x + z * z
                            > SEARCH_RADIUS * SEARCH_RADIUS) {
                        continue;
                    }

                    pos.set(catPos.getX() + x, catPos.getY() + y, catPos.getZ() + z);

                    if (!level.isLoaded(pos)) {
                        continue;
                    }

                    if (!level.getBlockState(pos).is(Blocks.CHEST)) {
                        continue;
                    }

                    if (!level.getBlockState(pos.setY(pos.getY() + 1)).isAir()) {
                        continue;
                    }

                    if (!level.getBlockState(pos.setY(pos.getY() + 1)).isAir()) {
                        continue;
                    }

                    int perchY = pos.getY() - 1;
                    pos.setY(pos.getY() - 2);
                    double dx = catX - (pos.getX() + 0.5D);
                    double dy = catY - perchY;
                    double dz = catZ - (pos.getZ() + 0.5D);
                    double distance = dx * dx + dy * dy + dz * dz;

                    if (distance < closestDistance) {

                        closestDistance = distance;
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

