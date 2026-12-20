package com.smartanimals.ai.panic;

import com.smartanimals.config.PanicOptimizationConfig;

import net.minecraft.world.entity.animal.Animal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CrowdManager {

    private static final int REFRESH_DONE = 1;
    private static final int REFRESH_NEEDS_FORMATION = 2;

    private final CrowdSpatialIndex index;
    private final CrowdFormation.Params formationParams;
    private final CrowdMemberTrack.Params trackParams;
    private final CrowdUpdateScheduler scheduler;
    private final Map<Integer, CrowdController> controllers = new HashMap<>();
    private final Map<Integer, CrowdMemberTrack> tracks = new HashMap<>();
    private final List<CrowdController> order = new ArrayList<>();
    private final List<CrowdController> refreshed = new ArrayList<>();
    private final List<CrowdRect> scratch = new ArrayList<>();
    private Map<Integer, Integer> memberToController = new HashMap<>();
    private int nextControllerId = 1;
    private long lastFormationTick = -1L;
    private long formations;
    private long boundsRefreshes;
    private boolean mergePending;
    private CrowdFormation.Result lastResult;

    CrowdManager() {
        double cellSize = Math.max(0.5D, PanicOptimizationConfig.CROWD_CELL_SIZE);
        this.index = new CrowdSpatialIndex(cellSize);
        this.formationParams = new CrowdFormation.Params(
                PanicOptimizationConfig.CROWD_LINK_DISTANCE,
                PanicOptimizationConfig.CROWD_Y_TOLERANCE,
                PanicOptimizationConfig.CROWD_MAX_EXTENT,
                PanicOptimizationConfig.CROWD_MAX_CENTER_DISTANCE
        );
        this.trackParams = new CrowdMemberTrack.Params(
                cellSize,
                PanicOptimizationConfig.MOVE_EPSILON,
                PanicOptimizationConfig.CROWD_STRUCTURE_MOVE,
                PanicOptimizationConfig.CROWD_TELEPORT_DISTANCE
        );
        this.scheduler = new CrowdUpdateScheduler(PanicOptimizationConfig.SCHEDULER_GROUPS_PER_TICK);
    }

    void tick(Map<Integer, Animal> participants, long nowTick) {
        scheduler.beginTick(nowTick);

        boolean urgent = false;
        boolean structure = false;
        boolean drift = false;

        Iterator<Map.Entry<Integer, CrowdMemberTrack>> iterator = tracks.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, CrowdMemberTrack> entry = iterator.next();
            int entityId = entry.getKey();
            Animal animal = participants.get(entityId);
            if (animal == null || !animal.isAlive()) {
                iterator.remove();
                forgetMember(entityId);
                urgent = true;
                continue;
            }
            CrowdMemberTrack track = entry.getValue();
            track.sample(animal.getX(), animal.getY(), animal.getZ(), trackParams);
            if (track.teleported()) {
                urgent = true;
            }
            if (track.needsStructure()) {
                structure = true;
            }
            if (track.drifted()) {
                drift = true;
                markDirty(entityId);
            }
        }

        for (Map.Entry<Integer, Animal> entry : participants.entrySet()) {
            Animal animal = entry.getValue();
            if (!animal.isAlive() || tracks.containsKey(entry.getKey())) {
                continue;
            }
            CrowdMemberTrack track = new CrowdMemberTrack();
            track.sample(animal.getX(), animal.getY(), animal.getZ(), trackParams);
            tracks.put(entry.getKey(), track);
            structure = true;
        }

        boolean intervalDue = lastFormationTick < 0L
                || nowTick - lastFormationTick >= PanicOptimizationConfig.FORMATION_INTERVAL_TICKS;
        if (urgent || ((structure || mergePending) && intervalDue)) {
            rebuild(participants, nowTick);
            return;
        }
        if (drift && !order.isEmpty()) {
            refreshBounds(participants, nowTick);
        }
    }

    private void markDirty(int entityId) {
        Integer controllerId = memberToController.get(entityId);
        if (controllerId == null) {
            return;
        }
        CrowdController controller = controllers.get(controllerId);
        if (controller != null) {
            controller.markBoundsDirty();
        }
    }

    private void rebuild(Map<Integer, Animal> participants, long nowTick) {
        lastFormationTick = nowTick;
        formations++;
        mergePending = false;

        double radius = PanicOptimizationConfig.CROWD_RECT_RADIUS;
        index.clear();
        scratch.clear();
        for (Animal animal : participants.values()) {
            if (!animal.isAlive()) {
                continue;
            }
            CrowdRect rect = rectOf(animal, radius);
            scratch.add(rect);
            index.insert(rect);
            CrowdMemberTrack track = tracks.get(animal.getId());
            if (track != null) {
                track.reanchor();
            }
        }
        lastResult = CrowdFormation.form(scratch, index, formationParams);
        matchControllers(lastResult.groups);
    }

    private static CrowdRect rectOf(Animal animal, double radius) {
        return new CrowdRect(
                animal.getId(),
                animal.getX() - radius, animal.getY(), animal.getZ() - radius,
                animal.getX() + radius, animal.getY() + animal.getBbHeight(), animal.getZ() + radius
        );
    }

    private void refreshBounds(Map<Integer, Animal> participants, long nowTick) {
        int total = order.size();
        int visited = 0;
        refreshed.clear();
        while (visited < total) {
            int slot = scheduler.peek(total);
            visited++;
            CrowdController controller = order.get(slot);
            if (!controller.boundsDirty()) {
                scheduler.advance(total);
                continue;
            }
            if (!scheduler.acquire(false)) {
                break;
            }
            int result = refreshOne(controller, participants);
            if (result == REFRESH_NEEDS_FORMATION) {
                rebuild(participants, nowTick);
                return;
            }
            if (result == REFRESH_DONE) {
                boundsRefreshes++;
                refreshed.add(controller);
            }
            scheduler.advance(total);
        }
        if (!refreshed.isEmpty() && groupsNowTouch()) {
            mergePending = true;
        }
    }

    private int refreshOne(CrowdController controller, Map<Integer, Animal> participants) {
        List<Integer> members = controller.group().members();
        double radius = PanicOptimizationConfig.CROWD_RECT_RADIUS;
        scratch.clear();
        for (int memberId : members) {
            Animal animal = participants.get(memberId);
            if (animal == null || !animal.isAlive()) {
                return REFRESH_NEEDS_FORMATION;
            }
            scratch.add(rectOf(animal, radius));
        }
        CrowdBounds.Result bounds = CrowdBounds.of(
                scratch, formationParams.maxExtent(), formationParams.maxCenterDistance());
        if (!bounds.compact()) {
            return REFRESH_NEEDS_FORMATION;
        }
        controller.updateGroup(new CrowdFormation.Group(members,
                bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ(),
                bounds.centerX(), bounds.centerY(), bounds.centerZ()));
        for (int memberId : members) {
            CrowdMemberTrack track = tracks.get(memberId);
            if (track != null) {
                track.markRefreshed();
            }
        }
        controller.clearBoundsDirty();
        return REFRESH_DONE;
    }

    private boolean groupsNowTouch() {
        double link = formationParams.linkDistance();
        double yTolerance = formationParams.yTolerance();
        for (CrowdController changed : refreshed) {
            CrowdFormation.Group a = changed.group();
            for (CrowdController other : order) {
                if (other == changed) {
                    continue;
                }
                CrowdFormation.Group b = other.group();
                if (a.minX() - link < b.maxX() && a.maxX() + link > b.minX()
                        && a.minZ() - link < b.maxZ() && a.maxZ() + link > b.minZ()
                        && Math.abs(a.centerY() - b.centerY()) <= yTolerance) {
                    return true;
                }
            }
        }
        return false;
    }

    private void matchControllers(List<CrowdFormation.Group> groups) {
        List<CrowdFormation.Group> ordered = new ArrayList<>(groups);
        ordered.sort((a, b) -> Integer.compare(b.members().size(), a.members().size()));

        Map<Integer, Integer> newMemberMap = new HashMap<>();
        Set<Integer> kept = new HashSet<>();
        for (CrowdFormation.Group group : ordered) {
            int size = group.members().size();
            CrowdController best = null;
            int bestOverlap = 0;
            for (CrowdController controller : controllers.values()) {
                if (kept.contains(controller.id())) {
                    continue;
                }
                int overlap = overlap(controller.group().members(), group.members());
                if (overlap > bestOverlap) {
                    bestOverlap = overlap;
                    best = controller;
                }
            }
            int threshold = Math.max(2, size / 2);
            if (best != null && bestOverlap >= threshold
                    && size > PanicOptimizationConfig.CROWD_DEACTIVATE_MEMBERS) {
                best.updateGroup(group);
                kept.add(best.id());
                mapMembers(newMemberMap, group, best.id());
            } else if (size >= PanicOptimizationConfig.CROWD_ACTIVATE_MEMBERS) {
                CrowdController fresh = new CrowdController(nextControllerId++, group);
                controllers.put(fresh.id(), fresh);
                kept.add(fresh.id());
                mapMembers(newMemberMap, group, fresh.id());
            }
        }
        controllers.values().removeIf(controller -> !kept.contains(controller.id()));
        memberToController = newMemberMap;

        order.clear();
        order.addAll(controllers.values());
        order.sort(Comparator.comparingInt(CrowdController::id));
    }

    private static void mapMembers(Map<Integer, Integer> map, CrowdFormation.Group group, int controllerId) {
        for (int memberId : group.members()) {
            map.put(memberId, controllerId);
        }
    }

    private static int overlap(List<Integer> a, List<Integer> b) {
        int count = 0;
        int i = 0;
        int j = 0;
        while (i < a.size() && j < b.size()) {
            int cmp = Integer.compare(a.get(i), b.get(j));
            if (cmp == 0) {
                count++;
                i++;
                j++;
            } else if (cmp < 0) {
                i++;
            } else {
                j++;
            }
        }
        return count;
    }

    void onParticipantRemoved(int entityId) {
        tracks.remove(entityId);
        forgetMember(entityId);
    }

    private void forgetMember(int entityId) {
        Integer controllerId = memberToController.remove(entityId);
        if (controllerId != null) {
            CrowdController controller = controllers.get(controllerId);
            if (controller != null) {
                controller.onMemberLeft(entityId);
            }
        }
    }

    public CrowdController controllerFor(int entityId) {
        Integer controllerId = memberToController.get(entityId);
        return controllerId == null ? null : controllers.get(controllerId);
    }

    public Map<Integer, CrowdController> controllers() {
        return controllers;
    }

    public CrowdFormation.Result lastResult() {
        return lastResult;
    }

    public long formations() {
        return formations;
    }

    public long boundsRefreshes() {
        return boundsRefreshes;
    }

    public CrowdUpdateScheduler scheduler() {
        return scheduler;
    }

    public int participantCount() {
        return memberToController.size();
    }
}