package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

public class SheepStormShelterGoal extends Goal {

    private final Sheep sheep;
    private final double speed;

    private BlockPos shelterTarget;
    private final NavigationRepath<BlockPos> repath = new NavigationRepath<>();

    private static final double SEARCH_RADIUS = 12.0D;

    private static final int CHECK_INTERVAL = 20;

    private int checkCooldown;

    private long nextScanTime = -1L;

    private static final int STUCK_TICKS = 120;
    private BlockPos lastTravelPos;
    private int stuckTicks;

    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    public SheepStormShelterGoal(Sheep sheep, double speed) {
        this.sheep = sheep;
        this.speed = speed;
        this.checkCooldown = sheep.getRandom().nextInt(CHECK_INTERVAL);

        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.SHEEP_STORM_SHELTER)) {
            return false;
        }

        if (!this.sheep.level().isThundering()) {
            return false;
        }

        if (isUnderLeaves()) {
            return false;
        }

        if (this.shelterTarget != null && isShelterStillOpen(this.shelterTarget)) {
            return true;
        }

        long now = this.sheep.level().getGameTime();
        if (this.nextScanTime < 0L) {
            this.nextScanTime = now + CHECK_INTERVAL;
            return false;
        }
        if (now < this.nextScanTime) {
            return false;
        }
        this.nextScanTime = now + CHECK_INTERVAL;
        this.checkCooldown = CHECK_INTERVAL;
        this.shelterTarget = findShelter();

        return this.shelterTarget != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.SHEEP_STORM_SHELTER)) {
            return false;
        }

        if (!this.sheep.level().isThundering()) {
            return false;
        }

        if (isUnderLeaves()) {
            return false;
        }

        return this.shelterTarget != null && makeTravelProgress();
    }

    private boolean makeTravelProgress() {
        BlockPos pos = this.sheep.blockPosition();
        if (this.lastTravelPos == null || !pos.equals(this.lastTravelPos)) {
            this.lastTravelPos = pos;
            this.stuckTicks = 0;
            return true;
        }
        return ++this.stuckTicks <= STUCK_TICKS;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.sheep, com.smartanimals.mechanics.Mechanic.SHEEP_STORM_SHELTER);
        this.checkCooldown = CHECK_INTERVAL;
        this.repath.reset();
        this.lastTravelPos = this.sheep.blockPosition();
        this.stuckTicks = 0;
        moveToShelter();
    }

    @Override
    public void tick() {

        if (!this.sheep.getNavigation().isDone()) {
            return;
        }

        if (this.shelterTarget != null && isShelterStillOpen(this.shelterTarget)) {
            if (this.sheep.distanceToSqr(
                    this.shelterTarget.getX() + 0.5D,
                    this.shelterTarget.getY(),
                    this.shelterTarget.getZ() + 0.5D
            ) <= 2.25D) {
                this.sheep.getNavigation().stop();
                return;
            }
            moveToShelter();
            return;
        }

        if (this.checkCooldown > 0) {
            this.checkCooldown--;
            return;
        }

        this.checkCooldown = CHECK_INTERVAL;
        this.shelterTarget = findShelter();

        moveToShelter();
    }

    @Override
    public void stop() {
        this.shelterTarget = null;
        this.checkCooldown = this.sheep.getRandom().nextInt(CHECK_INTERVAL);
        this.nextScanTime = this.sheep.level().getGameTime()
                + this.sheep.getRandom().nextInt(CHECK_INTERVAL);
        this.repath.reset();
        this.lastTravelPos = null;
        this.stuckTicks = 0;
        this.sheep.getNavigation().stop();
    }

    private void moveToShelter() {

        if (this.shelterTarget == null) {
            return;
        }

        if (!this.repath.shouldRepath(
                this.shelterTarget, this.sheep.level().getGameTime(), this.sheep.getNavigation())) {
            return;
        }

        this.sheep.getNavigation().moveTo(
                shelterTarget.getX() + 0.5D,
                shelterTarget.getY(),
                shelterTarget.getZ() + 0.5D,
                this.speed
        );
    }

    private boolean isShelterStillOpen(BlockPos standPos) {
        return this.sheep.level()
                .getBlockState(this.cursor.set(standPos.getX(), standPos.getY(), standPos.getZ()))
                .isAir()
                && this.sheep.level()
                .getBlockState(this.cursor.set(standPos.getX(), standPos.getY() + 1, standPos.getZ()))
                .is(BlockTags.LEAVES);
    }

    private boolean isUnderLeaves() {

        int x = this.sheep.getBlockX();
        int y = this.sheep.getBlockY() + 1;
        int z = this.sheep.getBlockZ();

        for (int i = 0; i < 4; i++) {

            if (this.sheep.level()
                    .getBlockState(this.cursor.set(x, y + i, z))
                    .is(BlockTags.LEAVES)) {

                return true;
            }
        }

        return false;
    }

    private BlockPos findShelter() {

        int centerX = this.sheep.getBlockX();
        int centerY = this.sheep.getBlockY();
        int centerZ = this.sheep.getBlockZ();
        Level level = this.sheep.level();
        double sheepX = this.sheep.getX();
        double sheepY = this.sheep.getY();
        double sheepZ = this.sheep.getZ();

        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;

        int radius = (int) SEARCH_RADIUS;
        double radiusSquared = SEARCH_RADIUS * SEARCH_RADIUS;

        for (int x = -radius; x <= radius; x++) {

            for (int z = -radius; z <= radius; z++) {

                if (x * x + z * z > radiusSquared) {
                    continue;
                }

                int worldX = centerX + x;
                int worldZ = centerZ + z;
                if (!level.isLoaded(this.cursor.set(worldX, centerY, worldZ))) {
                    continue;
                }

                for (int y = -3; y <= 5; y++) {

                    int leavesY = centerY + y;

                    if (!level.getBlockState(this.cursor.set(worldX, leavesY, worldZ))
                            .is(BlockTags.LEAVES)) {

                        continue;
                    }

                    int standY = leavesY - 1;

                    if (!level.getBlockState(this.cursor.set(worldX, standY, worldZ)).isAir()) {

                        continue;
                    }

                    double dx = sheepX - (worldX + 0.5D);
                    double dy = sheepY - standY;
                    double dz = sheepZ - (worldZ + 0.5D);
                    double distance = dx * dx + dy * dy + dz * dz;

                    if (distance < bestDistance) {

                        bestDistance = distance;
                        best = new BlockPos(worldX, standY, worldZ);
                    }
                }
            }
        }

        return best;
    }
}
