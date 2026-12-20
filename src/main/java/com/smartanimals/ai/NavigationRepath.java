package com.smartanimals.ai;

import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;

import java.util.Objects;

final class NavigationRepath<T> {
    private static final int REPATH_INTERVAL_TICKS = 10;

    private T target;
    private long nextRepathTick = Long.MIN_VALUE;

    boolean shouldRepath(T nextTarget, long gameTime, PathNavigation navigation) {
        Path path = navigation.getPath();
        return shouldRepath(
                nextTarget,
                gameTime,
                navigation.isDone() && path != null && path.canReach()
        );
    }

    boolean shouldRepath(T nextTarget, long gameTime) {
        return shouldRepath(nextTarget, gameTime, false);
    }

    boolean shouldRepath(T nextTarget, long gameTime, boolean completedReachablePath) {
        if (nextTarget == null) {
            return false;
        }
        if (!Objects.equals(this.target, nextTarget)
                || gameTime >= this.nextRepathTick
                || completedReachablePath) {
            this.target = nextTarget;
            this.nextRepathTick = gameTime + REPATH_INTERVAL_TICKS;
            return true;
        }
        return false;
    }

    void reset() {
        this.target = null;
        this.nextRepathTick = Long.MIN_VALUE;
    }
}
