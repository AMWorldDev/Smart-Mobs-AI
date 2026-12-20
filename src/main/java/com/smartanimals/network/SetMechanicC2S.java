package com.smartanimals.network;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class SetMechanicC2S {

    private SetMechanicC2S() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(SetMechanicPayload.TYPE, SetMechanicPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetMechanicPayload.TYPE, (payload, ctx) ->
                ctx.server().execute(() -> {
                    ServerPlayer player = ctx.player();
                    Mechanic mechanic = Mechanic.byId(payload.mechanic());
                    if (mechanic == null || !Mechanics.canSwitch(player, mechanic)) {
                        MechanicsStateS2C.send(player);
                        return;
                    }
                    Mechanics.set(player.level(), mechanic, payload.worldScope(), payload.enabled());
                    MechanicsStateS2C.send(player);
                }));
    }

    public record SetMechanicPayload(String mechanic, boolean worldScope, boolean enabled) implements CustomPacketPayload {

        public static final Type<SetMechanicPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "set_mechanic"));
        public static final StreamCodec<FriendlyByteBuf, SetMechanicPayload> STREAM_CODEC =
                StreamCodec.ofMember(SetMechanicPayload::write, SetMechanicPayload::new);

        SetMechanicPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(64), buf.readBoolean(), buf.readBoolean());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(mechanic == null ? "" : mechanic, 64);
            buf.writeBoolean(worldScope);
            buf.writeBoolean(enabled);
        }

        @Override
        public Type<SetMechanicPayload> type() {
            return TYPE;
        }
    }
}