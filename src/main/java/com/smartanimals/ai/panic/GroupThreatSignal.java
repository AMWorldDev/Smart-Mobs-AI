package com.smartanimals.ai.panic;

public final class GroupThreatSignal {

    private int threatId;
    private int detectorId;
    private long detectedTick = -1L;
    private long version;
    private long nextCheckTick;

    public void set(int threatId, int detectorId, long nowTick, long groupVersion) {
        this.threatId = threatId;
        this.detectorId = detectorId;
        this.detectedTick = nowTick;
        this.version = groupVersion;
        this.nextCheckTick = nowTick + 1L;
    }

    public void clear() {
        threatId = 0;
        detectorId = 0;
        detectedTick = -1L;
        nextCheckTick = 0L;
    }

    public boolean active() {
        return threatId != 0;
    }

    public int threatId() {
        return threatId;
    }

    public int detectorId() {
        return detectorId;
    }

    public long detectedTick() {
        return detectedTick;
    }

    public long version() {
        return version;
    }

    public boolean due(long nowTick) {
        return !active() || nowTick >= nextCheckTick;
    }

    public boolean stale(long nowTick, long maxAgeTicks, long currentVersion, boolean detectorPresent) {
        return active()
                && (nowTick - detectedTick > maxAgeTicks
                || currentVersion != version
                || !detectorPresent);
    }

    public void onMemberLeft(int memberId) {
        if (active() && detectorId == memberId) {
            clear();
        }
    }
}