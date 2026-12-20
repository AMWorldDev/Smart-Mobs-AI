package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

public class ChickenHighGroundGoal extends Goal {

    private final Chicken chicken;
    private final double speed;

    private BlockPos target;

    private static final int SEARCH_RADIUS = 10;
    private static final int MAX_HEIGHT = 5;

    private static final int SCAN_INTERVAL_TICKS = 20;

    private long nextScanGameTime;
    private boolean wasRaining;

    private static final int STUCK_TICKS = 120;

    private static final int FAILED_TARGET_BACKOFF_TICKS = 1200;
    private BlockPos lastTravelPos;
    private int stuckTicks;

    public ChickenHighGroundGoal(
            Chicken chicken,
            double speed) {

        this.chicken = chicken;
        this.speed = speed;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CHICKEN_HIGH_GROUND)) {
            return false;
        }

        if (!this.chicken.level().isRaining()) {
            this.wasRaining = false;
            return false;
        }

        long now = this.chicken.level().getGameTime();
        if (!this.wasRaining) {
            this.wasRaining = true;
            this.nextScanGameTime = now
                    + this.chicken.getRandom().nextInt(SCAN_INTERVAL_TICKS);
        }
        if (now >= this.nextScanGameTime) {
            this.nextScanGameTime = now + SCAN_INTERVAL_TICKS;
            this.target = findHighGround();
        }

        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CHICKEN_HIGH_GROUND)) {
            return false;
        }

        if (!this.chicken.level().isRaining()) {
            return false;
        }

        if (this.target == null) {
            return false;
        }

        double distance =
                this.chicken.distanceToSqr(
                        this.target.getX() + 0.5D,
                        this.target.getY(),
                        this.target.getZ() + 0.5D
                );

        if (distance <= 2.0D) {
            return false;
        }

        BlockPos pos = this.chicken.blockPosition();
        if (this.lastTravelPos == null || !pos.equals(this.lastTravelPos)) {
            this.lastTravelPos = pos;
            this.stuckTicks = 0;
            return true;
        }
        if (++this.stuckTicks > STUCK_TICKS) {
            this.target = null;
            this.nextScanGameTime =
                    this.chicken.level().getGameTime() + FAILED_TARGET_BACKOFF_TICKS;
            this.stuckTicks = 0;
            return false;
        }
        return true;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.chicken, com.smartanimals.mechanics.Mechanic.CHICKEN_HIGH_GROUND);
        this.lastTravelPos = this.chicken.blockPosition();
        this.stuckTicks = 0;
        moveToHighGround();
    }

    @Override
    public void tick() {

        if (this.target == null) {
            return;
        }

        if (this.chicken.getNavigation().isDone()
                && this.chicken.level().getGameTime() >= this.nextScanGameTime) {

            this.nextScanGameTime =
                    this.chicken.level().getGameTime() + SCAN_INTERVAL_TICKS;
            this.target = findHighGround();

            if (this.target != null) {
                moveToHighGround();
            }
        }
    }

    @Override
    public void stop() {

        this.target = null;
        this.lastTravelPos = null;
        this.stuckTicks = 0;

        this.chicken
                .getNavigation()
                .stop();
    }

    private void moveToHighGround() {

        if (this.target == null) {
            return;
        }

        this.chicken
                .getNavigation()
                .moveTo(
                        this.target.getX() + 0.5D,
                        this.target.getY(),
                        this.target.getZ() + 0.5D,
                        this.speed
                );
    }

    private BlockPos findHighGround() {

        BlockPos chickenPos =
                this.chicken.blockPosition();
        Level level = this.chicken.level();
        double chickenX = this.chicken.getX();
        double chickenY = this.chicken.getY();
        double chickenZ = this.chicken.getZ();

        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        boolean found = false;

        double bestScore =
                Double.MAX_VALUE;

        BlockPos.MutableBlockPos scanPos =
                new BlockPos.MutableBlockPos();

        BlockState[] column = new BlockState[MAX_HEIGHT + 2];

        int originX = chickenPos.getX();
        int originY = chickenPos.getY();
        int originZ = chickenPos.getZ();

        for (int x = -SEARCH_RADIUS;
             x <= SEARCH_RADIUS;
             x++) {

            for (int z = -SEARCH_RADIUS;
                 z <= SEARCH_RADIUS;
                 z++) {

                if (x * x + z * z >
                        SEARCH_RADIUS * SEARCH_RADIUS) {
                    continue;
                }

                int groundX = originX + x;
                int groundZ = originZ + z;
                if (!level.isLoaded(scanPos.set(groundX, originY, groundZ))) {
                    continue;
                }

                java.util.Arrays.fill(column, (BlockState) null);

                for (int y = 1;
                     y <= MAX_HEIGHT;
                     y++) {

                    int groundY = originY + y;

                    BlockState below =
                            columnState(level, scanPos, column, y - 1,
                                    groundX, groundY - 1, groundZ);
                    scanPos.set(groundX, groundY - 1, groundZ);
                    if (!below.isCollisionShapeFullBlock(
                            level,
                            scanPos
                    )) {
                        continue;
                    }

                    if (!columnState(level, scanPos, column, y,
                            groundX, groundY, groundZ).isAir()) {
                        continue;
                    }

                    if (!columnState(level, scanPos, column, y + 1,
                            groundX, groundY + 1, groundZ).isAir()) {
                        continue;
                    }

                    if (groundY
                            <= originY) {
                        continue;
                    }

                    double dx = chickenX - (groundX + 0.5D);
                    double dy = chickenY - groundY;
                    double dz = chickenZ - (groundZ + 0.5D);
                    double distance = dx * dx + dy * dy + dz * dz;

                    double heightBonus =
                            (groundY
                                    - originY)
                                    * 0.25D;

                    double score =
                            distance
                                    - heightBonus;

                    if (score < bestScore) {

                        bestScore = score;
                        bestX = groundX;
                        bestY = groundY;
                        bestZ = groundZ;
                        found = true;
                    }
                }
            }
        }

        return found
                ? new BlockPos(bestX, bestY, bestZ)
                : null;
    }

    private static BlockState columnState(
            Level level,
            BlockPos.MutableBlockPos scanPos,
            BlockState[] column,
            int index,
            int x,
            int y,
            int z
    ) {
        BlockState state = column[index];
        if (state == null) {
            scanPos.set(x, y, z);
            state = level.getBlockState(scanPos);
            column[index] = state;
        }
        return state;
    }
}

