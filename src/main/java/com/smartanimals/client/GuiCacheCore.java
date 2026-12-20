package com.smartanimals.client;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GuiCacheCore {

    private static final int MAX_CACHES = 16;

    private static final int DEFAULT_MAX_ENTRIES = 2048;

    private static final GuiCacheCore INSTANCE = new GuiCacheCore();

    public static GuiCacheCore get() {
        return INSTANCE;
    }

    private long epoch;
    private final Map<String, GuiCache<?>> caches = new LinkedHashMap<>();

    private GuiCacheCore() {
    }

    @SuppressWarnings("unchecked")
    public <V> GuiCache<V> cache(String name, Class<?> valueType) {
        return cache(name, valueType, DEFAULT_MAX_ENTRIES);
    }

    @SuppressWarnings("unchecked")
    public <V> GuiCache<V> cache(String name, Class<?> valueType, int maxEntries) {
        return cache(name, valueType, maxEntries, true);
    }

    @SuppressWarnings("unchecked")
    public <V> GuiCache<V> cache(String name, Class<?> valueType, int maxEntries,
                                boolean resourceDependent) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("GuiCacheCore cache name must be non-empty");
        }
        if (valueType == null) {
            throw new IllegalArgumentException("GuiCacheCore cache '" + name + "' needs a value type");
        }
        if (maxEntries <= 0) {
            throw new IllegalArgumentException(
                    "GuiCacheCore cache '" + name + "' capacity must be positive, got " + maxEntries);
        }
        GuiCache<?> existing = caches.get(name);
        if (existing != null) {
            if (existing.valueType() != valueType || existing.capacity() != maxEntries
                    || existing.resourceDependent() != resourceDependent) {
                throw new IllegalArgumentException(
                        "GuiCacheCore cache '" + name + "' already registered as "
                                + existing.valueType().getName() + "/" + existing.capacity()
                                + "/dep=" + existing.resourceDependent()
                                + ", requested " + valueType.getName() + "/" + maxEntries
                                + "/dep=" + resourceDependent);
            }
            return (GuiCache<V>) existing;
        }
        if (caches.size() >= MAX_CACHES) {
            throw new IllegalStateException(
                    "GuiCacheCore cache limit reached (" + MAX_CACHES + ")");
        }
        GuiCache<V> created = new GuiCache<>(name, valueType, maxEntries, resourceDependent);
        caches.put(name, created);
        return created;
    }

    @SuppressWarnings("unchecked")
    public <V> GuiCache<V> tryCache(String name, Class<?> valueType) {
        try {
            return cache(name, valueType);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public <V> GuiCache<V> tryCache(String name, Class<?> valueType, int maxEntries,
                                   boolean resourceDependent) {
        try {
            return cache(name, valueType, maxEntries, resourceDependent);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public int cacheCount() {
        return caches.size();
    }

    public long epoch() {
        return epoch;
    }

    public void onResourceReload() {
        epoch++;
        for (GuiCache<?> cache : caches.values()) {
            if (cache.resourceDependent()) {
                cache.clear();
            }
        }
    }

    public void shutdown() {
        epoch++;
        for (GuiCache<?> cache : caches.values()) {
            cache.deactivate();
        }
        caches.clear();
    }
}
