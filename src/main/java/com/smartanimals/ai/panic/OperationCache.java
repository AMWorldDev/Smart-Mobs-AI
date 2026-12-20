package com.smartanimals.ai.panic;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public final class OperationCache<K, V> {

    private static final int MAX_ENTRIES = 4096;

    private static final class Entry<V> {
        final V value;
        final long expiresAt;

        Entry(V value, long expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    private final LinkedHashMap<K, Entry<V>> map =
            new LinkedHashMap<>(64, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<K, OperationCache.Entry<V>> eldest) {
                    return size() > MAX_ENTRIES;
                }
            };

    private long hits;
    private long misses;
    private long invalidations;

    public V get(K key, long nowTick) {
        Entry<V> entry = map.get(key);
        if (entry == null) {
            misses++;
            return null;
        }
        if (nowTick >= entry.expiresAt) {
            map.remove(key);
            misses++;
            return null;
        }
        hits++;
        return entry.value;
    }

    public V computeIfAbsent(K key, long nowTick, long ttlTicks, Function<K, V> supplier) {
        V cached = get(key, nowTick);
        if (cached != null) {
            return cached;
        }
        V value = supplier.apply(key);
        if (value != null) {
            map.put(key, new Entry<>(value, nowTick + Math.max(1L, ttlTicks)));
        }
        return value;
    }

    public void put(K key, V value, long nowTick, long ttlTicks) {
        map.put(key, new Entry<>(value, nowTick + Math.max(1L, ttlTicks)));
    }

    public void invalidate(K key) {
        if (map.remove(key) != null) {
            invalidations++;
        }
    }

    public void invalidateAll() {
        invalidations += map.size();
        map.clear();
    }

    public void clear() {
        map.clear();
    }

    public void clearExpired(long nowTick) {
        Iterator<Map.Entry<K, Entry<V>>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            if (nowTick >= it.next().getValue().expiresAt) {
                it.remove();
            }
        }
    }

    public int size() {
        return map.size();
    }

    public long hits() {
        return hits;
    }

    public long misses() {
        return misses;
    }

    public long invalidations() {
        return invalidations;
    }
}