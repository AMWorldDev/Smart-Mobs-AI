package com.smartanimals.ai.panic;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public final class OperationExclusionManager {

    private final Map<Integer, Map<String, Long>> excludedUntil = new HashMap<>();

    public void exclude(int entityId, String operation, long untilTick) {
        excludedUntil.computeIfAbsent(entityId, k -> new HashMap<>(2))
                .put(operation, untilTick);
    }

    public boolean isExcluded(int entityId, String operation, long nowTick) {
        Map<String, Long> ops = excludedUntil.get(entityId);
        if (ops == null) {
            return false;
        }
        Long until = ops.get(operation);
        if (until == null) {
            return false;
        }
        if (nowTick >= until) {
            ops.remove(operation);
            if (ops.isEmpty()) {
                excludedUntil.remove(entityId);
            }
            return false;
        }
        return true;
    }

    public void include(int entityId, String operation) {
        Map<String, Long> ops = excludedUntil.get(entityId);
        if (ops != null) {
            ops.remove(operation);
            if (ops.isEmpty()) {
                excludedUntil.remove(entityId);
            }
        }
    }

    public void includeAll(int entityId) {
        excludedUntil.remove(entityId);
    }

    public Set<String> excludedOperations(int entityId) {
        Map<String, Long> ops = excludedUntil.get(entityId);
        return ops == null ? Set.of() : ops.keySet();
    }

    public void clearExpired(long nowTick) {
        Iterator<Map.Entry<Integer, Map<String, Long>>> it = excludedUntil.entrySet().iterator();
        while (it.hasNext()) {
            Map<String, Long> ops = it.next().getValue();
            ops.values().removeIf(until -> nowTick >= until);
            if (ops.isEmpty()) {
                it.remove();
            }
        }
    }

    public void clear() {
        excludedUntil.clear();
    }
}