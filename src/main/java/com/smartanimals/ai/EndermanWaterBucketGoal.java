package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public class EndermanWaterBucketGoal extends Goal {

    private static final int BUCKET_SEARCH_RADIUS = 10;
    private static final int WATER_SCAN_RADIUS = 1;
    private static final int MAX_CLIMB_STEPS = 16;
    private static final int BUCKET_SCAN_INTERVAL = 10;
    private static final int WATER_SCAN_INTERVAL = 20;
    private static final int MAX_SEARCH_TICKS = 400;
    private static final int COOLDOWN_TICKS = 200;
    private static final int SUCCESS_COOLDOWN_TICKS = 80;
    private static final double REACH_DIST_SQR = 9.0;
    private static final int TAKE_WINDUP_TICKS = 10;
    private static final int SWING_EVERY_TICKS = 5;

    private static final Direction[] CLIMB_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    private final Enderman enderman;
    private final Level level;
    private final NavigationRepath<Object> repath = new NavigationRepath<>();
    private final EntityQueryBuffer<ItemEntity> bucketQuery =
            new EntityQueryBuffer<>(ItemEntity.class);

    private static final int WATER_ZONE_SCAN_RADIUS = 3;
    private static final int WATER_ZONE_SCAN_INTERVAL = 10;

    private int cooldown;
    private int scanCooldown;
    private int waterScanCooldown;
    private int waterZoneScanCooldown;
    private int canUseBucketScanCooldown;
    private boolean cachedBucketNearby;
    private boolean cachedWaterZone;
    private int searchTicks;
    private int takeTicks = -1;
    private boolean succeeded;
    private LivingEntity target;
    private ItemEntity bucketCandidate;
    private BlockPos waterPos;
    private final BlockPos.MutableBlockPos scanPos = new BlockPos.MutableBlockPos();

    public EndermanWaterBucketGoal(Enderman enderman) {
        this.enderman = enderman;
        this.level = enderman.level();
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        if (this.enderman.isPassenger()) {
            return false;
        }
        LivingEntity current = this.enderman.getTarget();
        return current != null
                && current.isAlive()
                && targetInWaterZone(current)
                && bucketNearby();
    }

    private boolean bucketNearby() {
        if (this.canUseBucketScanCooldown > 0) {
            this.canUseBucketScanCooldown--;
        } else {
            this.canUseBucketScanCooldown = BUCKET_SCAN_INTERVAL;
            this.cachedBucketNearby = findBucketCandidate() != null;
        }
        return this.cachedBucketNearby;
    }

    private boolean targetInWaterZone(LivingEntity target) {
        if (target.isInWater()) {
            return true;
        }

        if (this.level.getFluidState(target.blockPosition()).is(FluidTags.WATER)) {
            return true;
        }
        if (this.waterZoneScanCooldown > 0) {
            this.waterZoneScanCooldown--;
        } else {
            this.waterZoneScanCooldown = WATER_ZONE_SCAN_INTERVAL;
            this.cachedWaterZone = hasWaterNear(target);
        }
        return this.cachedWaterZone;
    }

    private boolean hasWaterNear(LivingEntity target) {
        BlockPos center = target.blockPosition();
        for (int dx = -WATER_ZONE_SCAN_RADIUS; dx <= WATER_ZONE_SCAN_RADIUS; dx++) {
            for (int dy = -WATER_ZONE_SCAN_RADIUS; dy <= WATER_ZONE_SCAN_RADIUS; dy++) {
                for (int dz = -WATER_ZONE_SCAN_RADIUS; dz <= WATER_ZONE_SCAN_RADIUS; dz++) {
                    this.scanPos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (this.level.getFluidState(this.scanPos).is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.succeeded
                && this.searchTicks < MAX_SEARCH_TICKS
                && this.target != null
                && this.enderman.getTarget() == this.target
                && this.target.isAlive()
                && targetInWaterZone(this.target);
    }

    @Override
    public void start() {
        this.target = this.enderman.getTarget();
        this.repath.reset();
        this.searchTicks = 0;
        this.takeTicks = -1;
        this.succeeded = false;
        this.scanCooldown = 0;
        this.waterScanCooldown = 0;
        this.bucketCandidate = null;
        this.waterPos = null;
    }

    @Override
    public void stop() {
        this.bucketCandidate = null;
        this.waterPos = null;
        this.target = null;
        this.takeTicks = -1;
        this.enderman.getNavigation().stop();
        this.repath.reset();
        this.cooldown = this.succeeded ? SUCCESS_COOLDOWN_TICKS : COOLDOWN_TICKS;
    }

    @Override
    public void tick() {
        this.searchTicks++;

        if (this.takeTicks >= 0) {
            this.tickTake();
            return;
        }

        if (this.bucketCandidate == null && this.scanCooldown-- <= 0) {
            this.scanCooldown = BUCKET_SCAN_INTERVAL;
            this.bucketCandidate = findBucketCandidate();
            this.waterPos = null;
        }

        if (this.bucketCandidate != null && !isValidBucket(this.bucketCandidate)) {
            this.bucketCandidate = null;
            this.waterPos = null;
            this.enderman.getNavigation().stop();
            this.repath.reset();
            return;
        }

        if (this.bucketCandidate == null) {

            if (this.target != null) {
                var navigation = this.enderman.getNavigation();
                if (navigation.isDone()
                        && this.repath.shouldRepath(
                                this.target, this.enderman.level().getGameTime(), navigation)) {
                    navigation.moveTo(this.target, 1.0D);
                }
            }
            return;
        }

        if (this.waterPos == null && this.waterScanCooldown-- <= 0) {
            this.waterScanCooldown = WATER_SCAN_INTERVAL;
            this.waterPos = findWaterSource();
        }

        this.approachBucket();
    }

    private void approachBucket() {
        ItemEntity bucket = this.bucketCandidate;
        if (bucket == null) {
            return;
        }

        this.enderman.getLookControl().setLookAt(bucket, 30.0F, 30.0F);
        double distSqr = this.enderman.distanceToSqr(bucket);
        if (distSqr > REACH_DIST_SQR) {
            var navigation = this.enderman.getNavigation();
            if (navigation.isDone()
                    && this.repath.shouldRepath(
                            bucket, this.enderman.level().getGameTime(), navigation)) {
                navigation.moveTo(bucket.getX(), bucket.getY(), bucket.getZ(), 1.0D);
            }
            return;
        }

        this.enderman.getNavigation().stop();
        this.repath.reset();
        if (this.waterPos == null) {
            return;
        }
        this.takeTicks = TAKE_WINDUP_TICKS;
        this.enderman.swingForAttack(InteractionHand.MAIN_HAND);
    }

    private void tickTake() {
        ItemEntity bucket = this.bucketCandidate;
        if (bucket == null || !isValidBucket(bucket)) {
            this.takeTicks = -1;
            this.enderman.getNavigation().stop();
            return;
        }

        this.enderman.getLookControl().setLookAt(bucket, 30.0F, 30.0F);
        this.takeTicks--;
        if (this.takeTicks % SWING_EVERY_TICKS == 0) {
            this.enderman.swingForAttack(InteractionHand.MAIN_HAND);
        }
        if (this.takeTicks <= 0) {
            this.takeTicks = -1;
            this.executeBucketOperation();
        }
    }

    private ItemEntity findBucketCandidate() {
        List<ItemEntity> entities = this.bucketQuery.find(
                this.level,
                this.enderman.getBoundingBox().inflate(BUCKET_SEARCH_RADIUS + 1),
                entity -> entity.isAlive()
                        && !entity.hasPickUpDelay()
                        && entity.getItem().is(Items.BUCKET)
        );
        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;
        double maxDistSqr = BUCKET_SEARCH_RADIUS * BUCKET_SEARCH_RADIUS + 4.0;
        for (ItemEntity entity : entities) {
            double dist = entity.distanceToSqr(this.enderman);
            if (dist <= maxDistSqr && dist < bestDist) {
                bestDist = dist;
                best = entity;
            }
        }
        return best;
    }

    private boolean isValidBucket(ItemEntity entity) {
        return entity.isAlive()
                && !entity.isRemoved()
                && !entity.hasPickUpDelay()
                && entity.getItem().is(Items.BUCKET)
                && entity.distanceToSqr(this.enderman) <= BUCKET_SEARCH_RADIUS * BUCKET_SEARCH_RADIUS + 4.0;
    }

    private BlockPos findWaterSource() {
        BlockPos start = findNearbyWater();
        if (start == null) {
            return null;
        }
        this.scanPos.set(start);
        for (int step = 0; step < MAX_CLIMB_STEPS; step++) {
            FluidState fluid = this.level.getFluidState(this.scanPos);
            if (!fluid.is(FluidTags.WATER)) {
                return null;
            }
            if (fluid.isSource()) {
                return this.scanPos.immutable();
            }
            int amount = fluid.getAmount();
            if (amount >= 8) {
                this.scanPos.move(Direction.UP);
                FluidState above = this.level.getFluidState(this.scanPos);
                if (!above.is(FluidTags.WATER)) {
                    return null;
                }
                if (above.isSource()) {
                    return this.scanPos.immutable();
                }
                continue;
            }
            Direction bestDir = null;
            int bestAmount = amount;
            boolean bestIsSource = false;
            for (Direction dir : CLIMB_DIRECTIONS) {
                this.scanPos.move(dir);
                FluidState neighbor = this.level.getFluidState(this.scanPos);
                this.scanPos.move(dir.getOpposite());
                if (!neighbor.is(FluidTags.WATER)) {
                    continue;
                }
                if (neighbor.isSource()) {
                    bestDir = dir;
                    bestIsSource = true;
                    break;
                }
                int neighborAmount = neighbor.getAmount();
                if (neighborAmount > bestAmount) {
                    bestAmount = neighborAmount;
                    bestDir = dir;
                }
            }
            if (bestDir == null) {
                return null;
            }
            this.scanPos.move(bestDir);
            if (bestIsSource) {
                return this.scanPos.immutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyWater() {
        BlockPos center = this.target.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -WATER_SCAN_RADIUS; dx <= WATER_SCAN_RADIUS; dx++) {
            for (int dy = -WATER_SCAN_RADIUS; dy <= WATER_SCAN_RADIUS; dy++) {
                for (int dz = -WATER_SCAN_RADIUS; dz <= WATER_SCAN_RADIUS; dz++) {
                    this.scanPos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (this.level.getFluidState(this.scanPos).is(FluidTags.WATER)) {
                        double dist = this.scanPos.distSqr(center);
                        if (dist < bestDist) {
                            bestDist = dist;
                            best = this.scanPos.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    private void executeBucketOperation() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity current = this.enderman.getTarget();
        if (current == null || !current.isAlive() || !targetInWaterZone(current)) {
            return;
        }

        ItemEntity bucket = this.bucketCandidate;
        ItemStack stack = bucket.getItem();
        if (!stack.is(Items.BUCKET) || stack.isEmpty()) {
            this.bucketCandidate = null;
            this.waterPos = null;
            return;
        }

        FluidState fluid = this.level.getFluidState(this.waterPos);
        if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) {
            this.waterPos = null;
            return;
        }

        ItemStack taken = stack.split(1);
        if (stack.isEmpty()) {
            bucket.discard();
        } else {
            bucket.setItem(stack);
        }

        this.level.setBlock(this.waterPos, Blocks.AIR.defaultBlockState(), 3);

        ItemEntity dropped = this.enderman.spawnAtLocation(
                serverLevel, new ItemStack(Items.WATER_BUCKET), 0.4F);
        if (dropped != null) {
            Vec3 away = this.enderman.position().subtract(bucket.position());
            if (away.lengthSqr() < 1.0E-4) {
                away = this.enderman.getLookAngle().scale(-1.0);
            }
            away = new Vec3(away.x, 0.0, away.z).normalize().scale(0.35);
            dropped.setDeltaMovement(away.x, 0.3, away.z);
        }

        this.succeeded = true;
        this.bucketCandidate = null;
        this.waterPos = null;
    }
}
