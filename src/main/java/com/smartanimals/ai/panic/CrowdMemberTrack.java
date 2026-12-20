package com.smartanimals.ai.panic;

public final class CrowdMemberTrack {

    public record Params(
            double cellSize,
            double moveEpsilon,
            double structureMove,
            double teleportDistance
    ) {
    }

    private double x;
    private double y;
    private double z;
    private double anchorX;
    private double anchorY;
    private double anchorZ;
    private double refreshX;
    private double refreshY;
    private double refreshZ;
    private long cellX;
    private long cellZ;
    private boolean initialized;

    private boolean moved;
    private boolean drifted;
    private boolean structureMoved;
    private boolean teleported;
    private boolean cellChanged;

    public void sample(double nx, double ny, double nz, Params params) {
        if (!initialized) {
            initialized = true;
            x = anchorX = refreshX = nx;
            y = anchorY = refreshY = ny;
            z = anchorZ = refreshZ = nz;
            cellX = cell(nx, params.cellSize());
            cellZ = cell(nz, params.cellSize());
            return;
        }
        double dx = nx - x;
        double dy = ny - y;
        double dz = nz - z;
        double stepSq = dx * dx + dy * dy + dz * dz;
        moved = stepSq > params.moveEpsilon() * params.moveEpsilon();
        teleported = stepSq > params.teleportDistance() * params.teleportDistance();

        double ax = nx - anchorX;
        double ay = ny - anchorY;
        double az = nz - anchorZ;
        structureMoved = ax * ax + ay * ay + az * az >= params.structureMove() * params.structureMove();

        double rx = nx - refreshX;
        double ry = ny - refreshY;
        double rz = nz - refreshZ;
        drifted |= rx * rx + ry * ry + rz * rz > params.moveEpsilon() * params.moveEpsilon();

        long cx = cell(nx, params.cellSize());
        long cz = cell(nz, params.cellSize());
        cellChanged = cx != cellX || cz != cellZ;

        x = nx;
        y = ny;
        z = nz;
        cellX = cx;
        cellZ = cz;
    }

    public void reanchor() {
        anchorX = refreshX = x;
        anchorY = refreshY = y;
        anchorZ = refreshZ = z;
        structureMoved = false;
        teleported = false;
        cellChanged = false;
        drifted = false;
    }

    public void markRefreshed() {
        refreshX = x;
        refreshY = y;
        refreshZ = z;
        drifted = false;
    }

    public boolean moved() {
        return moved;
    }

    public boolean drifted() {
        return drifted;
    }

    public boolean needsStructure() {
        return structureMoved || teleported || cellChanged;
    }

    public boolean teleported() {
        return teleported;
    }

    private static long cell(double coord, double size) {
        return (long) Math.floor(coord / size);
    }
}