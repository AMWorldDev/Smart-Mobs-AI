package com.smartanimals.ai;

final class TrapdoorAwarenessChance {
    static final double CHANCE = 0.10D;

    private TrapdoorAwarenessChance() {
    }

    static boolean isSuccessfulRoll(double roll) {
        return roll >= 0.0D && roll < CHANCE;
    }
}
