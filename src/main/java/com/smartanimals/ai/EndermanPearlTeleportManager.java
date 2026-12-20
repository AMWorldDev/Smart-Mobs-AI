package com.smartanimals.ai;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class EndermanPearlTeleportManager {
    private static final int TELEPORT_DELAY_TICKS = 40;
    private static final String EYE_MARKER = "smartanimals:enderman_teleport_eye";
    private static final String TAG_SEQUENCE_ACTIVE = "SmartAnimalsEndermanPearlTeleport";
    private static final String TAG_PREVIOUS_NO_AI = "SmartAnimalsEndermanPreviousNoAI";
    private static final String TAG_PREVIOUS_NO_GRAVITY = "SmartAnimalsEndermanPreviousNoGravity";

    private static final Map<UUID, TeleportSequence> ACTIVE = new HashMap<>();

    private EndermanPearlTeleportManager() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(EndermanPearlTeleportManager::tickLevel);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && isMarkedEye(item)) {
                item.discard();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearAll());
    }

    public static boolean start(Enderman enderman, ServerPlayer player, Vec3 destination) {
        if (!(enderman.level() instanceof ServerLevel level)
                || !enderman.isAlive()
                || ACTIVE.containsKey(enderman.getUUID())) {
            return false;
        }

        ItemEntity eye = new ItemEntity(
                level,
                destination.x,
                destination.y + 2.5D,
                destination.z,
                new ItemStack(Items.ENDER_EYE)
        );
        eye.setNoGravity(true);
        eye.setPickUpDelay(TELEPORT_DELAY_TICKS + 1);
        level.addFreshEntity(eye);
        eye.setCustomName(Component.literal(EYE_MARKER));
        eye.setCustomNameVisible(false);

        TeleportSequence sequence = new TeleportSequence(
                enderman,
                player.getUUID(),
                destination,
                new Vec3(enderman.getX(), enderman.getY(), enderman.getZ()),
                eye,
                enderman.isNoAi(),
                enderman.isNoGravity()
        );
        ACTIVE.put(enderman.getUUID(), sequence);

        enderman.setInvisible(true);
        enderman.setNoAi(true);
        enderman.setNoGravity(true);
        enderman.setDeltaMovement(Vec3.ZERO);
        sendPortalParticles(level, sequence.origin);
        return true;
    }

    public static boolean isActive(Enderman enderman) {
        TeleportSequence sequence = ACTIVE.get(enderman.getUUID());
        return sequence != null && sequence.enderman == enderman;
    }

    public static void saveState(Enderman enderman, ValueOutput output) {
        TeleportSequence sequence = ACTIVE.get(enderman.getUUID());
        if (sequence == null || sequence.enderman != enderman) {
            return;
        }
        output.putBoolean(TAG_SEQUENCE_ACTIVE, true);
        output.putBoolean(TAG_PREVIOUS_NO_AI, sequence.previousNoAi);
        output.putBoolean(TAG_PREVIOUS_NO_GRAVITY, sequence.previousNoGravity);
    }

    public static void restoreAfterLoad(Enderman enderman, ValueInput input) {
        if (!input.getBooleanOr(TAG_SEQUENCE_ACTIVE, false)) {
            return;
        }

        TeleportSequence sequence = ACTIVE.remove(enderman.getUUID());
        if (sequence != null) {
            discardEye(sequence);
            restoreProperties(sequence);
        }

        enderman.setInvisible(false);
        enderman.setNoAi(input.getBooleanOr(TAG_PREVIOUS_NO_AI, false));
        enderman.setNoGravity(input.getBooleanOr(TAG_PREVIOUS_NO_GRAVITY, false));
    }

    public static boolean isMarkedEye(ItemEntity item) {
        Component name = item.getCustomName();
        return name != null && EYE_MARKER.equals(name.getString());
    }

    private static void tickLevel(ServerLevel level) {
        if (ACTIVE.isEmpty()) {
            return;
        }

        for (TeleportSequence sequence : new ArrayList<>(ACTIVE.values())) {
            if (sequence.enderman.level() != level) {
                continue;
            }
            if (sequence.enderman.isRemoved() || !sequence.enderman.isAlive()) {
                cancel(sequence);
                continue;
            }

            ServerPlayer player = level.getServer().getPlayerList().getPlayer(sequence.playerId);
            if (player == null || player.level() != level) {
                finish(sequence, level);
                continue;
            }

            sequence.ticks++;
            sequence.enderman.setPos(sequence.origin);
            sequence.enderman.setDeltaMovement(Vec3.ZERO);

            sequence.eye.setPos(
                    sequence.destination.x,
                    sequence.destination.y + 2.5D,
                    sequence.destination.z
            );
            sequence.eye.setDeltaMovement(Vec3.ZERO);
            if (sequence.ticks % 2 == 0) {
                sendPortalParticles(level, sequence.eye.position());
            }
            if (sequence.ticks >= TELEPORT_DELAY_TICKS) {
                finish(sequence, level);
            }
        }
    }

    private static void finish(TeleportSequence sequence, ServerLevel level) {
        if (!ACTIVE.remove(sequence.enderman.getUUID(), sequence)) {
            return;
        }

        discardEye(sequence);
        Enderman enderman = sequence.enderman;
        boolean teleported = enderman.teleport(
                sequence.destination.x,
                sequence.destination.y,
                sequence.destination.z
        );
        restoreProperties(sequence);

        if (teleported) {
            sendPortalParticles(level, enderman.position());
        } else {
            level.playSound(
                    null,
                    enderman.getX(),
                    enderman.getY(),
                    enderman.getZ(),
                    SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.HOSTILE,
                    1.0F,
                    1.0F
            );
            sendPortalParticles(level, enderman.position());
        }
    }

    private static void cancel(TeleportSequence sequence) {
        if (ACTIVE.remove(sequence.enderman.getUUID(), sequence)) {
            discardEye(sequence);
            restoreProperties(sequence);
        }
    }

    private static void clearAll() {
        for (TeleportSequence sequence : new ArrayList<>(ACTIVE.values())) {
            cancel(sequence);
        }
    }

    private static void restoreProperties(TeleportSequence sequence) {
        Enderman enderman = sequence.enderman;
        enderman.setInvisible(false);
        enderman.setNoAi(sequence.previousNoAi);
        enderman.setNoGravity(sequence.previousNoGravity);
        enderman.setDeltaMovement(Vec3.ZERO);
    }

    private static void discardEye(TeleportSequence sequence) {
        if (!sequence.eye.isRemoved()) {
            sequence.eye.discard();
        }
    }

    private static void sendPortalParticles(ServerLevel level, Vec3 position) {
        level.sendParticles(
                ParticleTypes.PORTAL,
                position.x,
                position.y + 1.0D,
                position.z,
                16,
                0.35D,
                0.55D,
                0.35D,
                0.1D
        );
    }

    private static final class TeleportSequence {
        private final Enderman enderman;
        private final UUID playerId;
        private final Vec3 destination;
        private final Vec3 origin;
        private final ItemEntity eye;
        private final boolean previousNoAi;
        private final boolean previousNoGravity;
        private int ticks;

        private TeleportSequence(
                Enderman enderman,
                UUID playerId,
                Vec3 destination,
                Vec3 origin,
                ItemEntity eye,
                boolean previousNoAi,
                boolean previousNoGravity
        ) {
            this.enderman = enderman;
            this.playerId = playerId;
            this.destination = destination;
            this.origin = origin;
            this.eye = eye;
            this.previousNoAi = previousNoAi;
            this.previousNoGravity = previousNoGravity;
        }
    }
}
