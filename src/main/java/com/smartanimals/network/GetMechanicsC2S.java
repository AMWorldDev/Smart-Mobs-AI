package com.smartanimals.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class GetMechanicsC2S {

    private GetMechanicsC2S() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(GetMechanicsPayload.TYPE, GetMechanicsPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(GetMechanicsPayload.TYPE, (payload, ctx) ->
                ctx.server().execute(() -> MechanicsStateS2C.send(ctx.player())));
    }

    public record GetMechanicsPayload() implements CustomPacketPayload {
        public static final Type<GetMechanicsPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "get_mechanics"));
        public static final StreamCodec<FriendlyByteBuf, GetMechanicsPayload> STREAM_CODEC =
                StreamCodec.unit(new GetMechanicsPayload());

        public GetMechanicsPayload(FriendlyByteBuf buf) {
            this();
        }

        @Override
        public Type<GetMechanicsPayload> type() {
            return TYPE;
        }
    }
}