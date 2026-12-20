package com.smartanimals.ai.panic;

public final class CrowdUpdateScheduler {

    private final int perTick;
    private int cursor;
    private int used;
    private long tick = Long.MIN_VALUE;
    private long refreshed;
    private long deferred;

    public CrowdUpdateScheduler(int perTick) {
        this.perTick = Math.max(1, perTick);
    }

    public void beginTick(long nowTick) {
        if (nowTick != tick) {
            tick = nowTick;
            used = 0;
        }
    }

    public int peek(int total) {
        return total <= 0 ? -1 : cursor % total;
    }

    public void advance(int total) {
        if (total > 0) {
            cursor = (cursor + 1) % total;
        }
    }

    public boolean acquire(boolean urgent) {
        if (urgent) {
            return true;
        }
        if (used >= perTick) {
            deferred++;
            return false;
        }
        used++;
        refreshed++;
        return true;
    }

    public int used() {
        return used;
    }

    public long refreshed() {
        return refreshed;
    }

    public long deferred() {
        return deferred;
    }
}