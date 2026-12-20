package com.smartanimals.network;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.MechanicStore;
import com.smartanimals.mechanics.MechanicWorldData;
import com.smartanimals.mechanics.Mechanics;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class MechanicsStateS2C {

    private MechanicsStateS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(MechanicsStatePayload.TYPE, MechanicsStatePayload.STREAM_CODEC);
    }

    public static void send(ServerPlayer player) {
        if (player == null || !ServerPlayNetworking.canSend(player, MechanicsStatePayload.TYPE)) {
            return;
        }
        MechanicWorldData world = MechanicWorldData.get(player.level());
        Map<String, Boolean> global = MechanicStore.globalAll();

        List<String> worldOn = new ArrayList<>();
        List<String> worldOff = new ArrayList<>();
        split(world.overrides(), worldOn, worldOff);

        List<String> globalOn = new ArrayList<>();
        List<String> globalOff = new ArrayList<>();
        split(global, globalOn, globalOff);

        ServerPlayNetworking.send(player, new MechanicsStatePayload(
                new ArrayList<>(MechanicStore.discovered(player.getUUID())),
                new ArrayList<>(MechanicStore.deathUnlocked(player.getUUID())),
                worldOn, worldOff, globalOn, globalOff,
                Mechanics.vanillaGoldPickup(),
                MechanicStore.difficultyPreset(),
                MechanicStore.difficultyEase(),
                Mechanics.isWorldOwner(player)));
    }

    private static void split(Map<String, Boolean> values, List<String> on, List<String> off) {
        for (Map.Entry<String, Boolean> entry : values.entrySet()) {
            if (Mechanic.byId(entry.getKey()) == null) {
                continue;
            }
            (entry.getValue() ? on : off).add(entry.getKey());
        }
    }

    public record MechanicsStatePayload(List<String> discovered, List<String> deathUnlocked,
                                        List<String> worldOn, List<String> worldOff,
                                        List<String> globalOn, List<String> globalOff,
                                        boolean goldPickup,
                                        String difficultyPreset, double difficultyEase,
                                        boolean canEdit) implements CustomPacketPayload {

        public static final Type<MechanicsStatePayload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "mechanics_state"));
        public static final StreamCodec<FriendlyByteBuf, MechanicsStatePayload> STREAM_CODEC =
                StreamCodec.ofMember(MechanicsStatePayload::write, MechanicsStatePayload::new);

        MechanicsStatePayload(FriendlyByteBuf buf) {
            this(readList(buf), readList(buf), readList(buf), readList(buf), readList(buf), readList(buf),
                    buf.readBoolean(), buf.readUtf(32), buf.readDouble(), buf.readBoolean());
        }

        private static List<String> readList(FriendlyByteBuf buf) {
            int n = buf.readVarInt();
            List<String> out = new ArrayList<>(Math.max(0, n));
            for (int i = 0; i < n; i++) {
                out.add(buf.readUtf());
            }
            return out;
        }

        private void write(FriendlyByteBuf buf) {
            writeList(buf, discovered);
            writeList(buf, deathUnlocked);
            writeList(buf, worldOn);
            writeList(buf, worldOff);
            writeList(buf, globalOn);
            writeList(buf, globalOff);
            buf.writeBoolean(goldPickup);
            buf.writeUtf(difficultyPreset == null ? "normal" : difficultyPreset, 32);
            buf.writeDouble(difficultyEase);
            buf.writeBoolean(canEdit);
        }

        private static void writeList(FriendlyByteBuf buf, List<String> values) {
            buf.writeVarInt(values.size());
            for (String value : values) {
                buf.writeUtf(value == null ? "" : value);
            }
        }

        @Override
        public Type<MechanicsStatePayload> type() {
            return TYPE;
        }
    }
}