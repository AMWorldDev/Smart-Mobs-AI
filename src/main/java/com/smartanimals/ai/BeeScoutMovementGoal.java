package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.bee.Bee;

import java.util.EnumSet;

public final class BeeScoutMovementGoal extends Goal {
    private static final int SCOUT = 2;
    private static final int OUTBOUND = 1;
    private static final int RETURNING = 2;
    private final Bee bee;
    private long nextPathTick;

    public BeeScoutMovementGoal(Bee bee) {
        this.bee = bee;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!eligible()) return false;
        BeeScoutData data = (BeeScoutData) bee;
        if (data.smartAnimals$getRole() == SCOUT) {
            boolean scouting = data.smartAnimals$getScoutPhase() == OUTBOUND
                    || data.smartAnimals$getScoutPhase() == RETURNING
                    || data.smartAnimals$getScoutPhase() == 3;
            return scouting
                    ? destination() != null
                    : BeeScoutSystem.hasActiveTerritory(bee)
                    && !BeeScoutSystem.isInActiveTerritory(bee);
        }
        return data.smartAnimals$getRole() == 1
                && BeeScoutSystem.hasActiveTerritory(bee)
                && !BeeScoutSystem.isInActiveTerritory(bee);
    }

    @Override
    public boolean canContinueToUse() {
        if (!eligible()) return false;
        BeeScoutData data = (BeeScoutData) bee;
        if (data.smartAnimals$getRole() == SCOUT) {
            boolean scouting = data.smartAnimals$getScoutPhase() == OUTBOUND
                    || data.smartAnimals$getScoutPhase() == RETURNING
                    || data.smartAnimals$getScoutPhase() == 3;
            return scouting
                    ? destination() != null
                    : BeeScoutSystem.hasActiveTerritory(bee)
                    && !BeeScoutSystem.isInActiveTerritory(bee);
        }
        return data.smartAnimals$getRole() == 1
                && BeeScoutSystem.hasActiveTerritory(bee)
                && !BeeScoutSystem.isInActiveTerritory(bee);
    }

    @Override
    public void start() {
        nextPathTick = 0L;
        moveToDestination();
    }

    @Override
    public void tick() {
        BeeScoutData data = (BeeScoutData) bee;
        if (data.smartAnimals$getRole() == SCOUT
                && data.smartAnimals$getScoutPhase() == OUTBOUND
                && bee.level().getGameTime() >= data.smartAnimals$getScoutDeadline()) {
            data.smartAnimals$setScoutPhase(3);
            bee.getNavigation().stop();
        }
        if (data.smartAnimals$getRole() == SCOUT
                && data.smartAnimals$getScoutPhase() == OUTBOUND
                && atDestination()) {
            data.smartAnimals$setScoutPhase(RETURNING);
            bee.getNavigation().stop();
        } else if (data.smartAnimals$getRole() == SCOUT
                && (data.smartAnimals$getScoutPhase() == RETURNING
                || data.smartAnimals$getScoutPhase() == 3)
                && atDestination()) {
            BeeScoutSystem.reportScout(bee);
            bee.getNavigation().stop();
            return;
        }

        if (data.smartAnimals$getScoutPhase() == 0
                && BeeScoutSystem.hasActiveTerritory(bee)
                && atDestination()) {
            BlockPos flower = BeeScoutSystem.getTerritory(bee);
            if (flower != null) bee.setSavedFlowerPos(flower);
            bee.getNavigation().stop();
            return;
        }

        if (bee.tickCount >= nextPathTick && bee.getNavigation().isDone()) {
            moveToDestination();
        }
    }

    @Override
    public void stop() {
        bee.getNavigation().stop();
    }

    private boolean eligible() {
        return bee.isAlive()
                && !bee.isAngry()
                && !bee.hasNectar()
                && !bee.isBaby()
                && !bee.level().isRaining();
    }

    private boolean atDestination() {
        BlockPos target = destination();
        return target == null || bee.distanceToSqr(
                target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D
        ) <= 9.0D;
    }

    private BlockPos destination() {
        BeeScoutData data = (BeeScoutData) bee;
        if (data.smartAnimals$getRole() == SCOUT
                && (data.smartAnimals$getScoutPhase() == RETURNING
                || data.smartAnimals$getScoutPhase() == 3)) {
            return BlockPos.of(data.smartAnimals$getHivePos());
        }
        if (data.smartAnimals$getRole() == SCOUT
                && data.smartAnimals$getScoutPhase() == OUTBOUND) {
            return BlockPos.of(data.smartAnimals$getScoutTarget());
        }
        return BeeScoutSystem.getTerritory(bee);
    }

    private void moveToDestination() {
        BlockPos target = destination();
        if (target != null) {
            bee.getNavigation().moveTo(
                    target.getX() + 0.5D,
                    target.getY() + 0.5D,
                    target.getZ() + 0.5D,
                    1.0D
            );
            nextPathTick = bee.tickCount + 40L;
        }
    }
}
