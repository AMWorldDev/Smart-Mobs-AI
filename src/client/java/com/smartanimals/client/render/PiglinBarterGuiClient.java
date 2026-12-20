package com.smartanimals.client.render;

import com.smartanimals.network.PiglinBarterGuiSyncS2C;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PiglinBarterGuiClient {
    private static final Map<UUID, PiglinBarterGuiSyncS2C.Snapshot> ACTIVE = new HashMap<>();

    private PiglinBarterGuiClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                PiglinBarterGuiSyncS2C.Payload.TYPE,
                (payload, context) -> context.client().execute(() -> {
                    if (payload.visible() && payload.snapshot() != null) {
                        ACTIVE.put(payload.piglinUuid(), payload.snapshot());
                    } else {
                        ACTIVE.remove(payload.piglinUuid());
                        PiglinBarterGuiDisplay.remove(payload.piglinUuid());
                    }
                })
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            ACTIVE.clear();
            PiglinBarterGuiDisplay.clear();
        }));
    }

    public static PiglinBarterGuiSyncS2C.Snapshot snapshot(UUID piglinUuid) {
        return ACTIVE.get(piglinUuid);
    }

    public static Map<UUID, PiglinBarterGuiSyncS2C.Snapshot> snapshots() {
        return Map.copyOf(ACTIVE);
    }
}
