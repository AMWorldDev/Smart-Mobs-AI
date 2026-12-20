package com.smartanimals.ai.panic;

public final class PlayerActivityTracker {

    public record Params(
            int afkThresholdTicks,
            int lowActivityAfterTicks,
            int resumingDurationTicks,
            double moveEpsilon,
            int activeScanInterval,
            int lowActivityScanInterval,
            int idleScanInterval
    ) {
    }

    private final Params params;

    private PlayerActivityState state = PlayerActivityState.ACTIVE;
    private long lastActionTick;
    private long lastMoveTick;
    private long resumeUntilTick = -1L;
    private boolean containerOpen;
    private String lastAction = "spawn";

    private double lastX;
    private double lastY;
    private double lastZ;
    private boolean hasPos;

    public PlayerActivityTracker(Params params, long nowTick) {
        this.params = params;
        this.lastActionTick = nowTick;
        this.lastMoveTick = nowTick;
    }

    public void markAction(long nowTick, String kind) {
        lastActionTick = nowTick;
        lastAction = kind;
        if (state == PlayerActivityState.IDLE) {
            state = PlayerActivityState.RESUMING;
            resumeUntilTick = nowTick + params.resumingDurationTicks();
        } else if (state != PlayerActivityState.RESUMING) {
            state = containerOpen ? PlayerActivityState.INTERACTING : PlayerActivityState.ACTIVE;
        }
    }

    public void tick(long nowTick, double x, double y, double z, boolean containerOpenNow) {
        if (hasPos) {
            double dx = x - lastX;
            double dy = y - lastY;
            double dz = z - lastZ;
            if (dx * dx + dy * dy + dz * dz > params.moveEpsilon() * params.moveEpsilon()) {
                lastMoveTick = nowTick;
                markAction(nowTick, "move");
            }
        }
        lastX = x;
        lastY = y;
        lastZ = z;
        hasPos = true;

        if (containerOpenNow != containerOpen) {
            containerOpen = containerOpenNow;
            markAction(nowTick, containerOpenNow ? "open_container" : "close_container");
        }

        if (state == PlayerActivityState.RESUMING && nowTick >= resumeUntilTick) {
            state = PlayerActivityState.ACTIVE;
        }

        if (nowTick - lastActionTick >= params.afkThresholdTicks()) {
            state = PlayerActivityState.IDLE;
        } else if (state != PlayerActivityState.RESUMING) {
            if (containerOpen) {
                state = PlayerActivityState.INTERACTING;
            } else if (nowTick - lastMoveTick >= params.lowActivityAfterTicks()) {
                state = PlayerActivityState.LOW_ACTIVITY;
            } else {
                state = PlayerActivityState.ACTIVE;
            }
        }
    }

    public int scanInterval() {
        return switch (state) {
            case ACTIVE, RESUMING -> params.activeScanInterval();
            case LOW_ACTIVITY, INTERACTING -> params.lowActivityScanInterval();
            case IDLE -> params.idleScanInterval();
        };
    }

    public PlayerActivityState state() {
        return state;
    }

    public long idleTicks(long nowTick) {
        return nowTick - lastActionTick;
    }

    public String lastAction() {
        return lastAction;
    }

    public boolean containerOpen() {
        return containerOpen;
    }
}