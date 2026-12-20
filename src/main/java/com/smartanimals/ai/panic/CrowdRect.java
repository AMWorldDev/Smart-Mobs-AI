package com.smartanimals.ai.panic;

public record CrowdRect(
        int entityId,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ
) {

    public double centerX() {
        return (minX + maxX) * 0.5D;
    }

    public double centerY() {
        return (minY + maxY) * 0.5D;
    }

    public double centerZ() {
        return (minZ + maxZ) * 0.5D;
    }

    public boolean intersectsXZ(CrowdRect other) {
        return minX < other.maxX && maxX > other.minX
                && minZ < other.maxZ && maxZ > other.minZ;
    }

    public double overlapX(CrowdRect other) {
        return Math.min(maxX, other.maxX) - Math.max(minX, other.minX);
    }

    public double overlapZ(CrowdRect other) {
        return Math.min(maxZ, other.maxZ) - Math.max(minZ, other.minZ);
    }

    public boolean yCompatible(CrowdRect other, double tolerance) {
        return Math.abs(centerY() - other.centerY()) <= tolerance;
    }

    public double centerDistSq(CrowdRect other) {
        double dx = centerX() - other.centerX();
        double dy = centerY() - other.centerY();
        double dz = centerZ() - other.centerZ();
        return dx * dx + dy * dy + dz * dz;
    }

    public boolean containsXZ(double x, double z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }
}