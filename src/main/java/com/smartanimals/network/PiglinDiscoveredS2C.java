package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class PiglinDiscoveredS2C {
    private PiglinDiscoveredS2C() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(PiglinDiscoveredPayload.TYPE, PiglinDiscoveredPayload.STREAM_CODEC);
    }

    public static void send(ServerPlayer player, List<String> discovered) {
        if (player == null) return;
        if (!ServerPlayNetworking.canSend(player, PiglinDiscoveredPayload.TYPE)) return;
        ServerPlayNetworking.send(player, new PiglinDiscoveredPayload(
                discovered == null ? List.of() : new ArrayList<>(discovered)));
    }

    public record PiglinDiscoveredPayload(List<String> discovered) implements CustomPacketPayload {
        public static final Type<PiglinDiscoveredPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "piglin_discovered"));
        public static final StreamCodec<FriendlyByteBuf, PiglinDiscoveredPayload> STREAM_CODEC =
                StreamCodec.ofMember(PiglinDiscoveredPayload::write, PiglinDiscoveredPayload::new);

        PiglinDiscoveredPayload(FriendlyByteBuf buf) { this(readList(buf)); }

        private static List<String> readList(FriendlyByteBuf buf) {
            int n = buf.readVarInt();
            List<String> out = new ArrayList<>(n);
            for (int i = 0; i < n; i++) out.add(buf.readUtf());
            return out;
        }
        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(discovered.size());
            for (String id : discovered) buf.writeUtf(id == null ? "" : id);
        }
        @Override
        public Type<PiglinDiscoveredPayload> type() { return TYPE; }
    }
}