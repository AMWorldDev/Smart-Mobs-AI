package com.smartanimals.util;

import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class EscapeMessageSettings {

    public static final int DEFAULT_MOB_PERCENT = 60;
    public static final int PERCENT_TOTAL = 100;

    private static volatile int defaultMobPercent = DEFAULT_MOB_PERCENT;

    private static final Map<UUID, Integer> PER_PLAYER = new ConcurrentHashMap<>();

    private EscapeMessageSettings() {
    }

    public static void setDefaultMobPercent(int percent) {
        defaultMobPercent = clamp(percent);
    }

    private static int getMobPercent(ServerPlayer player) {
        if (player == null) {
            return defaultMobPercent;
        }
        Integer own = PER_PLAYER.get(player.getUUID());
        return own != null ? own : defaultMobPercent;
    }

    public static void setMobPercent(ServerPlayer player, int percent) {
        if (player != null) {
            PER_PLAYER.put(player.getUUID(), clamp(percent));
        }
    }

    public static void forgetPlayer(UUID playerId) {
        PER_PLAYER.remove(playerId);
    }

    public static void resetToDefaults() {
        defaultMobPercent = DEFAULT_MOB_PERCENT;
        PER_PLAYER.clear();
    }

    public static boolean rollIsMobVoice(ServerPlayer player, Random random) {
        int percent = getMobPercent(player);
        if (percent <= 0) {
            return false;
        }
        if (percent >= PERCENT_TOTAL) {
            return true;
        }
        return random.nextInt(PERCENT_TOTAL) < percent;
    }

    private static int clamp(int percent) {
        return Math.max(0, Math.min(PERCENT_TOTAL, percent));
    }
}
