package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class DiscoveryS2C {

    private DiscoveryS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(
                DiscoveryPayload.TYPE,
                DiscoveryPayload.STREAM_CODEC
        );
    }

    public static void send(ServerPlayer player, String mechanicId, String mobId, String cause) {
        if (player == null || mechanicId == null) {
            return;
        }
        if (!ServerPlayNetworking.canSend(player, DiscoveryPayload.TYPE)) {
            return;
        }
        ServerPlayNetworking.send(
                player,
                new DiscoveryPayload(
                        mechanicId,
                        mobId == null ? "" : mobId,
                        cause == null ? "witness" : cause
                )
        );
    }

    public record DiscoveryPayload(
            String mechanicId,
            String mobId,
            String cause
    ) implements CustomPacketPayload {
        public static final Type<DiscoveryPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "discovery"));
        public static final StreamCodec<FriendlyByteBuf, DiscoveryPayload> STREAM_CODEC =
                StreamCodec.ofMember(DiscoveryPayload::write, DiscoveryPayload::new);

        DiscoveryPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(), buf.readUtf(), buf.readUtf());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(mechanicId);
            buf.writeUtf(mobId);
            buf.writeUtf(cause);
        }

        @Override
        public Type<DiscoveryPayload> type() {
            return TYPE;
        }
    }
}