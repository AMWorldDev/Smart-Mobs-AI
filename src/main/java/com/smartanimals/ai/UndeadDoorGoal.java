package com.smartanimals.ai;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public class UndeadDoorGoal extends Goal {

    private static final double TARGET_NEAR = 1.5D;
    private static final double TARGET_NEAR_SQR = TARGET_NEAR * TARGET_NEAR;

    private static final double DOOR_RADIUS = 2.0D;
    private static final double DOOR_RADIUS_SQR = DOOR_RADIUS * DOOR_RADIUS;

    private static final long OPEN_DOOR_COOLDOWN_TICKS = 200L;

    private static final long DOOR_SCAN_TTL_TICKS = 20L;

    private final Monster mob;
    private final Map<BlockPos, Long> doorCooldowns = new HashMap<>();

    private BlockPos doorScanCache;
    private long doorScanCacheTime = Long.MIN_VALUE;

    public UndeadDoorGoal(Monster mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!Mechanics.enabled(Mechanic.UNDEAD_DOORS)
                || !(mob.level() instanceof ServerLevel)) {
            return false;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || mob.distanceToSqr(target) <= TARGET_NEAR_SQR) {
            return false;
        }
        BlockPos door = cachedClosedDoor();
        if (door == null || isOnCooldown(door)) {
            return false;
        }
        BlockState state = mob.level().getBlockState(door);
        if (!DoorBlock.isWoodenDoor(state)) {
            return false;
        }

        boolean doorAlongX = state.getValue(DoorBlock.FACING).getAxis() == Direction.Axis.X;
        int mobSide = passageSide(
                mob.getX() - (door.getX() + 0.5D),
                mob.getZ() - (door.getZ() + 0.5D),
                doorAlongX);
        int targetSide = passageSide(
                target.getX() - (door.getX() + 0.5D),
                target.getZ() - (door.getZ() + 0.5D),
                doorAlongX);
        if (mobSide != 0 && targetSide != 0 && mobSide == targetSide) {
            return false;
        }
        openWoodenDoor(door, state);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void stop() {
        doorScanCache = null;
        doorScanCacheTime = Long.MIN_VALUE;
    }

    private void openWoodenDoor(BlockPos door, BlockState state) {
        Level level = mob.level();
        if (state.getValue(DoorBlock.OPEN)) {
            return;
        }
        mob.getLookControl().setLookAt(
                door.getX() + 0.5D, door.getY() + 0.5D, door.getZ() + 0.5D);
        mob.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        ((DoorBlock) state.getBlock()).setOpen(mob, level, state, door, true);
        cooldown(door, OPEN_DOOR_COOLDOWN_TICKS);
        Mechanics.witness(mob, Mechanic.UNDEAD_DOORS);
    }

    private BlockPos cachedClosedDoor() {
        long now = mob.level().getGameTime();
        if (doorScanCacheTime != Long.MIN_VALUE
                && now - doorScanCacheTime < DOOR_SCAN_TTL_TICKS) {
            if (doorScanCache == null) {
                return null;
            }
            if (mob.level().isLoaded(doorScanCache)) {
                BlockState state = mob.level().getBlockState(doorScanCache);
                if (state.getBlock() instanceof DoorBlock
                        && !state.getValue(DoorBlock.OPEN)
                        && mob.distanceToSqr(
                                doorScanCache.getX() + 0.5D,
                                doorScanCache.getY(),
                                doorScanCache.getZ() + 0.5D) <= DOOR_RADIUS_SQR) {
                    return doorScanCache;
                }
            }
        }
        doorScanCache = findClosedDoor();
        doorScanCacheTime = now;
        return doorScanCache;
    }

    private BlockPos findClosedDoor() {
        BlockPos origin = mob.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    cursor.setWithOffset(origin, dx, dy, dz);
                    if (!mob.level().isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = mob.level().getBlockState(cursor);
                    if (!(state.getBlock() instanceof DoorBlock)
                            || state.getValue(DoorBlock.OPEN)) {
                        continue;
                    }
                    double dist = mob.distanceToSqr(
                            cursor.getX() + 0.5D, cursor.getY(), cursor.getZ() + 0.5D);
                    if (dist < bestDist && dist <= DOOR_RADIUS_SQR) {
                        bestDist = dist;
                        best = cursor.immutable();
                    }
                }
            }
        }
        if (best == null) {
            return null;
        }
        BlockState state = mob.level().getBlockState(best);
        return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? best.below() : best;
    }

    private boolean isOnCooldown(BlockPos door) {
        Long until = doorCooldowns.get(door);
        if (until == null) {
            return false;
        }
        if (mob.level().getGameTime() >= until) {
            doorCooldowns.remove(door);
            return false;
        }
        return true;
    }

    private void cooldown(BlockPos door, long ticks) {
        if (doorCooldowns.size() > 16) {
            long now = mob.level().getGameTime();
            doorCooldowns.values().removeIf(entry -> now >= entry);
        }
        doorCooldowns.put(door, mob.level().getGameTime() + ticks);
    }

    static int passageSide(double relX, double relZ, boolean alongX) {
        double along = alongX ? relX : relZ;
        if (along > 0.05D) {
            return 1;
        }
        return along < -0.05D ? -1 : 0;
    }
}
