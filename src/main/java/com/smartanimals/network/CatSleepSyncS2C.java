package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class CatSleepSyncS2C {

    private CatSleepSyncS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay()
                .register(CatSleepPayload.TYPE, CatSleepPayload.STREAM_CODEC);
    }

    public static void sendToTracking(Entity entity, boolean active) {
        sendToTracking(entity, active, false);
    }

    public static void sendToTracking(Entity entity, boolean active, boolean manual) {
        if (entity == null) {
            return;
        }
        int id = entity.getId();
        for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            if (ServerPlayNetworking.canSend(player, CatSleepPayload.TYPE)) {
                ServerPlayNetworking.send(player, new CatSleepPayload(id, active, manual));
            }
        }
    }

    public record CatSleepPayload(int entityId, boolean active, boolean manual) implements CustomPacketPayload {
        public static final Type<CatSleepPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "cat_sleep_sync"));
        public static final StreamCodec<FriendlyByteBuf, CatSleepPayload> STREAM_CODEC =
                StreamCodec.ofMember(CatSleepPayload::write, CatSleepPayload::new);

        CatSleepPayload(FriendlyByteBuf buf) {
            this(buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
            buf.writeBoolean(active);
            buf.writeBoolean(manual);
        }

        @Override
        public Type<CatSleepPayload> type() {
            return TYPE;
        }
    }
}
