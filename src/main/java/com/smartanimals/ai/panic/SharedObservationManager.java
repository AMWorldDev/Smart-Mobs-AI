package com.smartanimals.ai.panic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SharedObservationManager {

    private final Map<UUID, PlayerObservation> observations = new HashMap<>();
    private final PlayerActivityTracker.Params activityParams;
    private final int intentCapacity;

    SharedObservationManager(PlayerActivityTracker.Params activityParams, int intentCapacity) {
        this.activityParams = activityParams;
        this.intentCapacity = intentCapacity;
    }

    void tick(ServerLevel level, PanicManager manager, long nowTick) {
        for (ServerPlayer player : level.players()) {
            observations.computeIfAbsent(player.getUUID(),
                            key -> new PlayerObservation(player, nowTick, activityParams, intentCapacity))
                    .sample(nowTick, manager);
        }
        observations.values().removeIf(observation -> observation.lastSeenTick() != nowTick);
    }

    void markAction(UUID playerId, long nowTick, String kind) {
        PlayerObservation observation = observations.get(playerId);
        if (observation != null) {
            observation.activity().markAction(nowTick, kind);
        }
    }

    public Collection<PlayerObservation> values() {
        return observations.values();
    }

    public PlayerObservation get(UUID playerId) {
        return observations.get(playerId);
    }

    public int size() {
        return observations.size();
    }
}