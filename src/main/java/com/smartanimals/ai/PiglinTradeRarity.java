package com.smartanimals.ai;

import net.minecraft.util.RandomSource;

public enum PiglinTradeRarity {

    COMMON(1, 3),
    UNCOMMON(2, 4),
    RARE(3, 5),
    VERY_RARE(5, 7),
    SILENT_BLADE(5, 7);

    private final int minRaise;
    private final int maxRaise;

    PiglinTradeRarity(int minRaise, int maxRaise) {
        this.minRaise = minRaise;
        this.maxRaise = maxRaise;
    }

    public int getMinRaise() {
        return minRaise;
    }

    public int getMaxRaise() {
        return maxRaise;
    }

    public int getRandomRaise(RandomSource random, int basePrice) {
        int priceCap = Math.max(1, basePrice / 4);
        int cappedMax = Math.min(maxRaise, priceCap);
        int cappedMin = Math.min(minRaise, cappedMax);

        if (cappedMin == cappedMax) {
            return cappedMin;
        }

        return random.nextInt(cappedMax - cappedMin + 1) + cappedMin;
    }

    public static PiglinTradeRarity fromReward(PiglinTradeReward reward) {
        return reward == null ? COMMON : reward.getRarity();
    }
}
