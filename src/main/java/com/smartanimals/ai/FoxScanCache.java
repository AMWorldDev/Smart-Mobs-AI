package com.smartanimals.ai;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class FoxScanCache {

    private static final int SCAN_INTERVAL_TICKS = 10;

    private static final Map<Level, Scan> SCANS = new WeakHashMap<>();

    private FoxScanCache() {
    }

    public static List<? extends Fox> foxes(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return List.of();
        }
        Scan scan = SCANS.computeIfAbsent(level, l -> new Scan());
        long now = level.getGameTime();
        if (now - scan.lastScanGameTime >= SCAN_INTERVAL_TICKS) {
            scan.lastScanGameTime = now;
            scan.foxes = serverLevel.getEntities(
                    EntityTypeTest.forClass(Fox.class), Fox::isAlive);
        }
        return scan.foxes;
    }

    private static final class Scan {
        private long lastScanGameTime = Long.MIN_VALUE;
        private List<? extends Fox> foxes = List.of();
    }
}
