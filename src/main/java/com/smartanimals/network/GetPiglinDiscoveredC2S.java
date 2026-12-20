package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import com.smartanimals.ai.PiglinTradeData;

public final class GetPiglinDiscoveredC2S {
    private GetPiglinDiscoveredC2S() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(GetPiglinDiscoveredPayload.TYPE, GetPiglinDiscoveredPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(GetPiglinDiscoveredPayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            if (player == null || player.level() == null) return;
            if (!(player.level() instanceof net.minecraft.server.level.ServerLevel)) return;
            net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) player.level();
            PiglinDiscoveredS2C.send(player, new java.util.ArrayList<>(PiglinTradeData.get(level).getDiscovered(player.getUUID())));
        });
    }

    public record GetPiglinDiscoveredPayload() implements CustomPacketPayload {
        public static final Type<GetPiglinDiscoveredPayload> TYPE = new Type<>(Identifier.tryBuild("smartanimals", "get_piglin_discovered"));
        public static final StreamCodec<FriendlyByteBuf, GetPiglinDiscoveredPayload> STREAM_CODEC = StreamCodec.unit(new GetPiglinDiscoveredPayload());
        public GetPiglinDiscoveredPayload(FriendlyByteBuf buf) { this(); }
        @Override
        public Type<GetPiglinDiscoveredPayload> type() { return TYPE; }
    }
}