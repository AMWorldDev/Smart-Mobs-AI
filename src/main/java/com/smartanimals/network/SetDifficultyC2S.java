package com.smartanimals.network;

import com.smartanimals.mechanics.Difficulty;
import com.smartanimals.mechanics.Mechanics;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class SetDifficultyC2S {

    private SetDifficultyC2S() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(SetDifficultyPayload.TYPE, SetDifficultyPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetDifficultyPayload.TYPE, (payload, ctx) ->
                ctx.server().execute(() -> {
                    ServerPlayer player = ctx.player();
                    Difficulty.Preset preset = Difficulty.Preset.byId(payload.preset());
                    if (preset == null || !Mechanics.isWorldOwner(player)) {
                        MechanicsStateS2C.send(player);
                        return;
                    }
                    Difficulty.set(preset, payload.ease());

                    Mechanics.refresh(ctx.player().level());
                    for (ServerPlayer online : ctx.server().getPlayerList().getPlayers()) {
                        MechanicsStateS2C.send(online);
                    }
                }));
    }

    public record SetDifficultyPayload(String preset, double ease) implements CustomPacketPayload {

        public static final Type<SetDifficultyPayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "set_difficulty"));
        public static final StreamCodec<FriendlyByteBuf, SetDifficultyPayload> STREAM_CODEC =
                StreamCodec.ofMember(SetDifficultyPayload::write, SetDifficultyPayload::new);

        SetDifficultyPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(32), buf.readDouble());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(preset == null ? "" : preset, 32);
            buf.writeDouble(ease);
        }

        @Override
        public Type<SetDifficultyPayload> type() {
            return TYPE;
        }
    }
}