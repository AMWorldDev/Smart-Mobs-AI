package com.smartanimals.ai;

import java.util.Arrays;

final class TrapdoorScanOffsets {
    static final long[] VALUES = create();

    private TrapdoorScanOffsets() {
    }

    static int x(long offset) {
        return (int) ((offset >>> 16) & 0xFFL) - TrapdoorAwareness.DETECTION_RADIUS;
    }

    static int y(long offset) {
        return (int) ((offset >>> 8) & 0xFFL) - TrapdoorAwareness.DETECTION_RADIUS;
    }

    static int z(long offset) {
        return (int) (offset & 0xFFL) - TrapdoorAwareness.DETECTION_RADIUS;
    }

    static int distanceSquared(long offset) {
        return (int) (offset >>> 32);
    }

    private static long[] create() {
        int radius = TrapdoorAwareness.DETECTION_RADIUS;
        long[] offsets = new long[(radius * 2 + 1) * (radius * 2 + 1) * (radius * 2 + 1)];
        int index = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int distanceSquared = dx * dx + dy * dy + dz * dz;
                    if (distanceSquared > radius * radius) {
                        continue;
                    }
                    offsets[index++] = ((long) distanceSquared << 32)
                            | ((long) (dx + radius) << 16)
                            | ((long) (dy + radius) << 8)
                            | (dz + radius);
                }
            }
        }
        offsets = Arrays.copyOf(offsets, index);
        Arrays.sort(offsets);
        return offsets;
    }
}
