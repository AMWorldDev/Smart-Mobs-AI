package com.smartanimals.client.network;

import com.smartanimals.client.history.MessageHistoryManager;
import com.smartanimals.client.history.MessageHistoryStorage;
import com.smartanimals.network.MessageHistoryEventS2C;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.level.storage.LevelResource;

public final class MessageHistoryClient {

    private MessageHistoryClient() {
    }

    public static void register() {

        ClientPlayNetworking.registerGlobalReceiver(
                MessageHistoryEventS2C.MessageHistoryEventPayload.TYPE,
                (payload, context) -> {
                    context.client().execute(() -> {
                        MessageHistoryManager.get().recordEvent(
                                payload.mobId(), payload.description(), payload.source(), payload.cause());
                        if (payload.chat()) {
                            MessageHistoryManager.get().addTip(payload.description(), payload.mobId());
                        }
                    });
                }
        );

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            client.execute(() -> {
                String archiveId;
                String worldName;
                if (client.getSingleplayerServer() != null) {
                    worldName = client.getSingleplayerServer().getWorldData().getLevelName();

                    var server = client.getSingleplayerServer();
                    String folder = server.getWorldPath(LevelResource.ROOT)
                            .normalize()
                            .getFileName()
                            .toString();
                    archiveId = MessageHistoryStorage.sanitize("sp_" + folder);
                } else {
                    String addr = client.getCurrentServer() != null
                            ? client.getCurrentServer().ip
                            : "remote";
                    worldName = addr;
                    archiveId = MessageHistoryStorage.sanitize("mp_" + addr.replace(":", "_"));
                }
                MessageHistoryManager.get().setCurrentWorld(archiveId, worldName);
                MessageHistoryStorage.cleanupOldTrash();
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            client.execute(() -> {
                MessageHistoryManager.get().flushNow();
                MessageHistoryManager.get().setCurrentWorld(null, null);

                MessageHistoryManager.get().flushPendingArchivesAsync();
            });
        });

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING
                .register(client -> MessageHistoryManager.get().shutdownFlush());
    }
}
