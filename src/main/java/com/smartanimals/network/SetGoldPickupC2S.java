package com.smartanimals.network;

import com.smartanimals.mechanics.Mechanics;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class SetGoldPickupC2S {

    private SetGoldPickupC2S() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(SetGoldPickupPayload.TYPE, SetGoldPickupPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetGoldPickupPayload.TYPE, (payload, ctx) ->
                ctx.server().execute(() -> {
                    ServerPlayer player = ctx.player();
                    if (!Mechanics.isWorldOwner(player)) {
                        MechanicsStateS2C.send(player);
                        return;
                    }
                    Mechanics.setVanillaGoldPickup(player.level(), payload.worldScope(), payload.enabled());
                    MechanicsStateS2C.send(player);
                }));
    }

    public record SetGoldPickupPayload(boolean worldScope, boolean enabled) implements CustomPacketPayload {

        public static final Type<SetGoldPickupPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "set_gold_pickup"));
        public static final StreamCodec<FriendlyByteBuf, SetGoldPickupPayload> STREAM_CODEC =
                StreamCodec.ofMember(SetGoldPickupPayload::write, SetGoldPickupPayload::new);

        SetGoldPickupPayload(FriendlyByteBuf buf) {
            this(buf.readBoolean(), buf.readBoolean());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeBoolean(worldScope);
            buf.writeBoolean(enabled);
        }

        @Override
        public Type<SetGoldPickupPayload> type() {
            return TYPE;
        }
    }
}