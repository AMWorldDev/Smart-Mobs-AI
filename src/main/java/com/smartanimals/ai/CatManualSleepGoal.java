package com.smartanimals.ai;

import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class CatManualSleepGoal extends Goal {

    private final Cat cat;

    private int sleepTime;

    private static final int MIN_SLEEP_TIME = 1200;
    private static final int MAX_SLEEP_TIME = 2400;

    public CatManualSleepGoal(Cat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.CAT_CHEST_PERCH)) {
            return false;
        }
        return CatManualSleep.isRequested(this.cat);
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.CAT_CHEST_PERCH)) {
            return false;
        }
        if (!this.cat.isAlive()) {
            return false;
        }

        if (this.cat.hurtTime > 0) {
            return false;
        }
        if (!CatManualSleep.isRequested(this.cat)) {
            return false;
        }
        return this.sleepTime > 0;
    }

    @Override
    public void start() {
        this.sleepTime = MIN_SLEEP_TIME + this.cat.getRandom().nextInt(MAX_SLEEP_TIME - MIN_SLEEP_TIME);
        this.cat.getNavigation().stop();
        com.smartanimals.network.CatSleepSyncS2C.sendToTracking(this.cat, true, true);
    }

    @Override
    public void stop() {
        CatManualSleep.clear(this.cat);
        com.smartanimals.network.CatSleepSyncS2C.sendToTracking(this.cat, false, true);
        this.cat.getNavigation().stop();
    }

    @Override
    public void tick() {
        this.cat.getNavigation().stop();
        this.sleepTime--;
    }
}
