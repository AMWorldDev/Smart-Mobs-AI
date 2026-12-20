package com.smartanimals.ai;

import net.minecraft.world.entity.animal.equine.Horse;

public class HorseExploreGoal extends HorseExploreGoalBase {

    private static final int SEARCH_RADIUS = 12;
    private static final int MIN_DISTANCE = 5;

    private static final int MIN_EXPLORE_TIME = 80;
    private static final int MAX_EXPLORE_TIME = 160;

    private static final int MIN_COOLDOWN = 400;
    private static final int MAX_COOLDOWN = 800;

    private static final int CHANCE_PCT = 4;

    public HorseExploreGoal(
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
        return true;
    }

    @Override
    protected boolean guardsVehicle() {
        return true;
    }
}
