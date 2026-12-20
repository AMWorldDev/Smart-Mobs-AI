package com.smartanimals.ai.panic;

import com.smartanimals.ai.FleeWeaponPanicGoal;
import com.smartanimals.ai.WeaponPanicUtil;
import com.smartanimals.config.PanicOptimizationConfig;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public final class PanicManager {

    private static final String OP_ESCAPE = "escape_navigation";

    private static final Map<ServerLevel, PanicManager> INSTANCES = new HashMap<>();

    private final ServerLevel level;
    private final SharedObservationManager observations;
    private final CrowdManager crowds = new CrowdManager();
    private final OperationCache<UUID, ItemStack> threatItems = new OperationCache<>();
    private final SharedObstacleCache obstacles;
    private final OperationExclusionManager exclusions = new OperationExclusionManager();

    private final Map<Integer, Animal> participants = new HashMap<>();
    private final Map<Integer, SoloScan> soloScans = new HashMap<>();
    private final Map<Integer, Long> mobObstacleKey = new HashMap<>();

    private final Map<Long, Set<Long>> obstacleChunks = new HashMap<>();
    private final BlockPos.MutableBlockPos obstacleProbe = new BlockPos.MutableBlockPos();
    private final Set<Integer> panicked = new HashSet<>();

    private final PlayerIntentDetection.Params intentParams;
    private final PlayerThreatEvaluator.Intervals intervals;

    private long playerQueries;
    private long escapeAttempts;
    private long escapeThrottled;

    private PanicManager(ServerLevel level) {
        this.level = level;
        this.obstacles = new SharedObstacleCache(this::removeObstacleIndex);
        this.observations = new SharedObservationManager(
                new PlayerActivityTracker.Params(
                        PanicOptimizationConfig.AFK_THRESHOLD_TICKS,
                        PanicOptimizationConfig.LOW_ACTIVITY_AFTER_TICKS,
                        PanicOptimizationConfig.RESUMING_DURATION_TICKS,
                        PanicOptimizationConfig.MOVE_EPSILON,
                        PanicOptimizationConfig.ACTIVE_SCAN_INTERVAL_TICKS,
                        PanicOptimizationConfig.LOW_ACTIVITY_SCAN_INTERVAL_TICKS,
                        PanicOptimizationConfig.IDLE_SCAN_INTERVAL_TICKS
                ),
                PanicOptimizationConfig.INTENT_HISTORY_SAMPLES
        );
        this.intentParams = new PlayerIntentDetection.Params(
                PanicOptimizationConfig.INTENT_RUN_SPEED,
                PanicOptimizationConfig.INTENT_TOWARD_DOT,
                PanicOptimizationConfig.LOOK_DOT_THRESHOLD,
                PanicOptimizationConfig.INTENT_STATIONARY_SPEED
        );
        this.intervals = new PlayerThreatEvaluator.Intervals(
                PanicOptimizationConfig.ACTIVE_SCAN_INTERVAL_TICKS,
                PanicOptimizationConfig.LOW_ACTIVITY_SCAN_INTERVAL_TICKS,
                PanicOptimizationConfig.IDLE_SCAN_INTERVAL_TICKS
        );
    }

    public static PanicManager get(ServerLevel level) {
        return INSTANCES.computeIfAbsent(level, PanicManager::new);
    }

    public static void registerHooks() {
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            if (!PanicOptimizationConfig.ENABLED) {
                return;
            }
            for (ServerLevel level : server.getAllLevels()) {
                get(level).tick(level.getGameTime());
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> INSTANCES.clear());
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof Animal) {
                get(level).unregisterParticipant(entity.getId());
            }
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> get(level).onChunkUnload(chunk.getPos()));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            markPlayerAction(player, "attack_entity");
            return InteractionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            markPlayerAction(player, "use_item");
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            markPlayerAction(player, "use_block");
            return InteractionResult.PASS;
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            markPlayerAction(player, "attack_block");
            return InteractionResult.PASS;
        });
    }

    public static void markPlayerAction(Player player, String kind) {
        if (!PanicOptimizationConfig.ENABLED || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ServerLevel level = serverPlayer.level();
        get(level).observations.markAction(serverPlayer.getUUID(), level.getGameTime(), kind);
    }

    private void tick(long nowTick) {
        observations.tick(level, this, nowTick);

        threatItems.clear();
        exclusions.clearExpired(nowTick);
        crowds.tick(participants, nowTick);
        unregisterDeadParticipants();
        detectGroupThreats(nowTick);
    }

    public Player findNearestThreat(Animal animal, Predicate<Player> filter) {
        registerParticipant(animal);
        long nowTick = level.getGameTime();
        CrowdController controller = crowds.controllerFor(animal.getId());
        if (controller != null) {

            return controller.threat();
        }
        Player best = null;
        double bestSq = Double.MAX_VALUE;
        for (Player player : soloCandidates(animal, nowTick)) {
            if (isCalm(player) || !filter.test(player)) {
                continue;
            }
            double distSq = animal.distanceToSqr(player);
            if (distSq < bestSq) {
                bestSq = distSq;
                best = player;
            }
        }
        return best;
    }

    public boolean hasGroupThreat(Animal animal, Player player) {
        CrowdController controller = crowds.controllerFor(animal.getId());
        return controller != null && controller.threat() == player;
    }

    private void detectGroupThreats(long nowTick) {
        for (CrowdController controller : crowds.controllers().values()) {
            detectGroupThreat(controller, nowTick);
        }
    }

    private void detectGroupThreat(CrowdController controller, long nowTick) {
        GroupThreatSignal signal = controller.signal();
        boolean detectorPresent = signal.detectorId() == 0
                || participants.containsKey(signal.detectorId());
        if (signal.stale(nowTick, PanicOptimizationConfig.THREAT_SIGNAL_MAX_AGE_TICKS,
                controller.version(), detectorPresent)) {
            controller.clearThreat();
        }
        if (!signal.due(nowTick)) {
            return;
        }
        List<Player> candidates = controller.candidates(this, nowTick, signal.active());
        List<Integer> members = controller.group().members();
        Player found = null;
        int detector = 0;
        for (Player player : candidates) {
            if (isCalm(player)) {
                continue;
            }
            ItemStack weapon = threatItem(player);
            if (!FleeWeaponPanicGoal.isBaseThreat(player, weapon)) {
                continue;
            }

            FleeWeaponPanicGoal.PlayerThreatGeometry geometry =
                    FleeWeaponPanicGoal.PlayerThreatGeometry.capture(player);
            for (int memberId : members) {
                Animal member = participants.get(memberId);
                if (member == null || !member.isAlive()) {
                    continue;
                }
                if (FleeWeaponPanicGoal.isThreat(member, player, weapon, geometry)) {
                    found = player;
                    detector = memberId;
                    break;
                }
            }
            if (found != null) {
                break;
            }
        }
        if (found != null) {
            controller.setThreat(found, detector, nowTick);
        } else {
            controller.clearThreat();
        }
    }

    public ItemStack threatItem(Player player) {
        return threatItems.computeIfAbsent(player.getUUID(), level.getGameTime(), 1L,
                key -> WeaponPanicUtil.getThreatItem(player));
    }

    public boolean isCalm(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        PlayerObservation observation = observations.get(serverPlayer.getUUID());
        return observation != null && observation.state().isCalm();
    }

    private void registerParticipant(Animal animal) {
        participants.putIfAbsent(animal.getId(), animal);
    }

    private List<Player> soloCandidates(Animal animal, long nowTick) {
        SoloScan scan = soloScans.computeIfAbsent(animal.getId(), key -> new SoloScan());
        if (scan.intervalTick != nowTick) {
            scan.interval = scanIntervalFor(animal, scan.candidates);
            scan.intervalTick = nowTick;
        }
        if (scan.interval <= 1 || nowTick >= scan.nextTick) {
            scan.candidates = level.getEntitiesOfClass(
                    Player.class,
                    animal.getBoundingBox().inflate(FleeWeaponPanicGoal.DETECTION_RADIUS),
                    player -> player.isAlive() && !player.isSpectator()
            );
            countPlayerQuery();
            scan.nextTick = nowTick + Math.max(1, scan.interval);
        }
        return scan.candidates;
    }

    int groupScanInterval(CrowdController controller) {
        CrowdFormation.Group group = controller.group();
        double detection = FleeWeaponPanicGoal.DETECTION_RADIUS;
        double reach = detection + 4.0D;
        double reachSq = reach * reach;
        double minX = group.minX() - reach;
        double maxX = group.maxX() + reach;
        double minY = group.minY() - reach;
        double maxY = group.maxY() + reach;
        double minZ = group.minZ() - reach;
        double maxZ = group.maxZ() + reach;
        double proximity = PanicOptimizationConfig.CLOSE_PROXIMITY_RADIUS;
        List<Integer> members = group.members();
        int interval = PanicOptimizationConfig.IDLE_SCAN_INTERVAL_TICKS;

        for (PlayerObservation observation : observations.values()) {
            ServerPlayer player = observation.player();
            double px = player.getX();
            double py = player.getY();
            double pz = player.getZ();
            if (px < minX || px > maxX || py < minY || py > maxY || pz < minZ || pz > maxZ) {
                continue;
            }
            boolean outsideCone = observation.groupOutsideCone(
                    controller.centerX(), controller.centerY(), controller.centerZ(),
                    controller.coneRadius());
            boolean armed = observation.armed();
            PlayerActivityState state = observation.state();
            for (int memberId : members) {
                Animal member = participants.get(memberId);
                if (member == null || !member.isAlive()) {
                    continue;
                }
                double distSq = member.distanceToSqr(px, py, pz);
                if (distSq > reachSq) {
                    continue;
                }
                boolean close = closeProximity(member, player, proximity);

                double lookDot = outsideCone || close ? Double.NaN
                        : observation.lookDotTo(
                                member.getX(), member.getY() + member.getEyeHeight(), member.getZ());
                IntentState intent = observation.intent().classify(
                        member.getX(), member.getZ(), close, lookDot, intentParams);
                int candidate = PlayerThreatEvaluator.scanInterval(
                        state, intent, close, armed, distSq, detection, intervals, outsideCone);
                if (candidate < interval) {
                    interval = candidate;
                    if (interval <= 1) {
                        return 1;
                    }
                }
            }
        }
        List<Player> last = controller.lastCandidates();
        if (interval > 1 && !last.isEmpty()) {
            for (int memberId : members) {
                Animal member = participants.get(memberId);
                if (member != null && member.isAlive() && fakePlayerNearby(member, last)) {
                    return 1;
                }
            }
        }
        return interval;
    }

    private int scanIntervalFor(Animal animal, List<Player> lastCandidates) {
        double detection = FleeWeaponPanicGoal.DETECTION_RADIUS;
        double reach = detection + 4.0D;
        double reachSq = reach * reach;
        double proximity = PanicOptimizationConfig.CLOSE_PROXIMITY_RADIUS;
        double lookThreshold = PanicOptimizationConfig.LOOK_DOT_THRESHOLD;
        double mobX = animal.getX();
        double mobY = animal.getY() + animal.getEyeHeight();
        double mobZ = animal.getZ();
        int interval = PanicOptimizationConfig.IDLE_SCAN_INTERVAL_TICKS;
        for (PlayerObservation observation : observations.values()) {
            ServerPlayer player = observation.player();
            double distSq = animal.distanceToSqr(player);
            if (distSq > reachSq) {
                continue;
            }
            boolean close = closeProximity(animal, player, proximity);

            double lookDot = close ? Double.NaN : observation.lookDotTo(mobX, mobY, mobZ);
            IntentState intent = observation.intent().classify(
                    mobX, mobZ, close, lookDot, intentParams);
            int candidate = PlayerThreatEvaluator.scanInterval(
                    observation.state(), intent, close, observation.armed(),
                    distSq, detection, intervals, lookDot < lookThreshold);
            if (candidate < interval) {
                interval = candidate;
                if (interval <= 1) {
                    return 1;
                }
            }
        }
        if (interval > 1 && fakePlayerNearby(animal, lastCandidates)) {
            return 1;
        }
        return interval;
    }

    private boolean fakePlayerNearby(Animal animal, List<Player> candidates) {
        double detection = FleeWeaponPanicGoal.DETECTION_RADIUS;
        double guardSq = (detection + 1.0D) * (detection + 1.0D);
        for (Player player : candidates) {
            if (player.isAlive()
                    && observations.get(player.getUUID()) == null
                    && animal.distanceToSqr(player) <= guardSq
                    && !threatItem(player).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean closeProximity(Animal animal, Player player, double radius) {
        AABB mob = animal.getBoundingBox();
        AABB other = player.getBoundingBox();
        return mob.minX - radius < other.maxX && mob.maxX + radius > other.minX
                && mob.minY - radius < other.maxY && mob.maxY + radius > other.minY
                && mob.minZ - radius < other.maxZ && mob.maxZ + radius > other.minZ;
    }

    void countPlayerQuery() {
        playerQueries++;
    }

    static void unpackObstaclePos(long key, BlockPos.MutableBlockPos out) {
        out.set(
                (int) (key >> 38),
                (int) (key << 52 >> 52),
                (int) (key << 26 >> 38)
        );
    }

    public boolean isEscapeBlocked(Animal animal) {
        int id = animal.getId();
        Long key = mobObstacleKey.get(id);
        if (key == null) {
            return false;
        }
        SharedObstacleCache.Entry entry = obstacles.peek(key);
        if (entry == null || !entry.hasParticipant(id)) {
            mobObstacleKey.remove(id);
            return false;
        }
        long nowTick = level.getGameTime();
        unpackObstaclePos(key, obstacleProbe);
        int px = obstacleProbe.getX();
        int pz = obstacleProbe.getZ();
        int py = obstacleProbe.getY();
        double shareSq = PanicOptimizationConfig.OBSTACLE_SHARE_RADIUS
                * PanicOptimizationConfig.OBSTACLE_SHARE_RADIUS;
        if (animal.distanceToSqr(px + 0.5D, py + 0.5D, pz + 0.5D) > shareSq) {
            releaseObstacle(id);
            return false;
        }
        if (entry.lastVerifiedTick != nowTick) {
            int stateId = Block.getId(level.getBlockState(obstacleProbe));
            if (!obstacles.verify(key, stateId, nowTick)) {
                exclusions.include(id, OP_ESCAPE);
                mobObstacleKey.remove(id);
                return false;
            }
        }
        if (exclusions.isExcluded(id, OP_ESCAPE, nowTick)) {
            escapeThrottled++;
            return true;
        }
        return false;
    }

    public void onEscapeFailed(Animal animal, double dirX, double dirZ) {
        escapeAttempts++;
        long nowTick = level.getGameTime();
        int id = animal.getId();
        for (int step = 1; step <= 2; step++) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos pos = BlockPos.containing(
                        animal.getX() + dirX * step,
                        animal.getY() + dy,
                        animal.getZ() + dirZ * step
                );
                BlockState state = level.getBlockState(pos);
                if (!isObstacle(state)) {
                    continue;
                }
                long key = pos.asLong();
                Long previous = mobObstacleKey.get(id);
                if (previous != null && previous != key) {
                    obstacles.leave(previous, id);
                }
                obstacles.createOrJoin(key, Block.getId(state), id, nowTick);
                obstacleChunks.computeIfAbsent(chunkKey(pos), ignored -> new HashSet<>())
                        .add(key);
                mobObstacleKey.put(id, key);
                exclusions.exclude(id, OP_ESCAPE,
                        nowTick + PanicOptimizationConfig.OBSTACLE_RETRY_INTERVAL_TICKS);
                return;
            }
        }
    }

    public void onEscapeSucceeded(Animal animal) {
        releaseObstacle(animal.getId());
    }

    private void releaseObstacle(int id) {
        Long key = mobObstacleKey.remove(id);
        if (key != null) {
            obstacles.leave(key, id);
        }
        exclusions.include(id, OP_ESCAPE);
    }

    private static boolean isObstacle(BlockState state) {
        net.minecraft.world.level.block.Block block = state.getBlock();
        if (block instanceof FenceBlock || block instanceof WallBlock) {
            return true;
        }
        return block instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN);
    }

    public void onPanicStart(Animal animal) {
        panicked.add(animal.getId());
    }

    public void onPanicEnd(Animal animal) {
        int id = animal.getId();
        panicked.remove(id);
        releaseObstacle(id);
        exclusions.includeAll(id);
    }

    private void unregisterParticipant(int entityId) {
        participants.remove(entityId);
        forgetParticipantState(entityId);
    }

    private void unregisterDeadParticipants() {
        if (participants.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<Integer, Animal>> iterator = participants.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, Animal> entry = iterator.next();
            if (!entry.getValue().isAlive()) {
                int entityId = entry.getKey();
                iterator.remove();
                forgetParticipantState(entityId);
            }
        }
    }

    private void forgetParticipantState(int entityId) {
        soloScans.remove(entityId);
        panicked.remove(entityId);
        obstacles.leaveAll(entityId);
        mobObstacleKey.remove(entityId);
        exclusions.includeAll(entityId);
        crowds.onParticipantRemoved(entityId);
    }

    private void onChunkUnload(ChunkPos chunkPos) {
        if (!PanicOptimizationConfig.ENABLED) {
            return;
        }
        long chunkKey = ((long) chunkPos.x() << 32) | (chunkPos.z() & 0xffffffffL);
        Set<Long> posKeys = obstacleChunks.remove(chunkKey);
        if (posKeys == null) {
            return;
        }
        for (long posKey : posKeys) {
            SharedObstacleCache.Entry entry = obstacles.peek(posKey);
            if (entry == null) {
                continue;
            }
            for (int participant : entry.participants) {
                mobObstacleKey.remove(participant, posKey);
            }
            obstacles.invalidate(posKey);
        }
    }

    private void removeObstacleIndex(long posKey) {
        BlockPos pos = BlockPos.of(posKey);
        long chunkKey = chunkKey(pos);
        Set<Long> posKeys = obstacleChunks.get(chunkKey);
        if (posKeys == null) {
            return;
        }
        posKeys.remove(posKey);
        if (posKeys.isEmpty()) {
            obstacleChunks.remove(chunkKey);
        }
    }

    private static long chunkKey(BlockPos pos) {
        return ((long) (pos.getX() >> 4) << 32) | ((pos.getZ() >> 4) & 0xffffffffL);
    }

    public ServerLevel level() {
        return level;
    }

    public SharedObservationManager observations() {
        return observations;
    }

    public CrowdManager crowds() {
        return crowds;
    }

    public SharedObstacleCache obstacles() {
        return obstacles;
    }

    public OperationExclusionManager exclusions() {
        return exclusions;
    }

    public OperationCache<UUID, ItemStack> threatItemCache() {
        return threatItems;
    }

    public Map<Integer, Animal> participants() {
        return participants;
    }

    public Set<Integer> panicked() {
        return panicked;
    }

    public long playerQueries() {
        return playerQueries;
    }

    public long escapeAttempts() {
        return escapeAttempts;
    }

    public long escapeThrottled() {
        return escapeThrottled;
    }

    private static final class SoloScan {
        long nextTick;
        long intervalTick = -1L;
        int interval;
        List<Player> candidates = List.of();
    }
}
