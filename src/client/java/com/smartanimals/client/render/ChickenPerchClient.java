package com.smartanimals.client.render;

import com.smartanimals.network.ChickenPerchSyncS2C;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.animal.chicken.Chicken;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ChickenPerchClient {
    private static final long UNINITIALIZED_TICK = Long.MIN_VALUE;
    private static final Map<UUID, PerchState> STATES = new HashMap<>();

    private static final class PerchState {
        private long startGameTime;
        private final int initialAgeTicks;

        private PerchState(long startGameTime, int initialAgeTicks) {
            this.startGameTime = startGameTime;
            this.initialAgeTicks = initialAgeTicks;
        }
    }

    private ChickenPerchClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                ChickenPerchSyncS2C.ChickenPerchPayload.TYPE,
                (payload, context) -> context.client().execute(() -> {
                    if (!payload.active()) {
                        STATES.remove(payload.entityUuid());
                        return;
                    }

                    ClientLevel level = context.client().level;
                    long startGameTime = level == null
                            ? UNINITIALIZED_TICK
                            : level.getGameTime() - payload.ageTicks();
                    STATES.put(
                            payload.entityUuid(),
                            new PerchState(startGameTime, payload.ageTicks())
                    );
                })
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> STATES.clear());
    }

    public static boolean isPerching(Chicken chicken) {
        return STATES.containsKey(chicken.getUUID());
    }

    public static float perchAge(Chicken chicken, float partialTick) {
        PerchState state = STATES.get(chicken.getUUID());
        if (state == null) {
            return 0.0F;
        }

        long gameTime = chicken.level().getGameTime();
        if (state.startGameTime == UNINITIALIZED_TICK) {
            state.startGameTime = gameTime - state.initialAgeTicks;
        }
        long elapsedTicks = Math.max(0L, gameTime - state.startGameTime);
        return (elapsedTicks + partialTick) / 20.0F;
    }
}
