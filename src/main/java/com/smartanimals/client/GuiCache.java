package com.smartanimals.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class GuiCache<V> {

    private final String name;
    private final Class<?> valueType;
    private final int maxEntries;
    private final boolean resourceDependent;
    private final Map<String, V> map;

    private boolean active = true;
    private long hits;
    private long misses;

    GuiCache(String name, Class<?> valueType, int maxEntries, boolean resourceDependent) {
        this.name = name;
        this.valueType = valueType;
        this.maxEntries = maxEntries;
        this.resourceDependent = resourceDependent;
        this.map = new LinkedHashMap<>(Math.min(256, maxEntries), 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, V> eldest) {
                return size() > GuiCache.this.maxEntries;
            }
        };
    }

    public String name() {
        return name;
    }

    Class<?> valueType() {
        return valueType;
    }

    int capacity() {
        return maxEntries;
    }

    boolean resourceDependent() {
        return resourceDependent;
    }

    public int size() {
        return map.size();
    }

    public boolean isActive() {
        return active;
    }

    public long hits() {
        return hits;
    }

    public long misses() {
        return misses;
    }

    public V get(String key) {
        if (!active || key == null) {
            return null;
        }
        V value = map.get(key);
        if (value == null) {
            misses++;
        } else {
            hits++;
        }
        return value;
    }

    public void put(String key, V value) {
        if (!active || key == null || value == null) {
            return;
        }
        if (!valueType.isInstance(value)) {
            throw new IllegalArgumentException(
                    "GuiCache '" + name + "' expects " + valueType.getName()
                            + " but got " + value.getClass().getName());
        }
        map.put(key, value);
    }

    void clear() {
        map.clear();
        hits = 0;
        misses = 0;
    }

    void deactivate() {
        active = false;
        map.clear();
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }
}
