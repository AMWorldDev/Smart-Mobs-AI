package com.smartanimals.ai.panic;

import java.util.List;

public final class CrowdBounds {

    public static final int COMPACT = 0;
    public static final int REJECT_SPAN = 1;
    public static final int REJECT_CENTROID = 2;

    public record Result(
            double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ,
            double centerX, double centerY, double centerZ,
            int rejection
    ) {
        public boolean compact() {
            return rejection == COMPACT;
        }
    }

    private CrowdBounds() {
    }

    public static Result bounds(List<CrowdRect> rects) {
        return of(rects, Double.MAX_VALUE, Double.MAX_VALUE);
    }

    public static Result of(List<CrowdRect> rects, double maxExtent, double maxCenterDistance) {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        double cx = 0.0D, cy = 0.0D, cz = 0.0D;
        for (CrowdRect rect : rects) {
            minX = Math.min(minX, rect.minX());
            minY = Math.min(minY, rect.minY());
            minZ = Math.min(minZ, rect.minZ());
            maxX = Math.max(maxX, rect.maxX());
            maxY = Math.max(maxY, rect.maxY());
            maxZ = Math.max(maxZ, rect.maxZ());
            cx += rect.centerX();
            cy += rect.centerY();
            cz += rect.centerZ();
        }
        double inv = 1.0D / rects.size();
        cx *= inv;
        cy *= inv;
        cz *= inv;

        int rejection = COMPACT;
        if (maxX - minX > maxExtent || maxZ - minZ > maxExtent) {
            rejection = REJECT_SPAN;
        } else {
            double maxDistSq = maxCenterDistance * maxCenterDistance;
            for (CrowdRect rect : rects) {
                double dx = rect.centerX() - cx;
                double dy = rect.centerY() - cy;
                double dz = rect.centerZ() - cz;
                if (dx * dx + dy * dy + dz * dz > maxDistSq) {
                    rejection = REJECT_CENTROID;
                    break;
                }
            }
        }
        return new Result(minX, minY, minZ, maxX, maxY, maxZ, cx, cy, cz, rejection);
    }
}