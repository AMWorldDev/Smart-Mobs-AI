package com.smartanimals.client.history;

import com.smartanimals.util.MessageSource;

public record MessageHistoryEntry(
        String mobId,
        String description,
        int count,
        long lastSeen,
        int source,
        int cause
) {
    public MessageHistoryEntry(String mobId, String description, int count, long lastSeen) {
        this(mobId, description, count, lastSeen, MessageSource.UNKNOWN,
                com.smartanimals.util.MessageCause.UNKNOWN);
    }

    public MessageHistoryEntry(String mobId, String description, int count, long lastSeen, int source) {
        this(mobId, description, count, lastSeen, source, com.smartanimals.util.MessageCause.UNKNOWN);
    }
}
