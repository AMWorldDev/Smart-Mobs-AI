package com.smartanimals.ai;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SilverfishSwarmAlert {

    private static final double ALERT_RADIUS = 8.0D;
    private static final double ALERT_RADIUS_SQUARED = ALERT_RADIUS * ALERT_RADIUS;
    private static final long UPDATE_INTERVAL_TICKS = 10L;
    private static final long WAVE_INTERVAL_TICKS = 40L;
    private static final long LOST_TARGET_TIMEOUT_TICKS = 20L * 20L;
    private static final TargetingConditions ALERT_TARGET_CONDITIONS =
            TargetingConditions.forCombat().range(ALERT_RADIUS);
    private static final BlockPos[] SEARCH_OFFSETS = createSearchOffsets();

    private static final Map<ServerLevel, SilverfishSwarmAlert> INSTANCES = new HashMap<>();

    private final Map<UUID, Operation> operationsById = new HashMap<>();
    private final Map<UUID, Operation> operationsByTarget = new HashMap<>();
    private final Map<UUID, Operation> operationsByParticipant = new HashMap<>();
    private final ArrayList<UUID> participantQueue = new ArrayList<>();
    private final Map<Long, Boolean> loadedChunkCache = new HashMap<>(16);

    private SilverfishSwarmAlert() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(SilverfishSwarmAlert::tickLevel);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> INSTANCES.clear());
    }

    @SuppressWarnings("resource")
    public static void onSilverfishTick(Silverfish silverfish) {
        if (silverfish.tickCount % UPDATE_INTERVAL_TICKS != 0L) {
            return;
        }

        Level entityLevel = silverfish.level();
        if (entityLevel.isClientSide()) {
            return;
        }
        ServerLevel level = (ServerLevel) entityLevel;

        LivingEntity target = silverfish.getTarget();
        if (!silverfish.isAlive()
                || target == null
                || !target.isAlive()
                || !ALERT_TARGET_CONDITIONS.test(level, silverfish, target)
                || silverfish.distanceToSqr(target) > ALERT_RADIUS_SQUARED
                || !silverfish.hasLineOfSight(target)) {
            return;
        }

        SilverfishSwarmAlert alert = INSTANCES.computeIfAbsent(
                level, ignored -> new SilverfishSwarmAlert());
        UUID participantId = silverfish.getUUID();
        Operation participantOperation = alert.operationsByParticipant.get(participantId);
        if (participantOperation != null
                && !participantOperation.targetId.equals(target.getUUID())) {
            return;
        }

        Operation operation = alert.operationsByTarget.get(target.getUUID());
        if (operation == null) {
            long gameTime = level.getGameTime();
            operation = new Operation(
                    target.getUUID(),
                    participantId,
                    BlockPos.containing(silverfish.position()),
                    gameTime
            );
            alert.operationsById.put(operation.id, operation);
            alert.operationsByTarget.put(target.getUUID(), operation);
        }

        operation.lastSeenTick = level.getGameTime();
        alert.addParticipant(operation, silverfish, target);
    }

    @SuppressWarnings("resource")
    public static boolean isInOperation(Silverfish silverfish) {
        if (!(silverfish.level() instanceof ServerLevel level)) {
            return false;
        }
        SilverfishSwarmAlert alert = INSTANCES.get(level);
        return alert != null
                && alert.operationsByParticipant.containsKey(silverfish.getUUID());
    }

    private static void tickLevel(ServerLevel level) {
        long gameTime = level.getGameTime();
        SilverfishSwarmAlert alert = INSTANCES.get(level);
        if (alert != null) {
            alert.tickOperations(level, gameTime);
        }
    }

    private void tickOperations(ServerLevel level, long gameTime) {
        Iterator<Map.Entry<UUID, Operation>> iterator =
                operationsById.entrySet().iterator();
        while (iterator.hasNext()) {
            Operation operation = iterator.next().getValue();
            if (gameTime - operation.lastSeenTick >= LOST_TARGET_TIMEOUT_TICKS) {
                finishOperation(level, operation);
                iterator.remove();
                continue;
            }

            if (gameTime - operation.lastUpdateTick >= UPDATE_INTERVAL_TICKS) {
                operation.lastUpdateTick = gameTime;
                pruneParticipants(level, operation);

                Entity targetEntity = level.getEntity(operation.targetId);
                LivingEntity target = targetEntity instanceof LivingEntity livingEntity
                        && livingEntity.isAlive()
                        ? livingEntity
                        : null;

                if (target != null && isTargetRediscovered(level, operation, target)) {
                    operation.lastSeenTick = gameTime;
                }

                if (target != null) {
                    propagateAlert(level, operation, target);
                    maintainSharedTarget(level, operation, target);
                }
            }

            if (gameTime >= operation.nextWaveTick && !operation.wavesExhausted) {
                releaseNextWave(level, operation, gameTime);
            }
        }
    }

    private boolean isTargetRediscovered(
            ServerLevel level,
            Operation operation,
            LivingEntity target
    ) {
        for (UUID participantId : operation.participants) {
            Entity entity = level.getEntity(participantId);
            if (entity instanceof Silverfish silverfish
                    && silverfish.isAlive()
                    && silverfish.distanceToSqr(target) <= ALERT_RADIUS_SQUARED
                    && ALERT_TARGET_CONDITIONS.test(level, silverfish, target)
                    && silverfish.hasLineOfSight(target)) {
                return true;
            }
        }
        return false;
    }

    private void propagateAlert(
            ServerLevel level,
            Operation operation,
            LivingEntity target
    ) {
        participantQueue.clear();
        participantQueue.addAll(operation.unpropagatedParticipants);

        for (UUID participantId : participantQueue) {
            Entity entity = level.getEntity(participantId);
            if (!(entity instanceof Silverfish source) || !source.isAlive()) {
                continue;
            }
            if (!operation.propagatedParticipants.add(participantId)) {
                operation.unpropagatedParticipants.remove(participantId);
                continue;
            }
            operation.unpropagatedParticipants.remove(participantId);

            for (Silverfish nearby : level.getEntitiesOfClass(
                    Silverfish.class,
                    source.getBoundingBox().inflate(ALERT_RADIUS),
                    Silverfish::isAlive)) {
                if (source.distanceToSqr(nearby) <= ALERT_RADIUS_SQUARED) {
                    addParticipant(operation, nearby, target);
                }
            }
        }
        participantQueue.clear();
    }

    private void maintainSharedTarget(
            ServerLevel level,
            Operation operation,
            LivingEntity target
    ) {
        for (UUID participantId : operation.participants) {
            Entity entity = level.getEntity(participantId);
            if (entity instanceof Silverfish silverfish
                    && silverfish.isAlive()
                    && target.canBeSeenByAnyone()
                    && silverfish.canAttack(target)
                    && silverfish.getTarget() != target) {
                silverfish.setTarget(target);
            }
        }
    }

    private void releaseNextWave(
            ServerLevel level,
            Operation operation,
            long gameTime
    ) {
        operation.nextWaveTick = gameTime + WAVE_INTERVAL_TICKS;
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)
                || !level.getGameRules().get(GameRules.BLOCK_DROPS)) {
            return;
        }

        Silverfish breaker = findLoadedParticipant(level, operation);
        if (breaker == null) {
            return;
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        boolean incompleteSearch = false;
        loadedChunkCache.clear();
        for (BlockPos offset : SEARCH_OFFSETS) {
            cursor.set(
                    operation.origin.getX() + offset.getX(),
                    operation.origin.getY() + offset.getY(),
                    operation.origin.getZ() + offset.getZ()
            );
            long positionKey = cursor.asLong();
            if (operation.usedInfestedBlocks.contains(positionKey)) {
                continue;
            }

            int chunkX = cursor.getX() >> 4;
            int chunkZ = cursor.getZ() >> 4;
            long chunkKey = ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
            Boolean loaded = loadedChunkCache.get(chunkKey);
            if (loaded == null) {
                loaded = level.getChunkSource().hasChunk(chunkX, chunkZ);
                loadedChunkCache.put(chunkKey, loaded);
            }
            if (!loaded) {
                incompleteSearch = true;
                continue;
            }

            BlockState state = level.getBlockState(cursor);
            if (!(state.getBlock() instanceof InfestedBlock)) {
                continue;
            }

            operation.usedInfestedBlocks.add(positionKey);
            level.destroyBlock(cursor, true, breaker);
            return;
        }

        loadedChunkCache.clear();
        operation.wavesExhausted = !incompleteSearch;
    }

    private void pruneParticipants(ServerLevel level, Operation operation) {
        Iterator<UUID> iterator = operation.participants.iterator();
        while (iterator.hasNext()) {
            UUID participantId = iterator.next();
            Entity entity = level.getEntity(participantId);
            if (entity instanceof Silverfish silverfish && silverfish.isAlive()) {
                continue;
            }

            iterator.remove();
            operation.unpropagatedParticipants.remove(participantId);
            operation.propagatedParticipants.remove(participantId);
            operationsByParticipant.remove(participantId, operation);
        }
    }

    private static BlockPos[] createSearchOffsets() {
        ArrayList<BlockPos> offsets = new ArrayList<>();
        int radius = (int) ALERT_RADIUS;
        for (int y = -radius; y <= radius; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z <= ALERT_RADIUS_SQUARED) {
                        offsets.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return offsets.toArray(BlockPos[]::new);
    }

    private Silverfish findLoadedParticipant(ServerLevel level, Operation operation) {
        Silverfish loadedParticipant = null;
        for (UUID participantId : operation.participants) {
            Entity entity = level.getEntity(participantId);
            if (entity instanceof Silverfish silverfish && silverfish.isAlive()) {
                if (participantId.equals(operation.initiatorId)) {
                    return silverfish;
                }
                loadedParticipant = silverfish;
            }
        }
        return loadedParticipant;
    }

    private void addParticipant(
            Operation operation,
            Silverfish silverfish,
            LivingEntity target
    ) {
        if (!silverfish.isAlive()
                || !target.isAlive()
                || !target.canBeSeenByAnyone()
                || !silverfish.canAttack(target)) {
            return;
        }

        UUID participantId = silverfish.getUUID();
        Operation existingOperation = operationsByParticipant.get(participantId);
        if (existingOperation != null && existingOperation != operation) {
            return;
        }

        if (operation.participants.add(participantId)) {
            operation.unpropagatedParticipants.add(participantId);
            operationsByParticipant.put(participantId, operation);
        }
        silverfish.setTarget(target);
    }

    private void finishOperation(ServerLevel level, Operation operation) {
        for (UUID participantId : operation.participants) {
            Entity entity = level.getEntity(participantId);
            if (entity instanceof Silverfish silverfish) {
                LivingEntity currentTarget = silverfish.getTarget();
                if (currentTarget != null
                        && currentTarget.getUUID().equals(operation.targetId)) {
                    silverfish.setTarget(null);
                }
            }
            operationsByParticipant.remove(participantId, operation);
        }
        operation.participants.clear();
        operation.unpropagatedParticipants.clear();
        operation.propagatedParticipants.clear();
        operation.usedInfestedBlocks.clear();
        operationsByTarget.remove(operation.targetId, operation);
    }

    private static final class Operation {
        private final UUID id = UUID.randomUUID();
        private final UUID targetId;
        private final UUID initiatorId;
        private final BlockPos origin;
        private final Set<UUID> participants = new HashSet<>();
        private final Set<UUID> unpropagatedParticipants = new HashSet<>();
        private final Set<UUID> propagatedParticipants = new HashSet<>();
        private final Set<Long> usedInfestedBlocks = new HashSet<>();
        private long lastSeenTick;
        private long lastUpdateTick;
        private long nextWaveTick;
        private boolean wavesExhausted;

        private Operation(
                UUID targetId,
                UUID initiatorId,
                BlockPos origin,
                long gameTime
        ) {
            this.targetId = targetId;
            this.initiatorId = initiatorId;
            this.origin = origin.immutable();
            this.lastSeenTick = gameTime;
            this.lastUpdateTick = gameTime - UPDATE_INTERVAL_TICKS;
            this.nextWaveTick = gameTime + WAVE_INTERVAL_TICKS;
        }
    }
}
