package com.smartanimals.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PiglinDiscoveredClient {
    private static final List<String> DISCOVERED = new CopyOnWriteArrayList<>();
    private static volatile long REVISION = 0L;

    private PiglinDiscoveredClient() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                PiglinDiscoveredS2C.PiglinDiscoveredPayload.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> {
                    DISCOVERED.clear();
                    if (payload.discovered() != null) DISCOVERED.addAll(payload.discovered());
                    REVISION++;
                })
        );
    }

    public static void request() {
        if (!ClientPlayNetworking.canSend(GetPiglinDiscoveredC2S.GetPiglinDiscoveredPayload.TYPE)) return;
        ClientPlayNetworking.send(new GetPiglinDiscoveredC2S.GetPiglinDiscoveredPayload());
    }

    public static long revision() {
        return REVISION;
    }

    public static List<String> getDiscovered() {
        return Collections.unmodifiableList(new ArrayList<>(DISCOVERED));
    }

    public static int getCount() {
        return DISCOVERED.size();
    }

    public static boolean isDiscovered(String rewardId) {
        return rewardId != null && DISCOVERED.contains(rewardId);
    }
}