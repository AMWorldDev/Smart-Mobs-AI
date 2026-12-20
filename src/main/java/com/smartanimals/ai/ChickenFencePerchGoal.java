package com.smartanimals.ai;

import com.smartanimals.network.ChickenPerchSyncS2C;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceBlock;

import java.util.EnumSet;
import java.util.Random;

public class ChickenFencePerchGoal extends Goal {

    private final Chicken chicken;
    private final double speed;

    private BlockPos fenceTarget;
    private BlockPos standTarget;

    private int perchTime;
    private int perchDuration;
    private int stuckTicks;
    private int jumpTicks;
    private long nextReperchTime = -1L;
    private long nextTriggerTime = -1L;
    private boolean perched;
    private boolean jumping;

    private static final Random RANDOM = new Random();

    private static final int SEARCH_RADIUS = 8;
    public static final double FENCE_TOP = 1.5D;
    private static final double ARRIVE_HORIZONTAL_SQ = 1.69D;
    private static final int MAX_STUCK_TICKS = 100;

    private static final double JUMP_UPWARD = 0.62D;
    private static final double JUMP_INWARD = 0.16D;
    private static final double AIR_STEER = 0.03D;
    private static final double LAND_HORIZONTAL_SQ = 0.16D;
    private static final double LAND_Y_TOLERANCE = 0.6D;
    private static final int AIR_TIMEOUT = 50;

    private static final int MIN_PERCH_TIME = 140;
    private static final int MAX_PERCH_TIME = 480;

    private static final double HOP_OFF_UP = 0.30D;
    private static final double HOP_OFF_OUT = 0.20D;

    private static final int REPERCH_COOLDOWN_TICKS = 200;

    private static final int TRIGGER_CHANCE_PERCENT = 3;
    private static final int TRIGGER_INTERVAL_TICKS = 1200;

    private static final int[][] NEIGHBOURS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };

    public ChickenFencePerchGoal(
            Chicken chicken,
            double speed) {

        this.chicken = chicken;
        this.speed = speed;

        this.nextTriggerTime = -1L;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CHICKEN_FENCE_PERCH)) {
            return false;
        }

        long now = this.chicken.level().getGameTime();

        if (this.nextReperchTime < 0L) {
            this.nextReperchTime = now;
        }
        if (now < this.nextReperchTime) {
            return false;
        }

        if (this.chicken.isBaby()) {
            return false;
        }

        if (!this.chicken.getNavigation().isDone()) {
            return false;
        }

        if (this.nextTriggerTime < 0L) {
            this.nextTriggerTime = now + TRIGGER_INTERVAL_TICKS;
            return false;
        }
        if (now < this.nextTriggerTime) {
            return false;
        }
        this.nextTriggerTime = now + TRIGGER_INTERVAL_TICKS;

        if (RANDOM.nextInt(100) >= TRIGGER_CHANCE_PERCENT) {
            return false;
        }

        BlockPos fence = findFence();
        if (fence == null) {
            return false;
        }

        BlockPos stand = findStandSpot(fence);
        if (stand == null) {
            return false;
        }

        this.fenceTarget = fence;
        this.standTarget = stand;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CHICKEN_FENCE_PERCH)) {
            return false;
        }

        if (this.fenceTarget == null) {
            return false;
        }

        if (!this.chicken.isAlive()) {
            return false;
        }

        if (this.jumping) {
            return this.jumpTicks < AIR_TIMEOUT;
        }

        if (this.perched) {
            return true;
        }

        return this.stuckTicks < MAX_STUCK_TICKS;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.chicken, com.smartanimals.mechanics.Mechanic.CHICKEN_FENCE_PERCH);

        this.perchTime = 0;
        this.perchDuration = MAX_PERCH_TIME;

        this.perched = false;
        this.jumping = false;
        this.stuckTicks = 0;
        this.jumpTicks = 0;

        moveToStandSpot();
    }

    @Override
    public void tick() {

        if (this.fenceTarget == null) {
            return;
        }

        if (this.jumping) {
            airPhase();
            return;
        }

        if (this.perched) {
            holdOnFence();
            this.perchTime++;

            if (this.perchTime >= this.perchDuration) {
                hopOff();
                return;
            }

            if (RANDOM.nextInt(20) == 0) {
                this.chicken.getLookControl().setLookAt(
                        this.chicken.getX()
                                + RANDOM.nextDouble() * 2.0D - 1.0D,
                        this.chicken.getY(),
                        this.chicken.getZ()
                                + RANDOM.nextDouble() * 2.0D - 1.0D
                );
            }
            return;
        }

        double dx = (this.fenceTarget.getX() + 0.5D) - this.chicken.getX();
        double dz = (this.fenceTarget.getZ() + 0.5D) - this.chicken.getZ();

        if (dx * dx + dz * dz <= ARRIVE_HORIZONTAL_SQ) {
            beginJump(dx, dz);
            return;
        }

        if (this.chicken
                .getNavigation()
                .isDone()) {

            this.stuckTicks++;
            moveToStandSpot();
        }
    }

    @Override
    public void stop() {

        this.fenceTarget = null;
        this.standTarget = null;
        this.perched = false;
        this.jumping = false;
        this.perchTime = 0;
        this.perchDuration = 0;
        this.stuckTicks = 0;
        this.jumpTicks = 0;

        this.chicken
                .getNavigation()
                .stop();
    }

    private void beginJump(double dx, double dz) {
        this.chicken
                .getNavigation()
                .stop();

        double len = Math.sqrt(dx * dx + dz * dz);
        double inwardX = len < 1.0E-3D ? 0.0D : (dx / len) * JUMP_INWARD;
        double inwardZ = len < 1.0E-3D ? 0.0D : (dz / len) * JUMP_INWARD;

        this.chicken.setDeltaMovement(inwardX, JUMP_UPWARD, inwardZ);
        this.chicken.fallDistance = 0.0F;
        this.chicken.getJumpControl().jump();

        this.jumping = true;
        this.jumpTicks = 0;
        ChickenPerchSyncS2C.start(this.chicken);
    }

    private void airPhase() {
        this.jumpTicks++;

        double fenceTopY = this.fenceTarget.getY() + FENCE_TOP;
        double dx = (this.fenceTarget.getX() + 0.5D) - this.chicken.getX();
        double dz = (this.fenceTarget.getZ() + 0.5D) - this.chicken.getZ();

        var motion = this.chicken.getDeltaMovement();
        this.chicken.setDeltaMovement(
                motion.x + dx * AIR_STEER,
                motion.y,
                motion.z + dz * AIR_STEER
        );

        boolean centred = dx * dx + dz * dz <= LAND_HORIZONTAL_SQ;
        boolean nearTop = Math.abs(this.chicken.getY() - fenceTopY) <= LAND_Y_TOLERANCE;
        boolean descending = motion.y <= 0.0D;

        if (centred && nearTop && descending) {
            this.jumping = false;
            this.perched = true;
            this.perchDuration =
                    MIN_PERCH_TIME
                            + RANDOM.nextInt(MAX_PERCH_TIME - MIN_PERCH_TIME + 1);
            return;
        }

        if (this.jumpTicks >= AIR_TIMEOUT) {

            this.jumping = false;
            this.perched = false;
            this.fenceTarget = null;
        }
    }

    private void hopOff() {
        ChickenPerchSyncS2C.stop(this.chicken);
        double dx = this.chicken.getX() - (this.fenceTarget.getX() + 0.5D);
        double dz = this.chicken.getZ() - (this.fenceTarget.getZ() + 0.5D);
        double len = Math.sqrt(dx * dx + dz * dz);

        double outX = len < 1.0E-3D ? RANDOM.nextDouble() - 0.5D : (dx / len) * HOP_OFF_OUT;
        double outZ = len < 1.0E-3D ? RANDOM.nextDouble() - 0.5D : (dz / len) * HOP_OFF_OUT;

        this.chicken.setDeltaMovement(outX, HOP_OFF_UP, outZ);

        this.perched = false;
        this.jumping = false;
        ChickenPerchSyncS2C.stop(this.chicken);

        this.fenceTarget = null;
        this.nextReperchTime = this.chicken.level().getGameTime() + REPERCH_COOLDOWN_TICKS;
    }

    private void holdOnFence() {
        this.chicken
                .getNavigation()
                .stop();

        this.chicken.setPos(
                this.fenceTarget.getX() + 0.5D,
                this.fenceTarget.getY() + FENCE_TOP,
                this.fenceTarget.getZ() + 0.5D
        );
    }

    private void moveToStandSpot() {

        if (this.standTarget == null) {
            return;
        }

        this.chicken
                .getNavigation()
                .moveTo(
                        this.standTarget.getX() + 0.5D,
                        this.standTarget.getY(),
                        this.standTarget.getZ() + 0.5D,
                        this.speed
                );
    }

    private BlockPos findStandSpot(BlockPos fence) {
        Level level = this.chicken.level();

        for (int[] dir : NEIGHBOURS) {
            BlockPos stand = fence.offset(dir[0], 0, dir[1]);
            if (!level.isLoaded(stand) || !level.isLoaded(stand.above())) {
                continue;
            }

            if (!level.getBlockState(stand).isAir()) {
                continue;
            }

            BlockPos floor = stand.below();
            if (!level.getBlockState(floor)
                    .isCollisionShapeFullBlock(level, floor)) {
                continue;
            }

            if (!level.getBlockState(stand.above()).isAir()) {
                continue;
            }

            return stand;
        }

        return null;
    }

    private BlockPos findFence() {

        BlockPos chickenPos =
                this.chicken.blockPosition();
        Level level = this.chicken.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        double chickenX = this.chicken.getX();
        double chickenY = this.chicken.getY();
        double chickenZ = this.chicken.getZ();

        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        boolean found = false;

        double bestDistance =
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

                    pos.set(chickenPos.getX() + x, chickenPos.getY() + y, chickenPos.getZ() + z);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }

                    if (!(level.getBlockState(pos).getBlock()
                            instanceof FenceBlock)) {
                        continue;
                    }

                    if (!level.getBlockState(pos.setY(pos.getY() + 1)).isAir()) {
                        continue;
                    }

                    if (!level.getBlockState(pos.setY(pos.getY() + 1)).isAir()) {
                        continue;
                    }

                    int perchY = pos.getY();
                    pos.setY(pos.getY() - 2);
                    double dx = chickenX - (pos.getX() + 0.5D);
                    double dy = chickenY - perchY;
                    double dz = chickenZ - (pos.getZ() + 0.5D);
                    double distance = dx * dx + dy * dy + dz * dz;

                    if (distance < bestDistance) {

                        bestDistance = distance;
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
}

