package com.smartanimals.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientModFlags {

    private static final Map<UUID, Boolean> MOD_MENU = new ConcurrentHashMap<>();

    private ClientModFlags() {
    }

    public static void setHasModMenu(UUID playerId, boolean present) {
        if (playerId != null) {
            MOD_MENU.put(playerId, present);
        }
    }

    public static boolean hasModMenu(UUID playerId) {
        return playerId != null && Boolean.TRUE.equals(MOD_MENU.get(playerId));
    }

    public static void forgetPlayer(UUID playerId) {
        MOD_MENU.remove(playerId);
    }
}
