package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import java.util.EnumSet;
import java.util.List;

public class SheepNightGroupGoal extends Goal {

    private final Sheep sheep;
    private final double speed;
    private final NavigationRepath<Sheep> repath = new NavigationRepath<>();
    private final EntityQueryBuffer<Sheep> nearbySheepQuery =
            new EntityQueryBuffer<>(Sheep.class);

    private Sheep targetSheep;

    private static final int CHECK_COOLDOWN = 10;
    private long nextScanTime = -1L;

    private static final long PEN_CHECK_INTERVAL = 80L;
    private static final int PEN_MAX_NODES = 2048;

    private static final int[] NEIGHBOR_X = {1, -1, 0, 0};
    private static final int[] NEIGHBOR_Z = {0, 0, 1, -1};

    private long nextPenCheck = 0L;
    private boolean penEnclosed = false;
    private final BlockPos.MutableBlockPos barrierPos = new BlockPos.MutableBlockPos();
    private final LongOpenHashSet penVisited = new LongOpenHashSet();
    private final LongArrayFIFOQueue penQueue = new LongArrayFIFOQueue();

    public SheepNightGroupGoal(Sheep sheep, double speed) {
        this.sheep = sheep;
        this.speed = speed;

        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.SHEEP_NIGHT_GROUP)) {
            return false;
        }

        if (this.sheep.level().isBrightOutside()) {
            return false;
        }

        if (isInsideClosedPen()) {
            return false;
        }

        long now = this.sheep.level().getGameTime();
        if (this.nextScanTime < 0L) {
            this.nextScanTime = now + CHECK_COOLDOWN;
            return false;
        }
        if (now < this.nextScanTime) {
            return false;
        }
        this.nextScanTime = now + CHECK_COOLDOWN;

        List<Sheep> nearbySheep = this.nearbySheepQuery.find(
                this.sheep.level(),
                this.sheep.getBoundingBox().inflate(10.0D)
        );

        Sheep nearestSheep = null;
        double nearestDistance = Double.MAX_VALUE;

        for (Sheep other : nearbySheep) {

            if (other == this.sheep) {
                continue;
            }

            double distance =
                    this.sheep.distanceToSqr(other);

            if (distance < 16.0D) {
                continue;
            }

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestSheep = other;
            }
        }

        this.nextScanTime = now + CHECK_COOLDOWN;

        if (nearestSheep == null) {
            return false;
        }

        this.targetSheep = nearestSheep;

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.SHEEP_NIGHT_GROUP)) {
            return false;
        }

        if (this.sheep.level().isBrightOutside()) {
            return false;
        }

        if (isInsideClosedPen()) {
            return false;
        }

        if (this.targetSheep == null) {
            return false;
        }

        if (!this.targetSheep.isAlive()) {
            return false;
        }

        return this.sheep.distanceToSqr(
                this.targetSheep
        ) > 16.0D;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.sheep, com.smartanimals.mechanics.Mechanic.SHEEP_NIGHT_GROUP);
        this.repath.reset();
        moveToGroup();
    }

    @Override
    public void tick() {

        if (this.targetSheep == null) {
            return;
        }

        if (this.sheep.getNavigation().isDone()) {
            moveToGroup();
        }
    }

    @Override
    public void stop() {

        this.targetSheep = null;
        this.nextScanTime = 0L;
        this.repath.reset();
        this.sheep.getNavigation().stop();
    }

    private void moveToGroup() {

        if (this.targetSheep == null) {
            return;
        }

        if (!this.repath.shouldRepath(
                this.targetSheep, this.sheep.level().getGameTime(), this.sheep.getNavigation())) {
            return;
        }

        this.sheep.getNavigation().moveTo(
                this.targetSheep,
                this.speed
        );
    }

    private boolean isInsideClosedPen() {

        long now = this.sheep.level().getGameTime();

        if (now >= this.nextPenCheck) {
            this.nextPenCheck = now + PEN_CHECK_INTERVAL;
            this.penEnclosed = computeEnclosed();
        }

        return this.penEnclosed;
    }

    private boolean computeEnclosed() {

        Level level = this.sheep.level();
        BlockPos origin = this.sheep.blockPosition();

        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();

        LongOpenHashSet visited = this.penVisited;
        LongArrayFIFOQueue queue = this.penQueue;
        visited.clear();
        queue.clear();

        long start = pack(0, 0);
        visited.add(start);
        queue.enqueue(start);

        while (!queue.isEmpty()) {

            long current = queue.dequeueLong();
            int dx = unpackX(current);
            int dz = unpackZ(current);

            if (visited.size() > PEN_MAX_NODES) {
                return false;
            }

            for (int i = 0; i < 4; i++) {

                int nx = dx + NEIGHBOR_X[i];
                int nz = dz + NEIGHBOR_Z[i];

                long key = pack(nx, nz);

                if (visited.contains(key)) {
                    continue;
                }

                visited.add(key);

                barrierPos.set(ox + nx, oy, oz + nz);
                if (!level.isLoaded(barrierPos)) {
                    return false;
                }

                if (isBarrier(level, barrierPos)) {
                    continue;
                }

                queue.enqueue(key);
            }
        }

        return true;
    }

    private boolean isBarrier(Level level, BlockPos pos) {

        BlockState state = level.getBlockState(pos);

        if (state.isAir()) {
            return false;
        }

        if (state.getBlock() instanceof FenceBlock) {
            return true;
        }

        if (state.getBlock() instanceof WallBlock) {
            return true;
        }

        if (state.getBlock() instanceof FenceGateBlock) {
            return !state.getValue(FenceGateBlock.OPEN);
        }

        return !state.getCollisionShape(level, pos).isEmpty();
    }

    private static long pack(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private static int unpackX(long value) {
        return (int) (value >> 32);
    }

    private static int unpackZ(long value) {
        return (int) value;
    }
}
