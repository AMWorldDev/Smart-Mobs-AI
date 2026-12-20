package com.smartanimals.ai.panic;

import com.smartanimals.ai.FleeWeaponPanicGoal;
import com.smartanimals.config.PanicOptimizationConfig;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Predicate;

public final class CrowdController {

    private static final Predicate<Player> SCANNABLE =
            player -> player.isAlive() && !player.isSpectator();

    private final int id;
    private final GroupThreatSignal signal = new GroupThreatSignal();
    private CrowdFormation.Group group;
    private long version;

    private long nextScanTick;
    private long lastScanTick = -1L;
    private long intervalTick = -1L;
    private int cachedInterval;
    private List<Player> candidates = List.of();
    private long scans;

    private Player threat;
    private boolean boundsDirty;
    private double coneRadius;

    private double centerX;
    private double centerY;
    private double centerZ;

    CrowdController(int id, CrowdFormation.Group group) {
        this.id = id;
        this.group = group;
        this.centerX = group.centerX();
        this.centerY = group.centerY();
        this.centerZ = group.centerZ();
        recomputeConeRadius();
    }

    void updateGroup(CrowdFormation.Group fresh) {
        boolean membershipChanged = !group.members().equals(fresh.members());
        if (membershipChanged) {
            version++;

            clearThreat();
        }
        double dx = fresh.centerX() - centerX;
        double dy = fresh.centerY() - centerY;
        double dz = fresh.centerZ() - centerZ;
        double drift = PanicOptimizationConfig.CENTER_RECOMPUTE_DISTANCE;
        if (membershipChanged || dx * dx + dy * dy + dz * dz >= drift * drift) {
            centerX = fresh.centerX();
            centerY = fresh.centerY();
            centerZ = fresh.centerZ();
        }
        group = fresh;
        recomputeConeRadius();
    }

    private void recomputeConeRadius() {
        double dx = group.maxX() - group.minX();
        double dy = group.maxY() - group.minY();
        double dz = group.maxZ() - group.minZ();

        coneRadius = 0.5D * Math.sqrt(dx * dx + dy * dy + dz * dz)
                + PanicOptimizationConfig.CENTER_RECOMPUTE_DISTANCE
                + PanicOptimizationConfig.CROWD_STRUCTURE_MOVE;
    }

    List<Player> candidates(PanicManager manager, long nowTick) {
        return candidates(manager, nowTick, false);
    }

    List<Player> candidates(PanicManager manager, long nowTick, boolean force) {
        if (intervalTick != nowTick) {
            cachedInterval = manager.groupScanInterval(this);
            intervalTick = nowTick;
        }
        if (lastScanTick != nowTick && (force || cachedInterval <= 1 || nowTick >= nextScanTick)) {
            double reach = FleeWeaponPanicGoal.DETECTION_RADIUS;
            AABB box = new AABB(
                    group.minX() - reach, group.minY() - reach, group.minZ() - reach,
                    group.maxX() + reach, group.maxY() + reach, group.maxZ() + reach
            );
            candidates = manager.level().getEntitiesOfClass(Player.class, box, SCANNABLE);
            manager.countPlayerQuery();
            lastScanTick = nowTick;
            scans++;
            nextScanTick = nowTick + Math.max(1, cachedInterval);
        }
        return candidates;
    }

    void setThreat(Player player, int detectorId, long nowTick) {
        threat = player;
        signal.set(player.getId(), detectorId, nowTick, version);
    }

    void clearThreat() {
        threat = null;
        signal.clear();
    }

    void onMemberLeft(int memberId) {
        signal.onMemberLeft(memberId);
        if (!signal.active()) {
            threat = null;
        }
    }

    void markBoundsDirty() {
        boundsDirty = true;
    }

    boolean boundsDirty() {
        return boundsDirty;
    }

    void clearBoundsDirty() {
        boundsDirty = false;
    }

    public int id() {
        return id;
    }

    public CrowdFormation.Group group() {
        return group;
    }

    public long version() {
        return version;
    }

    public GroupThreatSignal signal() {
        return signal;
    }

    public Player threat() {
        return threat;
    }

    public double coneRadius() {
        return coneRadius;
    }

    public long lastScanTick() {
        return lastScanTick;
    }

    public long scans() {
        return scans;
    }

    public List<Player> lastCandidates() {
        return candidates;
    }

    public double centerX() {
        return centerX;
    }

    public double centerY() {
        return centerY;
    }

    public double centerZ() {
        return centerZ;
    }
}