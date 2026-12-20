package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.chicken.Chicken;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.UUID;

public final class ChickenPerchSyncS2C {
    private static final Map<Chicken, Long> ACTIVE_START_TICKS = new WeakHashMap<>();

    private ChickenPerchSyncS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay()
                .register(ChickenPerchPayload.TYPE, ChickenPerchPayload.STREAM_CODEC);

        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity instanceof Chicken chicken) {
                Long startTick = ACTIVE_START_TICKS.get(chicken);
                if (startTick != null) {
                    send(player, chicken, true, elapsedTicks(chicken, startTick));
                }
            }
        });

        EntityTrackingEvents.STOP_TRACKING.register((entity, player) -> {
            if (entity instanceof Chicken chicken) {
                send(player, chicken, false, 0);
            }
        });
    }

    public static void start(Chicken chicken) {
        if (chicken.level().isClientSide() || ACTIVE_START_TICKS.containsKey(chicken)) {
            return;
        }

        long startTick = chicken.level().getGameTime();
        ACTIVE_START_TICKS.put(chicken, startTick);
        for (ServerPlayer player : PlayerLookup.tracking(chicken)) {
            send(player, chicken, true, 0);
        }
    }

    public static void stop(Chicken chicken) {
        if (chicken.level().isClientSide() || ACTIVE_START_TICKS.remove(chicken) == null) {
            return;
        }

        for (ServerPlayer player : PlayerLookup.tracking(chicken)) {
            send(player, chicken, false, 0);
        }
    }

    private static int elapsedTicks(Chicken chicken, long startTick) {
        return (int) Math.min(Integer.MAX_VALUE,
                Math.max(0L, chicken.level().getGameTime() - startTick));
    }

    private static void send(ServerPlayer player, Chicken chicken, boolean active, int ageTicks) {
        if (ServerPlayNetworking.canSend(player, ChickenPerchPayload.TYPE)) {
            ServerPlayNetworking.send(
                    player,
                    new ChickenPerchPayload(chicken.getUUID(), active, ageTicks)
            );
        }
    }

    public record ChickenPerchPayload(UUID entityUuid, boolean active, int ageTicks)
            implements CustomPacketPayload {
        public static final Type<ChickenPerchPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "chicken_perch_sync"));
        public static final StreamCodec<FriendlyByteBuf, ChickenPerchPayload> STREAM_CODEC =
                StreamCodec.ofMember(ChickenPerchPayload::write, ChickenPerchPayload::new);

        ChickenPerchPayload(FriendlyByteBuf buf) {
            this(buf.readUUID(), buf.readBoolean(), buf.readVarInt());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUUID(entityUuid);
            buf.writeBoolean(active);
            buf.writeVarInt(ageTicks);
        }

        @Override
        public Type<ChickenPerchPayload> type() {
            return TYPE;
        }
    }
}
