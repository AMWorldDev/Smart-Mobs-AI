package com.smartanimals.network;

import com.smartanimals.ai.BarterDataSnapshot;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class BarterSyncS2C {

    private BarterSyncS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(BarterSyncPayload.TYPE, BarterSyncPayload.STREAM_CODEC);
    }

    public static void sendToClient(ServerPlayer player, BarterDataSnapshot snapshot) {
        if (player == null || snapshot == null) {
            return;
        }
        if (!ServerPlayNetworking.canSend(player, BarterSyncPayload.TYPE)) {
            return;
        }
        ServerPlayNetworking.send(player, new BarterSyncPayload(snapshot));
    }

    public record BarterSyncPayload(BarterDataSnapshot snapshot) implements CustomPacketPayload {
        public static final Type<BarterSyncPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "barter_sync"));
        public static final StreamCodec<FriendlyByteBuf, BarterSyncPayload> STREAM_CODEC =
                StreamCodec.ofMember(BarterSyncPayload::write, BarterSyncPayload::new);

        BarterSyncPayload(FriendlyByteBuf buf) {
            this(BarterDataSnapshot.read(buf));
        }

        private void write(FriendlyByteBuf buf) {
            snapshot.write(buf);
        }

        @Override
        public Type<BarterSyncPayload> type() {
            return TYPE;
        }
    }
}
