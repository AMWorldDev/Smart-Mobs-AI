package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

public class DogThunderCarpetGoal extends Goal {

    private final Wolf dog;
    private final double speed;

    private BlockPos carpetTarget;
    private boolean cachedNoCarpet;
    private ServerLevel cachedCarpetSearchLevel;
    private long cachedCarpetSearchOrigin = Long.MIN_VALUE;
    private long cachedCarpetSearchRevision = Long.MIN_VALUE;

    private static final int SEARCH_RADIUS = 8;

    private static final int STUCK_TICKS = 120;
    private BlockPos lastTravelPos;
    private int stuckTicks;

    public DogThunderCarpetGoal(
            Wolf dog,
            double speed) {

        this.dog = dog;
        this.speed = speed;

        this.setFlags(
                EnumSet.of(
                        Flag.MOVE
                )
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.DOG_THUNDER_CARPET)) {
            this.cachedNoCarpet = false;
            return false;
        }

        if (!this.dog.isAlive()) {
            return false;
        }

        if (!this.dog.isTame()) {
            return false;
        }

        if (!this.dog.level().isThundering()) {
            return false;
        }

        this.carpetTarget =
                findNearestCarpet();

        return this.carpetTarget != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.DOG_THUNDER_CARPET)) {
            return false;
        }

        if (!this.dog.isAlive()) {
            return false;
        }

        if (this.dog.hurtTime > 0 || this.dog.isLeashed()) {
            return false;
        }

        if (!this.dog.isTame()) {
            return false;
        }

        if (!this.dog.level().isThundering()) {
            return false;
        }

        if (this.carpetTarget == null) {
            return false;
        }

        if (this.dog.distanceToSqr(
                this.carpetTarget.getX() + 0.5D,
                this.carpetTarget.getY() + 1.0D,
                this.carpetTarget.getZ() + 0.5D
        ) <= 2.0D) {
            return true;
        }

        return makeTravelProgress();
    }

    private boolean makeTravelProgress() {
        BlockPos pos = this.dog.blockPosition();
        if (this.lastTravelPos == null || !pos.equals(this.lastTravelPos)) {
            this.lastTravelPos = pos;
            this.stuckTicks = 0;
            return true;
        }
        return ++this.stuckTicks <= STUCK_TICKS;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.dog, com.smartanimals.mechanics.Mechanic.DOG_THUNDER_CARPET);

        if (this.carpetTarget == null) {
            return;
        }

        this.lastTravelPos = this.dog.blockPosition();
        this.stuckTicks = 0;
        moveToCarpet();
    }

    @Override
    public void tick() {

        if (this.carpetTarget == null) {
            return;
        }

        if (this.dog.distanceToSqr(
                this.carpetTarget.getX() + 0.5D,
                this.carpetTarget.getY() + 1.0D,
                this.carpetTarget.getZ() + 0.5D
        ) <= 2.0D) {

            this.dog.getNavigation()
                    .stop();

            return;
        }

        if (this.dog.getNavigation().isDone()) {
            moveToCarpet();
        }
    }

    @Override
    public void stop() {

        this.carpetTarget = null;
        this.lastTravelPos = null;
        this.stuckTicks = 0;

        this.dog.getNavigation()
                .stop();
    }

    private void moveToCarpet() {

        if (this.carpetTarget == null) {
            return;
        }

        this.dog.getNavigation().moveTo(
                this.carpetTarget.getX() + 0.5D,
                this.carpetTarget.getY() + 1.0D,
                this.carpetTarget.getZ() + 0.5D,
                this.speed
        );
    }

    private BlockPos findNearestCarpet() {

        BlockPos dogPos =
                this.dog.blockPosition();
        Level level = this.dog.level();
        long originKey = dogPos.asLong();
        ServerLevel serverLevel = level instanceof ServerLevel server ? server : null;
        long revision = serverLevel == null
                ? Long.MIN_VALUE
                : DogCarpetSearchCache.revision(serverLevel);
        if (serverLevel != null
                && this.cachedCarpetSearchLevel == serverLevel
                && DogCarpetSearchCache.negativeMemoMatches(
                this.cachedNoCarpet,
                this.cachedCarpetSearchOrigin,
                this.cachedCarpetSearchRevision,
                originKey,
                revision
        )) {
            return null;
        }
        double dogX = this.dog.getX();
        double dogY = this.dog.getY();
        double dogZ = this.dog.getZ();

        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        boolean found = false;

        double closestDistance =
                Double.MAX_VALUE;

        BlockPos.MutableBlockPos scanPos =
                new BlockPos.MutableBlockPos();

        int originX = dogPos.getX();
        int originY = dogPos.getY();
        int originZ = dogPos.getZ();

        for (int x = -SEARCH_RADIUS;
             x <= SEARCH_RADIUS;
             x++) {

            for (int y = -2;
                 y <= 2;
                 y++) {

                for (int z = -SEARCH_RADIUS;
                     z <= SEARCH_RADIUS;
                     z++) {

                    scanPos.set(
                            originX + x,
                            originY + y,
                            originZ + z
                    );

                    double dx = dogX - (scanPos.getX() + 0.5D);
                    double dy = dogY - (scanPos.getY() + 1.0D);
                    double dz = dogZ - (scanPos.getZ() + 0.5D);
                    double distance = dx * dx + dy * dy + dz * dz;

                    if (found && distance >= closestDistance) {
                        continue;
                    }

                    if (!isCarpet(level, scanPos)) {
                        continue;
                    }

                    if (distance <
                            closestDistance) {

                        closestDistance =
                                distance;

                        bestX = scanPos.getX();
                        bestY = scanPos.getY();
                        bestZ = scanPos.getZ();
                        found = true;
                    }
                }
            }
        }

        if (found) {
            this.cachedNoCarpet = false;
            return new BlockPos(bestX, bestY, bestZ);
        }

        if (serverLevel != null) {
            DogCarpetSearchCache.trackNegativeSearch(serverLevel);
            this.cachedNoCarpet = true;
            this.cachedCarpetSearchLevel = serverLevel;
            this.cachedCarpetSearchOrigin = originKey;
            this.cachedCarpetSearchRevision = DogCarpetSearchCache.revision(serverLevel);
        }
        return null;
    }

    private boolean isCarpet(Level level, BlockPos pos) {
        return DogCarpetSearchCache.isSearchCarpet(level.getBlockState(pos));
    }
}

