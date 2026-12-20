package com.smartanimals.ai;

import net.minecraft.world.entity.animal.equine.Horse;

public class HorseWildExploreGoal extends HorseExploreGoalBase {

    private static final int SEARCH_RADIUS = 10;
    private static final int MIN_DISTANCE = 4;

    private static final int MIN_EXPLORE_TIME = 60;
    private static final int MAX_EXPLORE_TIME = 120;

    private static final int MIN_COOLDOWN = 300;
    private static final int MAX_COOLDOWN = 650;

    private static final int CHANCE_PCT = 3;

    public HorseWildExploreGoal(
            Horse horse,
            double speed) {

        super(
                horse,
                speed,
                SEARCH_RADIUS,
                MIN_DISTANCE,
                MIN_EXPLORE_TIME,
                MAX_EXPLORE_TIME,
                MIN_COOLDOWN,
                MAX_COOLDOWN,
                CHANCE_PCT
        );
    }

    @Override
    protected boolean targetsTamed() {
        return false;
    }

    @Override
    protected boolean guardsVehicle() {
        return false;
    }
}
