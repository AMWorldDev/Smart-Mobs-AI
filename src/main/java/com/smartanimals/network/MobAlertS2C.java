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

public final class MobAlertS2C {

    private MobAlertS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay()
                .register(MobAlertPayload.TYPE, MobAlertPayload.STREAM_CODEC);
    }

    public static void sendToTracking(Entity entity, int glyph) {
        if (entity == null) {
            return;
        }
        int id = entity.getId();
        for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            if (ServerPlayNetworking.canSend(player, MobAlertPayload.TYPE)) {
                ServerPlayNetworking.send(player, new MobAlertPayload(id, glyph));
            }
        }
    }

    public record MobAlertPayload(int entityId, int glyph) implements CustomPacketPayload {
        public static final Type<MobAlertPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "mob_alert"));
        public static final StreamCodec<FriendlyByteBuf, MobAlertPayload> STREAM_CODEC =
                StreamCodec.ofMember(MobAlertPayload::write, MobAlertPayload::new);

        MobAlertPayload(FriendlyByteBuf buf) {
            this(buf.readVarInt(), buf.readVarInt());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
            buf.writeVarInt(glyph);
        }

        @Override
        public Type<MobAlertPayload> type() {
            return TYPE;
        }
    }
}
