package com.smartanimals.ai.panic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CrowdSpatialIndex {

    private final double cellSize;
    private final Map<Long, List<CrowdRect>> cells = new HashMap<>();
    private int rectCount;

    public CrowdSpatialIndex(double cellSize) {
        if (cellSize <= 0.0D) {
            throw new IllegalArgumentException("cellSize must be positive");
        }
        this.cellSize = cellSize;
    }

    private long cellOf(double coord) {
        return (long) Math.floor(coord / cellSize);
    }

    private static long key(long cx, long cz) {
        return (cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    public void insert(CrowdRect rect) {
        long x0 = cellOf(rect.minX());
        long x1 = cellOf(rect.maxX());
        long z0 = cellOf(rect.minZ());
        long z1 = cellOf(rect.maxZ());
        for (long cx = x0; cx <= x1; cx++) {
            for (long cz = z0; cz <= z1; cz++) {
                cells.computeIfAbsent(key(cx, cz), k -> new ArrayList<>(2)).add(rect);
            }
        }
        rectCount++;
    }

    public void remove(CrowdRect rect) {
        long x0 = cellOf(rect.minX());
        long x1 = cellOf(rect.maxX());
        long z0 = cellOf(rect.minZ());
        long z1 = cellOf(rect.maxZ());
        boolean removed = false;
        for (long cx = x0; cx <= x1; cx++) {
            for (long cz = z0; cz <= z1; cz++) {
                long k = key(cx, cz);
                List<CrowdRect> bucket = cells.get(k);
                if (bucket == null) {
                    continue;
                }
                if (bucket.remove(rect)) {
                    removed = true;
                }
                if (bucket.isEmpty()) {
                    cells.remove(k);
                }
            }
        }
        if (removed) {
            rectCount--;
        }
    }

    public List<CrowdRect> query(CrowdRect area) {
        List<CrowdRect> result = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        query(area, result, seen);
        return result;
    }

    void query(CrowdRect area, List<CrowdRect> result, Set<Integer> seen) {
        result.clear();
        seen.clear();
        long x0 = cellOf(area.minX());
        long x1 = cellOf(area.maxX());
        long z0 = cellOf(area.minZ());
        long z1 = cellOf(area.maxZ());
        for (long cx = x0; cx <= x1; cx++) {
            for (long cz = z0; cz <= z1; cz++) {
                List<CrowdRect> bucket = cells.get(key(cx, cz));
                if (bucket == null) {
                    continue;
                }
                for (CrowdRect rect : bucket) {
                    if (rect.entityId() != area.entityId() && seen.add(rect.entityId())) {
                        result.add(rect);
                    }
                }
            }
        }
    }

    public void clear() {
        cells.clear();
        rectCount = 0;
    }

    public int rectCount() {
        return rectCount;
    }

    public int cellCount() {
        return cells.size();
    }
}
