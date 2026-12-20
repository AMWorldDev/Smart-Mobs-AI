package com.smartanimals.ai;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public final class PiglinBarterStats {

    private PiglinBarterStats() {
    }

    public static BarterStats getStats(
            ServerLevel level,
            Piglin piglin,
            Player player
    ) {

        if (piglin == null || player == null) {

            return new BarterStats();
        }

        return PiglinTradeData.get(level)
                .getStats(
                        piglin.getUUID(),
                        player.getUUID()
                );
    }

    public static List<String> getHistory(
            ServerLevel level,
            Piglin piglin,
            Player player
    ) {

        if (piglin == null || player == null) {

            return List.of();
        }

        return PiglinTradeData.get(level)
                .getHistory(
                        piglin.getUUID(),
                        player.getUUID()
                );
    }

    public static void recordPurchase(
            ServerLevel level,
            Piglin piglin,
            Player player,
            PiglinTradeReward reward,
            boolean bonus,
            boolean discounted,
            int raisePaid,
            int goldSpent,
            int trustAfter
    ) {

        if (piglin == null
                || player == null
                || reward == null) {

            return;
        }

        PiglinTradeData.get(level)
                .recordPurchase(
                        piglin.getUUID(),
                        player.getUUID(),
                        reward.getId(),
                        reward.getRarity(),
                        reward.isSilentBlade(),
                        bonus,
                        discounted,
                        raisePaid,
                        goldSpent,
                        trustAfter
                );
    }
}

