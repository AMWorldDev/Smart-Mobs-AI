package com.smartanimals.config;

public final class PanicConfig {

    private PanicConfig() {
    }

    public static final boolean ENABLED = true;

    public static final double DETECTION_RADIUS = 4.0D;

    public static final float FEARLESS_ANIMAL_CHANCE = 0.03F;

    public static final double ESCAPE_DISTANCE = 12.0D;

    public static final double CREEPER_BOOST_SPEED = 1.35D;

    public static final float CREEPER_BLIND_SPOT_CHANCE = 0.05F;

    public static final double CREEPER_BLIND_SPOT_RANGE = 12.0D;

    public static final double CREEPER_LOOK_THRESHOLD = 0.55D;

    public static boolean isSupportedDifficulty(int difficultyOrdinal) {
        return difficultyOrdinal >= 0 && difficultyOrdinal <= 2;
    }
}
