package com.smartanimals.ai.panic;

public final class PlayerIntentDetection {

    public record Params(
            double runSpeed,
            double towardDot,
            double lookDotThreshold,
            double stationarySpeed
    ) {
    }

    private record Sample(long tick, double x, double y, double z) {
    }

    private final Sample[] ring;
    private int head;
    private int count;

    private boolean hasVelocity;
    private double velocityX;
    private double velocityY;
    private double velocityZ;

    public PlayerIntentDetection(int capacity) {
        this.ring = new Sample[Math.max(2, capacity)];
    }

    public void addSample(long tick, double x, double y, double z) {
        if (count > 0 && newest().tick() == tick) {
            return;
        }
        ring[head] = new Sample(tick, x, y, z);
        head = (head + 1) % ring.length;
        if (count < ring.length) {
            count++;
        }
        updateVelocity();
    }

    private void updateVelocity() {
        if (!hasHistory()) {
            hasVelocity = false;
            return;
        }
        Sample a = oldest();
        Sample b = newest();
        double dt = b.tick() - a.tick();
        if (dt <= 0.0D) {
            hasVelocity = false;
            return;
        }
        hasVelocity = true;
        velocityX = (b.x - a.x) / dt;
        velocityY = (b.y - a.y) / dt;
        velocityZ = (b.z - a.z) / dt;
    }

    private Sample newest() {
        return ring[(head - 1 + ring.length) % ring.length];
    }

    private Sample oldest() {
        return ring[(head - count + ring.length) % ring.length];
    }

    public boolean hasHistory() {
        return count >= 2;
    }

    public double[] velocity() {
        return hasVelocity ? new double[]{velocityX, velocityY, velocityZ} : null;
    }

    public double speedXZ() {
        return hasVelocity ? Math.sqrt(velocityX * velocityX + velocityZ * velocityZ) : 0.0D;
    }

    public boolean trajectoryChanged(double angleThresholdRad) {
        if (count < 4) {
            return false;
        }
        Sample a = oldest();
        Sample mid = ring[(head - count / 2 + ring.length) % ring.length];
        Sample b = newest();
        double v1x = mid.x - a.x, v1z = mid.z - a.z;
        double v2x = b.x - mid.x, v2z = b.z - mid.z;
        double l1 = Math.sqrt(v1x * v1x + v1z * v1z);
        double l2 = Math.sqrt(v2x * v2x + v2z * v2z);
        if (l1 < 1.0E-4D || l2 < 1.0E-4D) {
            return false;
        }
        double dot = (v1x * v2x + v1z * v2z) / (l1 * l2);
        return Math.acos(Math.max(-1.0D, Math.min(1.0D, dot))) > angleThresholdRad;
    }

    public IntentState classify(
            double mobX, double mobZ,
            boolean closeProximity, double lookDot, Params params
    ) {
        if (closeProximity) {
            return IntentState.CLOSE_PROXIMITY;
        }
        if (!hasVelocity) {
            return IntentState.UNKNOWN;
        }
        double speed = Math.sqrt(velocityX * velocityX + velocityZ * velocityZ);
        if (speed < params.stationarySpeed()) {
            return IntentState.STATIONARY;
        }
        Sample pos = newest();
        double tx = mobX - pos.x;
        double tz = mobZ - pos.z;
        double dist = Math.sqrt(tx * tx + tz * tz);
        if (dist < 1.0E-4D) {
            return IntentState.CLOSE_PROXIMITY;
        }
        double dot = (velocityX * tx + velocityZ * tz) / (speed * dist);
        if (dot >= params.towardDot()) {
            if (!Double.isNaN(lookDot) && lookDot >= params.lookDotThreshold()) {
                return IntentState.LOOKING_AND_MOVING_TOWARD;
            }
            return speed >= params.runSpeed() ? IntentState.RUNNING_TOWARD : IntentState.MOVING_TOWARD;
        }
        if (dot <= -0.3D) {
            return IntentState.MOVING_AWAY;
        }
        return IntentState.MOVING_PAST;
    }
}