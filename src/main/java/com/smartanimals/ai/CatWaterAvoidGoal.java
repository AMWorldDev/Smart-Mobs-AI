package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

public class CatWaterAvoidGoal extends Goal {

    private final Cat cat;
    private final double speed;

    private BlockPos waterPos;
    private BlockPos targetPos;
    private final BlockPos.MutableBlockPos scanPos = new BlockPos.MutableBlockPos();

    private static final int WATER_RADIUS = 4;
    private static final int SEARCH_RADIUS = 8;
    private static final int SEARCH_SPAN = SEARCH_RADIUS * 2 + 1;
    private static final int SLICE_HEIGHT = 7;
    private static final int WATER_SCAN_INTERVAL = 4;

    private int waterScanCooldown;
    private long escapeSearchTick = Long.MIN_VALUE;
    private final BlockState[] drySlice = new BlockState[SEARCH_SPAN * SLICE_HEIGHT];

    public CatWaterAvoidGoal(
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
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_WATER_AVOID)) {
            return false;
        }

        refreshWaterPos();

        if (this.cat.isInWater()) {

            if (this.waterPos == null) {
                return false;
            }

            this.targetPos = findEscapePoint();

            return this.targetPos != null;
        }

        if (this.waterPos == null) {
            return false;
        }

        if (this.cat.distanceToSqr(
                this.waterPos.getX() + 0.5D,
                this.waterPos.getY(),
                this.waterPos.getZ() + 0.5D
        ) > 16.0D) {

            return false;
        }

        this.targetPos = findEscapePoint();

        return this.targetPos != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_WATER_AVOID)) {
            return false;
        }

        if (!this.cat.isAlive()) {
            return false;
        }

        if (this.targetPos == null) {
            return false;
        }

        refreshWaterPos();

        if (this.waterPos == null) {
            return false;
        }

        double distance =
                this.cat.distanceToSqr(
                        this.waterPos.getX() + 0.5D,
                        this.waterPos.getY(),
                        this.waterPos.getZ() + 0.5D
                );

        if (distance > 25.0D) {
            return false;
        }

        if (this.cat.getNavigation().isDone()) {

            if (!refreshEscapePoint()) {
                return false;
            }
        }

        return true;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.cat, com.smartanimals.mechanics.Mechanic.CAT_WATER_AVOID);

        moveToTarget();
    }

    @Override
    public void tick() {

        if (this.waterPos == null) {
            return;
        }

        if (this.cat.getNavigation().isDone()) {

            if (refreshEscapePoint()) {
                moveToTarget();
            }
        }
    }

    @Override
    public void stop() {

        this.waterPos = null;
        this.targetPos = null;
    }

    private void refreshWaterPos() {
        if (this.waterScanCooldown > 0) {
            this.waterScanCooldown--;
            return;
        }
        this.waterScanCooldown = WATER_SCAN_INTERVAL;
        this.waterPos = findNearestWater();
    }

    private boolean refreshEscapePoint() {
        long gameTime = this.cat.level().getGameTime();
        if (this.escapeSearchTick != gameTime) {
            this.escapeSearchTick = gameTime;
            this.targetPos = findEscapePoint();
        }
        return this.targetPos != null;
    }

    private BlockPos findNearestWater() {

        Level level = this.cat.level();

        BlockPos catPos =
                this.cat.blockPosition();

        int catX = catPos.getX();
        int catY = catPos.getY();
        int catZ = catPos.getZ();
        double catWorldX = this.cat.getX();
        double catWorldY = this.cat.getY();
        double catWorldZ = this.cat.getZ();

        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        boolean found = false;

        double closestDistance =
                Double.MAX_VALUE;
        for (int x = -WATER_RADIUS;
             x <= WATER_RADIUS;
             x++) {

            for (int y = -1;
                 y <= 1;
                 y++) {

                for (int z = -WATER_RADIUS;
                     z <= WATER_RADIUS;
                     z++) {

                    int px = catX + x;
                    int py = catY + y;
                    int pz = catZ + z;

                    scanPos.set(px, py, pz);
                    if (!isWater(level, scanPos)) {
                        continue;
                    }

                    double dx = catWorldX - (px + 0.5D);
                    double dy = catWorldY - py;
                    double dz = catWorldZ - (pz + 0.5D);
                    double distance = dx * dx + dy * dy + dz * dz;

                    if (distance < closestDistance) {

                        closestDistance =
                                distance;

                        bestX = px;
                        bestY = py;
                        bestZ = pz;
                        found = true;
                    }
                }
            }
        }

        return found ? new BlockPos(bestX, bestY, bestZ) : null;
    }

    private BlockPos findEscapePoint() {

        Level level = this.cat.level();

        if (this.waterPos == null) {
            return null;
        }

        double dx =
                this.cat.getX()
                        - (this.waterPos.getX() + 0.5D);

        double dz =
                this.cat.getZ()
                        - (this.waterPos.getZ() + 0.5D);

        double distance =
                Math.sqrt(
                        dx * dx
                                + dz * dz
                );

        if (distance < 0.001D) {

            dx = 1.0D;
            dz = 0.0D;

        } else {

            dx /= distance;
            dz /= distance;
        }

        for (int distanceStep = 4;
             distanceStep <= SEARCH_RADIUS;
             distanceStep++) {

            double targetX =
                    this.cat.getX()
                            + dx * distanceStep;

            double targetZ =
                    this.cat.getZ()
                            + dz * distanceStep;

            BlockPos candidate =
                    BlockPos.containing(
                            targetX,
                            this.cat.getY(),
                            targetZ
                    );

            for (int y = -2;
                 y <= 2;
                 y++) {

                int checkX = candidate.getX();
                int checkY = candidate.getY() + y;
                int checkZ = candidate.getZ();

                if (isSafeDryPosition(level, checkX, checkY, checkZ)) {

                    return new BlockPos(checkX, checkY, checkZ);
                }
            }
        }

        return findAnyDryPosition();
    }

    private BlockPos findAnyDryPosition() {

        Level level = this.cat.level();

        BlockPos catPos =
                this.cat.blockPosition();

        int catX = catPos.getX();
        int catY = catPos.getY();
        int catZ = catPos.getZ();
        double catWorldX = this.cat.getX();
        double catWorldY = this.cat.getY();
        double catWorldZ = this.cat.getZ();

        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        boolean found = false;

        double bestDistance =
                Double.MAX_VALUE;

        BlockState[] slice = this.drySlice;

        for (int x = -SEARCH_RADIUS;
             x <= SEARCH_RADIUS;
             x++) {

            int px = catX + x;
            java.util.Arrays.fill(slice, (BlockState) null);

            for (int y = -2;
                 y <= 2;
                 y++) {

                int py = catY + y;
                int sliceDy = y + 3;

                for (int z = -SEARCH_RADIUS;
                     z <= SEARCH_RADIUS;
                     z++) {

                    int pz = catZ + z;
                    int zi = z + SEARCH_RADIUS;
                    BlockState posState = sliceState(
                            level, scanPos, slice, zi, sliceDy, px, py, pz);

                    if (posState.is(Blocks.WATER)) {
                        continue;
                    }

                    if (!sliceState(level, scanPos, slice, zi, sliceDy + 1,
                            px, py + 1, pz).isAir()) {
                        continue;
                    }

                    if (posState.isAir()) {
                        continue;
                    }

                    if (sliceState(level, scanPos, slice, zi, sliceDy - 1,
                            px, py - 1, pz).is(Blocks.WATER)) {
                        continue;
                    }

                    double dx = catWorldX - (px + 0.5D);
                    double dyDist = catWorldY - (py + 1.0D);
                    double dz = catWorldZ - (pz + 0.5D);
                    double distance = dx * dx + dyDist * dyDist + dz * dz;

                    if (distance < bestDistance) {

                        bestDistance =
                                distance;

                        bestX = px;
                        bestY = py;
                        bestZ = pz;
                        found = true;
                    }
                }
            }
        }

        return found ? new BlockPos(bestX, bestY, bestZ) : null;
    }

    private static BlockState sliceState(
            Level level,
            BlockPos.MutableBlockPos scanPos,
            BlockState[] slice,
            int zi,
            int dy,
            int x,
            int worldY,
            int z
    ) {
        int index = zi * SLICE_HEIGHT + dy;
        BlockState state = slice[index];
        if (state == null) {
            scanPos.set(x, worldY, z);
            state = level.getBlockState(scanPos);
            slice[index] = state;
        }
        return state;
    }

    private boolean isSafeDryPosition(Level level, int x, int y, int z) {

        BlockState posState =
                level.getBlockState(scanPos.set(x, y, z));

        if (posState.is(Blocks.WATER)) {
            return false;
        }

        if (!level
                .getBlockState(scanPos.set(x, y + 1, z))
                .isAir()) {

            return false;
        }

        if (posState.isAir()) {

            return false;
        }

        if (level
                .getBlockState(scanPos.set(x, y - 1, z))
                .is(Blocks.WATER)) {

            return false;
        }

        return true;
    }

    private boolean isWater(Level level, BlockPos pos) {

        return level.getBlockState(pos).is(Blocks.WATER);
    }

    private void moveToTarget() {

        if (this.targetPos == null) {
            return;
        }

        this.cat.getNavigation().moveTo(
                this.targetPos.getX() + 0.5D,
                this.targetPos.getY() + 1.0D,
                this.targetPos.getZ() + 0.5D,
                this.speed
        );
    }
}

