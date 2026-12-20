package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.Random;

public abstract class HorseExploreGoalBase extends Goal {

    private final Horse horse;
    private final double speed;

    private final int searchRadius;
    private final int minDistance;
    private final int minExploreTime;
    private final int maxExploreTime;
    private final int minCooldown;
    private final int maxCooldown;
    private final int chancePct;

    private BlockPos target;

    private long nextExploreTime;
    private int exploreTime;

    private static final Random RANDOM = new Random();

    protected HorseExploreGoalBase(
            Horse horse,
            double speed,
            int searchRadius,
            int minDistance,
            int minExploreTime,
            int maxExploreTime,
            int minCooldown,
            int maxCooldown,
            int chancePct) {

        this.horse = horse;
        this.speed = speed;
        this.searchRadius = searchRadius;
        this.minDistance = minDistance;
        this.minExploreTime = minExploreTime;
        this.maxExploreTime = maxExploreTime;
        this.minCooldown = minCooldown;
        this.maxCooldown = maxCooldown;
        this.chancePct = chancePct;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );
    }

    protected abstract boolean targetsTamed();

    protected abstract boolean guardsVehicle();

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.HORSE_EXPLORE)) {
            return false;
        }

        if (this.horse.isTamed() != this.targetsTamed()) {
            return false;
        }

        if (this.horse.isVehicle()) {
            return false;
        }

        if (!this.horse.onGround()) {
            return false;
        }

        long now = this.horse.level().getGameTime();
        if (this.nextExploreTime > 0L && now < this.nextExploreTime) {
            return false;
        }

        if (RANDOM.nextInt(100) >= this.chancePct) {
            return false;
        }

        this.target = this.findExplorationPosition();

        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.HORSE_EXPLORE)) {
            return false;
        }

        if (this.guardsVehicle() && this.horse.isVehicle()) {
            return false;
        }

        if (this.horse.isTamed() != this.targetsTamed()) {
            return false;
        }

        if (this.target == null) {
            return false;
        }

        if (this.exploreTime <= 0) {
            return false;
        }

        return !this.horse.getNavigation().isDone();
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.horse, com.smartanimals.mechanics.Mechanic.HORSE_EXPLORE);

        if (this.target == null) {
            return;
        }

        this.exploreTime =
                this.minExploreTime
                        + RANDOM.nextInt(
                                this.maxExploreTime
                                        - this.minExploreTime
                        );

        this.moveToTarget();
    }

    @Override
    public void tick() {
        if (this.guardsVehicle() && this.horse.isVehicle()) {
            return;
        }

        this.exploreTime--;
    }

    @Override
    public void stop() {
        this.target = null;
        this.exploreTime = 0;

        this.horse
                .getNavigation()
                .stop();

        this.nextExploreTime =
                this.horse.level().getGameTime()
                        + this.minCooldown
                        + RANDOM.nextInt(
                                this.maxCooldown
                                        - this.minCooldown
                        );
    }

    private void moveToTarget() {
        if (this.target == null) {
            return;
        }
        this.horse
                .getNavigation()
                .moveTo(
                        this.target.getX() + 0.5D,
                        this.target.getY(),
                        this.target.getZ() + 0.5D,
                        this.speed
                );
    }

    private BlockPos findExplorationPosition() {
        BlockPos origin =
                this.horse.blockPosition();
        Level level = this.horse.level();
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();

        for (int attempt = 0;
             attempt < 20;
             attempt++) {

            int x =
                    origin.getX()
                            + RANDOM.nextInt(
                                    this.searchRadius * 2 + 1
                            )
                            - this.searchRadius;

            int z =
                    origin.getZ()
                            + RANDOM.nextInt(
                                    this.searchRadius * 2 + 1
                            )
                            - this.searchRadius;

            int dx =
                    x - origin.getX();

            int dz =
                    z - origin.getZ();

            if (dx * dx + dz * dz
                    < this.minDistance * this.minDistance) {

                continue;
            }

            for (int yOffset = -2;
                 yOffset <= 2;
                 yOffset++) {

                int y = origin.getY() + yOffset;
                position.set(x, y - 1, z);
                if (!level.getBlockState(position)
                        .isCollisionShapeFullBlock(level, position)) {

                    continue;
                }

                position.setY(y);
                if (!level.getBlockState(position).isAir()) {

                    continue;
                }

                position.setY(y + 1);
                if (!level.getBlockState(position).isAir()) {

                    continue;
                }

                position.setY(y);
                return position.immutable();
            }
        }

        return null;
    }
}
