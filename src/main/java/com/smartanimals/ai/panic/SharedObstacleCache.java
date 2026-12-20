package com.smartanimals.ai.panic;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.LongConsumer;

public final class SharedObstacleCache {

    public static final class Entry {
        public final long posKey;
        public final int stateId;
        public final long createdTick;
        public long lastVerifiedTick;
        final Set<Integer> participants = new HashSet<>();

        Entry(long posKey, int stateId, long createdTick) {
            this.posKey = posKey;
            this.stateId = stateId;
            this.createdTick = createdTick;
            this.lastVerifiedTick = createdTick;
        }

        public int participantCount() {
            return participants.size();
        }

        public boolean hasParticipant(int entityId) {
            return participants.contains(entityId);
        }
    }

    private final Map<Long, Entry> entries = new HashMap<>();
    private final LongConsumer removalListener;

    private long created;
    private long reused;
    private long freed;
    private long invalidated;

    public SharedObstacleCache() {
        this(ignored -> { });
    }

    public SharedObstacleCache(LongConsumer removalListener) {
        this.removalListener = removalListener;
    }

    public Entry get(long posKey, int stateId) {
        Entry entry = entries.get(posKey);
        if (entry != null && entry.stateId == stateId) {
            reused++;
            return entry;
        }
        return null;
    }

    public Entry createOrJoin(long posKey, int stateId, int participant, long nowTick) {
        Entry entry = entries.get(posKey);
        if (entry != null && entry.stateId == stateId) {
            entry.participants.add(participant);
            reused++;
            return entry;
        }
        if (entry != null) {
            entries.remove(posKey);
            invalidated++;
            removalListener.accept(posKey);
        }
        entry = new Entry(posKey, stateId, nowTick);
        entry.participants.add(participant);
        entries.put(posKey, entry);
        created++;
        return entry;
    }

    public void leave(long posKey, int participant) {
        Entry entry = entries.get(posKey);
        if (entry == null) {
            return;
        }
        entry.participants.remove(participant);
        if (entry.participants.isEmpty()) {
            entries.remove(posKey);
            freed++;
            removalListener.accept(posKey);
        }
    }

    public void leaveAll(int participant) {
        Iterator<Map.Entry<Long, Entry>> it = entries.entrySet().iterator();
        while (it.hasNext()) {
            Entry entry = it.next().getValue();
            if (entry.participants.remove(participant) && entry.participants.isEmpty()) {
                it.remove();
                freed++;
                removalListener.accept(entry.posKey);
            }
        }
    }

    public boolean verify(long posKey, int currentStateId, long nowTick) {
        Entry entry = entries.get(posKey);
        if (entry == null) {
            return false;
        }
        if (entry.stateId != currentStateId) {
            entries.remove(posKey);
            invalidated++;
            removalListener.accept(posKey);
            return false;
        }
        entry.lastVerifiedTick = nowTick;
        return true;
    }

    public void invalidate(long posKey) {
        if (entries.remove(posKey) != null) {
            invalidated++;
            removalListener.accept(posKey);
        }
    }

    public Entry peek(long posKey) {
        return entries.get(posKey);
    }

    public Collection<Entry> entries() {
        return entries.values();
    }

    public int size() {
        return entries.size();
    }

    public void clear() {
        for (long posKey : entries.keySet()) {
            removalListener.accept(posKey);
        }
        entries.clear();
    }

    public long created() {
        return created;
    }

    public long reused() {
        return reused;
    }

    public long freed() {
        return freed;
    }

    public long invalidated() {
        return invalidated;
    }
}
