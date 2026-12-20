package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class GameplayTipS2C {

    private GameplayTipS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(
                GameplayTipPayload.TYPE,
                GameplayTipPayload.STREAM_CODEC
        );
    }

    public static void send(ServerPlayer player, String tipKey, String mobId) {
        send(player, tipKey, mobId, "", true);
    }

    public static void send(ServerPlayer player, String tipKey, String mobId, String argKey) {
        send(player, tipKey, mobId, argKey, true);
    }

    public static void send(ServerPlayer player, String tipKey, String mobId, String argKey, boolean notice) {
        if (player == null) {
            return;
        }
        if (!ServerPlayNetworking.canSend(player, GameplayTipPayload.TYPE)) {
            return;
        }
        ServerPlayNetworking.send(
                player,
                new GameplayTipPayload(
                        tipKey,
                        mobId == null ? "" : mobId,
                        argKey == null ? "" : argKey,
                        notice
                )
        );
    }

    public record GameplayTipPayload(
            String tipKey,
            String mobId,
            String argKey,
            boolean notice
    ) implements CustomPacketPayload {
        public static final Type<GameplayTipPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "gameplay_tip"));
        public static final StreamCodec<FriendlyByteBuf, GameplayTipPayload> STREAM_CODEC =
                StreamCodec.ofMember(GameplayTipPayload::write, GameplayTipPayload::new);

        GameplayTipPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readBoolean());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(tipKey);
            buf.writeUtf(mobId);
            buf.writeUtf(argKey);
            buf.writeBoolean(notice);
        }

        @Override
        public Type<GameplayTipPayload> type() {
            return TYPE;
        }
    }
}
