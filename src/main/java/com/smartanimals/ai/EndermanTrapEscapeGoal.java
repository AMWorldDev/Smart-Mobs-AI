package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class EndermanTrapEscapeGoal extends Goal {

    private static final int COOLDOWN_TICKS = 80;
    private static final int SCAN_INTERVAL = 10;
    private static final double MAX_TARGET_DIST_SQ = 1024.0;
    private static final double FLEE_DIST_SQ = 100.0;
    private static final double VERTICAL_REACH = 2.6;
    private static final int ENCLOSURE_SOLID = 4;
    private static final int SETBLOCK_FLAGS = 2;

    private static final Direction[] HORIZONTAL = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    private final Enderman enderman;
    private final Level level;

    private int cooldown;
    private int scanCooldown;
    private boolean done;
    private LivingEntity target;
    private BlockPos breakPos;
    private boolean overheadMode;
    private List<BlockPos> overheadBreaks;

    public EndermanTrapEscapeGoal(Enderman enderman) {
        this.enderman = enderman;
        this.level = enderman.level();
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (this.level.isClientSide()) {
            return false;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        if (this.scanCooldown > 0) {
            this.scanCooldown--;
            return false;
        }
        this.scanCooldown = SCAN_INTERVAL;
        LivingEntity current = this.enderman.getTarget();
        if (current == null || !current.isAlive() || this.enderman.isPassenger()) {
            return false;
        }
        if (current.distanceToSqr(this.enderman) > MAX_TARGET_DIST_SQ) {
            return false;
        }
        boolean elevated = current.getY() - this.enderman.getY() > VERTICAL_REACH;
        boolean trapped = isTrapped(current);
        boolean fleeing = horizontalDistSqr(current) > FLEE_DIST_SQ;
        boolean overhead = !trapped && hasLowCeiling(current);
        if (!trapped && !overhead && !fleeing) {
            return false;
        }
        this.target = current;
        this.overheadMode = overhead;
        this.breakPos = trapped ? findBreakPos(current, elevated) : null;
        this.overheadBreaks = overhead ? findOverheadBreaks(current) : null;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.done;
    }

    @Override
    public void start() {
        this.done = false;
    }

    @Override
    public void stop() {
        this.target = null;
        this.breakPos = null;
        this.overheadMode = false;
        this.overheadBreaks = null;
        this.cooldown = COOLDOWN_TICKS;
    }

    @Override
    public void tick() {
        if (this.done) {
            return;
        }
        this.done = true;

        if (this.overheadMode && this.overheadBreaks != null) {
            boolean took = false;
            for (BlockPos pos : this.overheadBreaks) {
                BlockState broken = this.level.getBlockState(pos);
                this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), SETBLOCK_FLAGS);
                if (!took && this.enderman.getCarriedBlock() == null
                        && broken.is(BlockTags.ENDERMAN_HOLDABLE)) {
                    this.enderman.setCarriedBlock(broken.getBlock().defaultBlockState());
                    took = true;
                }
            }
        } else if (this.breakPos != null) {
            BlockState broken = this.level.getBlockState(this.breakPos);
            this.level.setBlock(this.breakPos, Blocks.AIR.defaultBlockState(), SETBLOCK_FLAGS);
            if (this.enderman.getCarriedBlock() == null && broken.is(BlockTags.ENDERMAN_HOLDABLE)) {
                this.enderman.setCarriedBlock(broken.getBlock().defaultBlockState());
            }
        }

        if (this.target != null) {
            teleportBehindTarget(this.target);
        }
    }

    private boolean hasLowCeiling(LivingEntity t) {
        return isSolid(t.blockPosition().above(2));
    }

    private List<BlockPos> findOverheadBreaks(LivingEntity t) {
        List<BlockPos> positions = new ArrayList<>();
        BlockPos feet = t.blockPosition();
        for (int dy = 2; dy <= 5; dy++) {
            BlockPos pos = feet.above(dy);
            if (!isBreakable(pos)) {
                break;
            }
            positions.add(pos);
        }
        return positions;
    }

    private boolean isTrapped(LivingEntity t) {
        double dy = t.getY() - this.enderman.getY();
        if (dy > VERTICAL_REACH && horizontalDistSqr(t) < 36.0) {
            return true;
        }
        return countSolidAround(t) >= ENCLOSURE_SOLID;
    }

    private double horizontalDistSqr(LivingEntity t) {
        double dx = t.getX() - this.enderman.getX();
        double dz = t.getZ() - this.enderman.getZ();
        return dx * dx + dz * dz;
    }

    private int countSolidAround(LivingEntity t) {
        BlockPos feet = t.blockPosition();
        int count = 0;
        for (Direction dir : HORIZONTAL) {
            count += isSolid(feet.relative(dir)) ? 1 : 0;
            count += isSolid(feet.above().relative(dir)) ? 1 : 0;
        }
        count += isSolid(feet.above(2)) ? 1 : 0;
        count += isSolid(feet.below()) ? 1 : 0;
        return count;
    }

    private boolean isSolid(BlockPos pos) {
        return this.level.getBlockState(pos).isSolidRender();
    }

    private BlockPos findBreakPos(LivingEntity t, boolean elevated) {
        BlockPos feet = t.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos origin = this.enderman.blockPosition();

        for (int dy = 0; dy <= 1; dy++) {
            for (Direction dir : HORIZONTAL) {
                BlockPos pos = feet.above(dy).relative(dir);
                if (isBreakable(pos)) {
                    double dist = pos.distSqr(origin);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = pos;
                    }
                }
            }
        }
        BlockPos[] extra = elevated ? new BlockPos[]{feet.above(2), feet.below()}
                : new BlockPos[]{feet.above(2)};
        for (BlockPos pos : extra) {
            if (isBreakable(pos)) {
                double dist = pos.distSqr(origin);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos;
                }
            }
        }
        return best == null ? null : best.immutable();
    }

    private boolean isBreakable(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        return state.getDestroySpeed(this.level, pos) >= 0.0F;
    }

    private void teleportBehindTarget(LivingEntity t) {
        Vec3 look = t.getViewVector(1.0F);
        double lx = look.x;
        double lz = look.z;
        double hLen = Math.sqrt(lx * lx + lz * lz);
        double bx;
        double bz;
        if (hLen > 1.0E-4) {
            bx = -lx / hLen;
            bz = -lz / hLen;
        } else {
            double dx = t.getX() - this.enderman.getX();
            double dz = t.getZ() - this.enderman.getZ();
            double dLen = Math.sqrt(dx * dx + dz * dz);
            if (dLen > 1.0E-4) {
                bx = dx / dLen;
                bz = dz / dLen;
            } else {
                bx = 0.0;
                bz = 1.0;
            }
        }

        BlockPos feet = t.blockPosition();
        List<BlockPos> candidates = new ArrayList<>();
        for (double dist : new double[]{1.6, 2.6}) {
            int x = (int) Math.floor(t.getX() + bx * dist);
            int z = (int) Math.floor(t.getZ() + bz * dist);
            candidates.add(new BlockPos(x, feet.getY(), z));
            candidates.add(new BlockPos(x, feet.getY() + 1, z));
        }
        for (Direction dir : HORIZONTAL) {
            BlockPos rel = feet.relative(dir);
            candidates.add(rel);
            candidates.add(rel.above());
        }
        candidates.add(feet);
        candidates.add(feet.above());
        candidates.sort((a, b) -> Double.compare(
                behindScore(b, t, bx, bz), behindScore(a, t, bx, bz)));

        for (BlockPos pos : candidates) {
            if (this.breakPos != null && pos.equals(this.breakPos)) {
                continue;
            }
            if (tryTeleport(pos)) {
                return;
            }
        }
        if (this.breakPos != null) {
            this.enderman.teleport(
                    this.breakPos.getX() + 0.5,
                    this.breakPos.getY(),
                    this.breakPos.getZ() + 0.5);
        }
    }

    private double behindScore(BlockPos pos, LivingEntity t, double bx, double bz) {
        double ox = pos.getX() + 0.5 - t.getX();
        double oz = pos.getZ() + 0.5 - t.getZ();
        return ox * bx + oz * bz;
    }

    private boolean tryTeleport(BlockPos pos) {
        AABB box = this.enderman.getBoundingBox().move(
                pos.getX() + 0.5 - this.enderman.getX(),
                pos.getY() - this.enderman.getY(),
                pos.getZ() + 0.5 - this.enderman.getZ());
        if (this.level.noBlockCollision(this.enderman, box)) {
            this.enderman.teleport(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            return true;
        }
        return false;
    }
}
