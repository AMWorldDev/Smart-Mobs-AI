package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class MessageHistoryEventS2C {

    private MessageHistoryEventS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(MessageHistoryEventPayload.TYPE, MessageHistoryEventPayload.STREAM_CODEC);
    }

    public static void send(ServerPlayer player, String mobId, String description, boolean chat) {
        send(player, mobId, description, chat, com.smartanimals.util.MessageSource.UNKNOWN);
    }

    public static void send(ServerPlayer player, String mobId, String description, boolean chat, int source) {
        send(player, mobId, description, chat, source, com.smartanimals.util.MessageCause.UNKNOWN);
    }

    public static void send(ServerPlayer player, String mobId, String description, boolean chat,
                            int source, int cause) {
        if (player == null) return;
        if (!ServerPlayNetworking.canSend(player, MessageHistoryEventPayload.TYPE)) return;
        ServerPlayNetworking.send(player, new MessageHistoryEventPayload(mobId, description, chat, source, cause));
    }

    public record MessageHistoryEventPayload(String mobId, String description, boolean chat,
                                             int source, int cause) implements CustomPacketPayload {
        public static final Type<MessageHistoryEventPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "history_event"));
        public static final StreamCodec<FriendlyByteBuf, MessageHistoryEventPayload> STREAM_CODEC =
                StreamCodec.ofMember(MessageHistoryEventPayload::write, MessageHistoryEventPayload::new);

        MessageHistoryEventPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
        }

        public MessageHistoryEventPayload(String mobId, String description, boolean chat, int source) {
            this(mobId, description, chat, source, com.smartanimals.util.MessageCause.UNKNOWN);
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(mobId);
            buf.writeUtf(description);
            buf.writeBoolean(chat);
            buf.writeVarInt(source);
            buf.writeVarInt(cause);
        }

        @Override
        public Type<MessageHistoryEventPayload> type() {
            return TYPE;
        }
    }
}
