package com.smartanimals.ai.panic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

public final class CrowdFormation {

    public record Params(
            double linkDistance,
            double yTolerance,
            double maxExtent,
            double maxCenterDistance
    ) {
    }

    public record Group(
            List<Integer> members,
            double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ,
            double centerX, double centerY, double centerZ
    ) {
    }

    public static final class Result {
        public final List<Group> groups = new ArrayList<>();
        public int linksAccepted;
        public int rejectedY;
        public int rejectedDistance;
        public int rejectedExtent;
        public int rejectedCenter;
    }

    private CrowdFormation() {
    }

    public static Result form(List<CrowdRect> rects, CrowdSpatialIndex index, Params params) {
        Result result = new Result();
        int n = rects.size();
        if (n == 0) {
            return result;
        }

        int[] parent = new int[n];
        Map<Integer, List<CrowdRect>> members = new HashMap<>();
        Map<Integer, Integer> idToIndex = new HashMap<>();
        List<CrowdRect> mergedScratch = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            parent[i] = i;
            List<CrowdRect> list = new ArrayList<>(4);
            list.add(rects.get(i));
            members.put(i, list);
            idToIndex.put(rects.get(i).entityId(), i);
        }

        double linkSq = params.linkDistance() * params.linkDistance();
        List<CrowdRect> neighbors = new ArrayList<>();
        Set<Integer> seenNeighbors = new HashSet<>();
        for (int i = 0; i < n; i++) {
            CrowdRect a = rects.get(i);
            index.query(a, neighbors, seenNeighbors);
            for (CrowdRect b : neighbors) {
                Integer bi = idToIndex.get(b.entityId());

                if (bi == null || bi <= i) {
                    continue;
                }
                if (!a.intersectsXZ(b)) {
                    continue;
                }
                if (!a.yCompatible(b, params.yTolerance())) {
                    result.rejectedY++;
                    continue;
                }
                if (a.centerDistSq(b) > linkSq) {
                    result.rejectedDistance++;
                    continue;
                }
                int ra = find(parent, i);
                int rb = find(parent, bi);
                if (ra == rb) {
                    continue;
                }
                List<CrowdRect> left = members.get(ra);
                List<CrowdRect> right = members.get(rb);
                mergedScratch.clear();
                mergedScratch.addAll(left);
                mergedScratch.addAll(right);
                int rejection = CrowdBounds.of(
                        mergedScratch, params.maxExtent(), params.maxCenterDistance()).rejection();
                if (rejection == CrowdBounds.REJECT_SPAN) {
                    result.rejectedExtent++;
                    continue;
                }
                if (rejection == CrowdBounds.REJECT_CENTROID) {
                    result.rejectedCenter++;
                    continue;
                }
                parent[rb] = ra;
                left.addAll(right);
                members.remove(rb);
                result.linksAccepted++;
            }
        }

        for (List<CrowdRect> group : members.values()) {
            result.groups.add(toGroup(group));
        }
        result.groups.sort((g1, g2) -> Integer.compare(g1.members().get(0), g2.members().get(0)));
        return result;
    }

    private static int find(int[] parent, int i) {
        while (parent[i] != i) {
            parent[i] = parent[parent[i]];
            i = parent[i];
        }
        return i;
    }

    private static Group toGroup(List<CrowdRect> group) {
        List<Integer> ids = new ArrayList<>(group.size());
        for (CrowdRect rect : group) {
            ids.add(rect.entityId());
        }
        ids.sort(Integer::compare);
        CrowdBounds.Result bounds = CrowdBounds.bounds(group);
        return new Group(ids,
                bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ(),
                bounds.centerX(), bounds.centerY(), bounds.centerZ());
    }
}
