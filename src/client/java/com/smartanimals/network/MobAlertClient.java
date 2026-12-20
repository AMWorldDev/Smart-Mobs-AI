package com.smartanimals.network;

import com.smartanimals.client.render.MobAlertRenderer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class MobAlertClient {

    private MobAlertClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                MobAlertS2C.MobAlertPayload.TYPE,
                (payload, ctx) -> ctx.client().execute(() ->
                        MobAlertRenderer.trigger(payload.entityId(), payload.glyph()))
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                MobAlertRenderer.clear());
    }
}
