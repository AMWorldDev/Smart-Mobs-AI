package com.smartanimals.ai;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class BarterRewardTable {

    private static final BarterRewardTable INSTANCE =
            new BarterRewardTable();

    public static final double SILENT_BLADE_CHANCE =
            PiglinBarterSettings.SILENT_BLADE_CHANCE;

    private final List<PiglinTradeReward> rewards;

    private final double totalWeight;

    private final Map<String, PiglinTradeReward> byId;

    private BarterRewardTable() {

        this.rewards =
                PiglinTradeRandomizer.getRewards();

        double weight = 0.0D;

        Map<String, PiglinTradeReward> map =
                new HashMap<>();

        for (PiglinTradeReward reward :
                rewards) {

            if (reward == null) {

                continue;
            }

            String id =
                    reward.getId();

            if (!id.isEmpty()) {

                map.put(
                        id,
                        reward
                );
            }

            if (reward.isSilentBlade()
                    || reward.getItem() == Items.NETHERITE_SCRAP
                    || reward.getItem() == Items.ANCIENT_DEBRIS) {

                continue;
            }

            if (reward.getChance() > 0.0D) {

                weight +=
                        reward.getChance();
            }
        }

        this.totalWeight =
                weight;

        this.byId =
                Map.copyOf(map);
    }

    public static BarterRewardTable getInstance() {

        return INSTANCE;
    }

    public List<PiglinTradeReward> getRewards() {

        return rewards;
    }

    public double getTotalWeight() {

        return totalWeight;
    }

    public PiglinTradeReward getById(
            String id
    ) {

        if (id == null || id.isEmpty()) {

            return null;
        }

        return byId.get(id);
    }

    public Set<String> getExcludedUniqueIds(
            PiglinTradeData.TradeData[] trades
    ) {

        Set<String> excluded =
                new HashSet<>();

        if (trades == null) {

            return excluded;
        }

        for (PiglinTradeData.TradeData trade :
                trades) {

            if (trade == null) {

                continue;
            }

            String rewardId =
                    trade.getRewardId();

            PiglinTradeReward reward =
                    getById(rewardId);

            if (reward != null
                    && reward.isUnique()) {

                excluded.add(
                        reward.getId()
                );
            }
        }

        return excluded;
    }

    public PiglinTradeRarity getRarity(
            PiglinTradeReward reward
    ) {

        if (reward == null) {

            return null;
        }

        return reward.getRarity();
    }

    public PiglinTradeReward getRandomReward(
            RandomSource random,
            Set<String> excludedIds
    ) {
        return PiglinTradeRandomizer.getRandomReward(random, excludedIds, false, 0.0D);
    }

    public PiglinTradeReward getRandomReward(
            RandomSource random,
            Set<String> excludedIds,
            double trust
    ) {
        return PiglinTradeRandomizer.getRandomReward(random, excludedIds, false, trust);
    }

    PiglinTradeReward getSilentBlade() {

        for (PiglinTradeReward reward :
                rewards) {

            if (reward != null
                    && reward.isSilentBlade()) {

                return reward;
            }
        }

        return null;
    }
}

