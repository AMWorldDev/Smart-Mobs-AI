package com.smartanimals.network;

import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class CatSleepClient {

    private static final Set<Integer> ACTIVE = new HashSet<>();
    private static final Set<Integer> MANUAL = new HashSet<>();
    private static final Map<Integer, Long> SINCE = new HashMap<>();
    private static final long EXPIRE_MILLIS = 5 * 60 * 1000L;

    private CatSleepClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                CatSleepSyncS2C.CatSleepPayload.TYPE,
                (payload, ctx) -> ctx.client().execute(() ->
                        onPacket(payload.entityId(), payload.active(), payload.manual()))
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
    }

    private static void onPacket(int entityId, boolean active, boolean manual) {
        if (active) {
            ACTIVE.add(entityId);
            SINCE.put(entityId, System.currentTimeMillis());
            if (manual) {
                MANUAL.add(entityId);
            } else {
                MANUAL.remove(entityId);
            }
        } else {
            ACTIVE.remove(entityId);
            MANUAL.remove(entityId);
            SINCE.remove(entityId);
        }
    }

    private static void clear() {
        ACTIVE.clear();
        MANUAL.clear();
        SINCE.clear();
    }

    public static boolean isActive(int entityId) {
        Long since = SINCE.get(entityId);
        if (since != null && System.currentTimeMillis() - since > EXPIRE_MILLIS) {
            ACTIVE.remove(entityId);
            MANUAL.remove(entityId);
            SINCE.remove(entityId);
            return false;
        }
        return ACTIVE.contains(entityId);
    }

    public static boolean isManualSleep(int entityId) {
        return isActive(entityId) && MANUAL.contains(entityId);
    }
}
