package com.smartanimals.ai;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class BeeScoutSystem extends SavedData {
    private static final String DATA_NAME = "smartanimals_bee_scouts";
    private static final int WORKER = 1;
    private static final int SCOUT = 2;
    private static final long NO_POSITION = Long.MIN_VALUE;
    private static final long TERRITORY_LIFETIME = 24_000L;
    private static final long SCOUT_EXPEDITION_TIMEOUT = 7_200L;
    private static final long REPEATED_TERRITORY_BLACKLIST_TICKS = 24_000L;
    private static final int REPEATED_TERRITORY_LIMIT = 2;
    private static final long SCAN_CACHE_LIFETIME = 12_000L;
    private static final int SCOUT_TARGET_SPACING = 32;
    private static final long MAX_DISTANCE = 64L;
    private static final int CHUNK_RADIUS = 5;
    private static final int MAX_CHUNK_RESULTS = 121;
    private static final int[] SCOUT_SPACING_STEPS = {
            SCOUT_TARGET_SPACING, SCOUT_TARGET_SPACING / 2, 0
    };
    private static final List<ChunkOffset> CHUNK_OFFSETS = makeChunkOffsets();
    private static final SavedDataType<BeeScoutSystem> TYPE = new SavedDataType<>(
            Identifier.tryBuild("smartanimals", DATA_NAME),
            BeeScoutSystem::new,
            CompoundTag.CODEC.xmap(BeeScoutSystem::load, data -> data.save(new CompoundTag())),
            DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES
    );

    private final Map<String, Colony> colonies = new HashMap<>();
    private static final Map<ServerLevel, Long> NEXT_SCAN_TICK = new HashMap<>();

    private BeeScoutSystem() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(BeeScoutSystem::tickLevel);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            NEXT_SCAN_TICK.clear();
        });
    }

    public static void observeBee(Bee bee) {
        if (!(bee.level() instanceof ServerLevel level)) return;
        BlockPos hivePos = bee.getHivePos();
        if (hivePos == null) return;

        BeeScoutData data = (BeeScoutData) bee;
        String dimension = level.dimension().identifier().toString();
        if (!dimension.equals(data.smartAnimals$getColonyDimension())
                || data.smartAnimals$getHivePos() != hivePos.asLong()) {
            if (data.smartAnimals$getRole() != 0) {
                BlockPos oldHive = BlockPos.of(data.smartAnimals$getHivePos());
                if (!dimension.equals(data.smartAnimals$getColonyDimension())
                        || !level.isLoaded(oldHive)
                        || level.getBlockState(oldHive).is(BlockTags.BEEHIVES)) return;
                data.smartAnimals$setColony(
                        data.smartAnimals$getRole(), dimension, hivePos.asLong());
            } else {
                data.smartAnimals$setColony(WORKER, dimension, hivePos.asLong());
            }
        }

        BeeScoutSystem saved = get(level);
        Colony colony = saved.getOrCreate(dimension, hivePos);
        if (colony.nextPopulationCheck <= level.getGameTime()) {
            colony.nextPopulationCheck = level.getGameTime() + 100L;
            saved.updatePopulation(level, colony);
        }
    }

    public static boolean hasActiveTerritory(Bee bee) {
        Colony colony = colonyFor(bee);
        return colony != null && colony.territoryUntil > bee.level().getGameTime()
                && colony.territoryPos != NO_POSITION;
    }

    public static BlockPos getTerritory(Bee bee) {
        Colony colony = colonyFor(bee);
        if (colony == null || colony.territoryUntil <= bee.level().getGameTime()
                || colony.territoryPos == NO_POSITION) return null;
        return BlockPos.of(colony.territoryPos);
    }

    public static boolean isInActiveTerritory(Bee bee) {
        BlockPos territory = getTerritory(bee);
        return territory != null && isSameChunk(bee.blockPosition(), territory);
    }

    static boolean isSameChunk(BlockPos first, BlockPos second) {
        return first.getX() >> 4 == second.getX() >> 4
                && first.getZ() >> 4 == second.getZ() >> 4;
    }

    public static void reportScout(Bee bee) {
        if (!(bee.level() instanceof ServerLevel level)) return;
        BeeScoutData beeData = (BeeScoutData) bee;
        if (beeData.smartAnimals$getRole() != SCOUT) return;
        long hivePacked = beeData.smartAnimals$getHivePos();
        BlockPos hivePos = BlockPos.of(hivePacked);
        if (bee.distanceToSqr(
                hivePos.getX() + 0.5D, hivePos.getY() + 0.5D, hivePos.getZ() + 0.5D
        ) > 9.0D) return;
        if (beeData.smartAnimals$getScoutPhase() != 2
                && beeData.smartAnimals$getScoutPhase() != 3) {
            beeData.smartAnimals$setScoutPhase(0);
            return;
        }
        BlockPos flower = BlockPos.of(beeData.smartAnimals$getScoutTarget());
        if (!level.isLoaded(flower) || !Bee.attractsBees(level.getBlockState(flower))) {
            beeData.smartAnimals$setScoutPhase(0);
            return;
        }

        BeeScoutSystem saved = get(level);
        Colony colony = saved.colonies.get(colonyKey(
                beeData.smartAnimals$getColonyDimension(), hivePacked));
        if (colony == null) return;
        if (colony.expectedScoutReports <= 0) {
            beeData.smartAnimals$setScoutPhase(0);
            return;
        }
        long flowerChunk = ChunkPos.pack(flower.getX() >> 4, flower.getZ() >> 4);
        long gameTime = level.getGameTime();
        if (!colony.receivedScoutIds.add(bee.getUUID())) {
            beeData.smartAnimals$setScoutPhase(0);
            return;
        }
        colony.receivedScoutReports++;

        boolean blacklisted = isTerritoryBlacklisted(colony, flowerChunk, gameTime);
        if (!blacklisted) {
            int visits = colony.territoryVisits.merge(flowerChunk, 1, Integer::sum);
            if (shouldBlacklistRepeatedTerritory(visits)) {
                colony.blacklistedTerritories.put(
                        flowerChunk, gameTime + REPEATED_TERRITORY_BLACKLIST_TICKS);
                colony.territoryVisits.remove(flowerChunk);
                colony.chunkResults.remove(flowerChunk);
                blacklisted = true;
            }
        }
        if (!blacklisted) {
            colony.expeditionReports.put(flowerChunk, new ChunkResult(
                    flower.asLong(), 1, beeData.smartAnimals$getScoutScore(), gameTime));
        }
        beeData.smartAnimals$setScoutPhase(0);
        saved.completeScoutExpeditionIfReady(colony, gameTime);
        saved.setDirty();
    }

    private static Colony colonyFor(Bee bee) {
        if (!(bee.level() instanceof ServerLevel level)) return null;
        BeeScoutData data = (BeeScoutData) bee;
        if (data.smartAnimals$getRole() == 0
                || !level.dimension().identifier().toString()
                .equals(data.smartAnimals$getColonyDimension())) return null;
        return get(level).colonies.get(colonyKey(
                data.smartAnimals$getColonyDimension(), data.smartAnimals$getHivePos()));
    }

    private static BeeScoutSystem get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static void tickLevel(ServerLevel level) {
        long gameTime = level.getGameTime();
        BeeScoutSystem saved = get(level);
        String dimension = level.dimension().identifier().toString();
        boolean scanBudget = gameTime >= NEXT_SCAN_TICK.getOrDefault(level, 0L);
        Iterator<Map.Entry<String, Colony>> iterator = saved.colonies.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Colony> entry = iterator.next();
            Colony colony = entry.getValue();
            if (!colony.dimension.equals(dimension)) continue;
            if (saved.isAbandoned(level, colony, gameTime)) {
                iterator.remove();
                saved.setDirty();
                continue;
            }
            boolean scanned = saved.tickColony(level, colony, gameTime, scanBudget);
            if (scanned) {
                scanBudget = false;
                NEXT_SCAN_TICK.put(level, gameTime + 20L);
            }
        }
    }

    private boolean isAbandoned(ServerLevel level, Colony colony, long gameTime) {
        if (gameTime < colony.nextHiveValidation) return false;
        colony.nextHiveValidation = gameTime + 1200L;
        BlockPos hive = BlockPos.of(colony.hivePos);
        int hiveChunkX = hive.getX() >> 4;
        int hiveChunkZ = hive.getZ() >> 4;
        if (!level.getChunkSource().hasChunk(hiveChunkX, hiveChunkZ)) return false;
        if (!level.getBlockState(hive).is(BlockTags.BEEHIVES)) {
            for (ChunkOffset offset : CHUNK_OFFSETS) {
                if (!level.getChunkSource().hasChunk(
                        hiveChunkX + offset.x, hiveChunkZ + offset.z)) return false;
            }
            List<Bee> bees = level.getEntitiesOfClass(
                    Bee.class,
                    new AABB(
                            hive.getX() - MAX_DISTANCE, hive.getY() - 32.0D, hive.getZ() - MAX_DISTANCE,
                            hive.getX() + MAX_DISTANCE + 1.0D,
                            hive.getY() + 32.0D,
                            hive.getZ() + MAX_DISTANCE + 1.0D
                    ),
                    Bee::isAlive
            );
            for (Bee bee : bees) {
                BeeScoutData data = (BeeScoutData) bee;
                if (data.smartAnimals$getHivePos() == colony.hivePos
                        && colony.dimension.equals(data.smartAnimals$getColonyDimension())) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private boolean tickColony(
            ServerLevel level, Colony colony, long gameTime, boolean allowScan
    ) {
        if (pruneTerritoryBlacklist(colony, gameTime)) setDirty();
        if (colony.expectedScoutReports > 0) {
            if (gameTime >= colony.scoutExpeditionDeadline) {
                cancelScoutExpedition(level, colony, gameTime);
            } else {
                return false;
            }
        }
        if (colony.nextPopulationCheck <= gameTime) {
            colony.nextPopulationCheck = gameTime + 100L;
            updatePopulation(level, colony);
        }

        if (colony.territoryUntil > 0L && gameTime >= colony.territoryUntil) {
            colony.territoryUntil = 0L;
            colony.territoryPos = NO_POSITION;
            colony.territoryScore = 0.0D;
            colony.scanCursor = 0;
            colony.scanning = true;
            setDirty();
        }

        if (colony.territoryUntil > gameTime && colony.territoryPos != NO_POSITION
                && gameTime - colony.lastTerritoryValidation >= 200L) {
            colony.lastTerritoryValidation = gameTime;
            BlockPos flower = BlockPos.of(colony.territoryPos);
            if (level.isLoaded(flower)
                    && !Bee.attractsBees(level.getBlockState(flower))) {
                colony.territoryUntil = 0L;
                colony.territoryPos = NO_POSITION;
                colony.territoryScore = 0.0D;
                colony.scanCursor = 0;
                colony.scanning = true;
                setDirty();
            }
        }

        if (colony.territoryUntil <= gameTime
                && !colony.scanning
                && gameTime >= colony.retryScanTick) {
            colony.scanCursor = 0;
            colony.scanning = true;
            setDirty();
        }

        if (!colony.scanning || !allowScan || gameTime < colony.retryScanTick) return false;
        scanOneChunk(level, colony, gameTime);
        return true;
    }

    private void updatePopulation(ServerLevel level, Colony colony) {
        BlockPos hive = BlockPos.of(colony.hivePos);
        int chunkX = hive.getX() >> 4;
        int chunkZ = hive.getZ() >> 4;
        if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) return;

        ChunkAccess hiveChunk = level.getChunk(
                chunkX, chunkZ, ChunkStatus.FULL, false);
        if (hiveChunk == null) return;
        int population = 0;
        var blockEntity = hiveChunk.getBlockEntity(hive);
        if (blockEntity instanceof BeehiveBlockEntity beehive) {
            population = beehive.getOccupantCount();
        }

        List<Bee> bees = level.getEntitiesOfClass(
                Bee.class,
                new AABB(
                        hive.getX() - MAX_DISTANCE, hive.getY() - 32.0D, hive.getZ() - MAX_DISTANCE,
                        hive.getX() + MAX_DISTANCE + 1.0D,
                        hive.getY() + 32.0D,
                        hive.getZ() + MAX_DISTANCE + 1.0D
                ),
                Bee::isAlive
        );
        List<Bee> workers = new ArrayList<>();
        int visibleScouts = 0;
        for (Bee bee : bees) {
            BeeScoutData data = (BeeScoutData) bee;
            BlockPos beeHive = bee.getHivePos();
            boolean matchingOwner = data.smartAnimals$getHivePos() == colony.hivePos
                    && colony.dimension.equals(data.smartAnimals$getColonyDimension());
            if (data.smartAnimals$getRole() != 0 && !matchingOwner) continue;
            boolean matchingHome = beeHive != null && beeHive.asLong() == colony.hivePos;
            if (!matchingHome && !matchingOwner) continue;
            if (data.smartAnimals$getRole() == 0) {
                data.smartAnimals$setColony(WORKER, colony.dimension, colony.hivePos);
                setDirty();
            }
            if (data.smartAnimals$getRole() == WORKER
                    && !bee.isBaby()) {
                workers.add(bee);
            } else if (data.smartAnimals$getRole() == SCOUT) {
                visibleScouts++;
            }
            population++;
        }

        if (!colony.initialRolesAssigned && population >= 2) {
            colony.assignedScoutCount = Math.max(colony.assignedScoutCount, visibleScouts);
            int assigned = selectScouts(
                    level, colony, workers, Math.min(2 - colony.assignedScoutCount, workers.size()));
            colony.assignedScoutCount += assigned;
            if (colony.assignedScoutCount >= 2) {
                colony.initialRolesAssigned = true;
            }
            if (assigned > 0 || colony.initialRolesAssigned) setDirty();
        }

        if (population > colony.lastPopulation) {
            colony.lastPopulation = population;
            setDirty();
        } else if (colony.lastPopulation == 0) {
            colony.lastPopulation = population;
            setDirty();
        }

        int nextThreshold = expansionThreshold(colony.assignedScoutCount);
        if (colony.initialRolesAssigned
                && population >= nextThreshold
                && population > colony.lastExpansionPopulation
                && !workers.isEmpty()) {
            colony.lastExpansionPopulation = population;
            setDirty();
            if (level.getRandom().nextBoolean()) {
                colony.assignedScoutCount += selectScouts(level, colony, workers, 1);
            }
        }
    }

    private int selectScouts(
            ServerLevel level, Colony colony, List<Bee> workers, int count
    ) {
        int assigned = 0;
        for (int i = 0; i < count && !workers.isEmpty(); i++) {
            int selected = level.getRandom().nextInt(workers.size());
            Bee bee = workers.remove(selected);
            ((BeeScoutData) bee).smartAnimals$setColony(
                    SCOUT, colony.dimension, colony.hivePos);
            assigned++;
        }
        return assigned;
    }

    private void scanOneChunk(ServerLevel level, Colony colony, long gameTime) {
        if (colony.territoryUntil > gameTime) return;
        BlockPos hive = BlockPos.of(colony.hivePos);
        int hiveChunkX = hive.getX() >> 4;
        int hiveChunkZ = hive.getZ() >> 4;
        int index = colony.scanCursor;
        while (index < CHUNK_OFFSETS.size()) {
            ChunkOffset offset = CHUNK_OFFSETS.get(index++);
            int chunkX = hiveChunkX + offset.x;
            int chunkZ = hiveChunkZ + offset.z;
            long chunkKey = ChunkPos.pack(chunkX, chunkZ);
            if (isTerritoryBlacklisted(colony, chunkKey, gameTime)) {
                colony.chunkResults.remove(chunkKey);
                colony.scanCursor = index;
                continue;
            }
            ChunkResult cached = colony.chunkResults.get(chunkKey);
            if (cached != null && gameTime - cached.scannedAt < SCAN_CACHE_LIFETIME) {
                continue;
            }
            colony.scanCursor = index;

            if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
                continue;
            }
            ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
            if (chunk == null) {
                continue;
            }
            ChunkResult result = scanChunk(level, chunk, colony, gameTime);
            colony.chunkResults.put(chunkKey, result);
            pruneChunkResults(colony, gameTime);
            setDirty();
            return;
        }

        colony.scanCursor = 0;
        List<ChunkResult> candidates = new ArrayList<>(colony.chunkResults.size());
        for (ChunkResult result : colony.chunkResults.values()) {
            if (result.flowerPos != NO_POSITION
                    && gameTime - result.scannedAt < SCAN_CACHE_LIFETIME
                    && !isTerritoryBlacklisted(colony, chunkKeyFor(result), gameTime)) {
                candidates.add(result);
            }
        }
        candidates.sort(Comparator.comparingDouble(ChunkResult::score).reversed());
        List<ChunkResult> best = selectDiverseRegions(
                candidates, Math.max(2, colony.assignedScoutCount));
        if (best.isEmpty()) {
            colony.scanning = false;
            colony.chunkResults.clear();
            colony.scanCursor = 0;
            colony.retryScanTick = gameTime + 1200L;
            setDirty();
            return;
        }

        List<Bee> scouts = level.getEntitiesOfClass(
                Bee.class,
                new AABB(
                        hive.getX() - MAX_DISTANCE,
                        hive.getY() - 32.0D,
                        hive.getZ() - MAX_DISTANCE,
                        hive.getX() + MAX_DISTANCE + 1.0D,
                        hive.getY() + 32.0D,
                        hive.getZ() + MAX_DISTANCE + 1.0D
                ),
                Bee::isAlive
        );
        int assigned = 0;
        for (Bee bee : scouts) {
            BeeScoutData data = (BeeScoutData) bee;
            if (data.smartAnimals$getRole() != SCOUT
                    || data.smartAnimals$getHivePos() != colony.hivePos
                    || !colony.dimension.equals(data.smartAnimals$getColonyDimension())) {
                continue;
            }
            if (data.smartAnimals$getScoutPhase() != 0) continue;
            ChunkResult target = best.get(Math.min(assigned, best.size() - 1));
            data.smartAnimals$setScoutTrip(
                    1, BlockPos.of(target.flowerPos), target.score, gameTime + 2400L);
            bee.getNavigation().stop();
            assigned++;
            if (assigned == best.size()) break;
        }
        colony.scanning = false;
        if (assigned > 0) {
            colony.expectedScoutReports = assigned;
            colony.receivedScoutReports = 0;
            colony.scoutExpeditionDeadline = gameTime + SCOUT_EXPEDITION_TIMEOUT;
            colony.expeditionReports.clear();
            colony.receivedScoutIds.clear();
        } else {
            colony.scanning = true;
            colony.scanCursor = 0;
            colony.retryScanTick = gameTime + 1200L;
        }
        setDirty();
    }

    private void completeScoutExpeditionIfReady(Colony colony, long gameTime) {
        if (!scoutReportsComplete(
                colony.expectedScoutReports, colony.receivedScoutReports)) return;

        ChunkResult best = null;
        for (ChunkResult report : colony.expeditionReports.values()) {
            if (best == null || Double.compare(report.score(), best.score()) > 0) {
                best = report;
            }
        }
        colony.expectedScoutReports = 0;
        colony.receivedScoutReports = 0;
        colony.scoutExpeditionDeadline = 0L;
        colony.receivedScoutIds.clear();
        colony.expeditionReports.clear();
        colony.retryScanTick = gameTime;
        if (best == null) {
            colony.territoryPos = NO_POSITION;
            colony.territoryScore = 0.0D;
            colony.territoryUntil = 0L;
            colony.scanning = true;
            colony.scanCursor = 0;
            return;
        }

        colony.territoryPos = best.flowerPos;
        colony.territoryScore = best.score;
        colony.territoryUntil = gameTime + TERRITORY_LIFETIME;
        colony.lastReportTick = gameTime;
        colony.scanning = false;
    }

    private void cancelScoutExpedition(ServerLevel level, Colony colony, long gameTime) {
        BlockPos hive = BlockPos.of(colony.hivePos);
        List<Bee> bees = level.getEntitiesOfClass(
                Bee.class,
                new AABB(
                        hive.getX() - MAX_DISTANCE - 32.0D,
                        hive.getY() - 64.0D,
                        hive.getZ() - MAX_DISTANCE - 32.0D,
                        hive.getX() + MAX_DISTANCE + 33.0D,
                        hive.getY() + 64.0D,
                        hive.getZ() + MAX_DISTANCE + 33.0D
                ),
                Bee::isAlive
        );
        for (Bee bee : bees) {
            BeeScoutData data = (BeeScoutData) bee;
            if (data.smartAnimals$getRole() == SCOUT
                    && data.smartAnimals$getHivePos() == colony.hivePos
                    && colony.dimension.equals(data.smartAnimals$getColonyDimension())) {
                data.smartAnimals$setScoutPhase(0);
                bee.getNavigation().stop();
            }
        }
        colony.expectedScoutReports = 0;
        colony.receivedScoutReports = 0;
        colony.scoutExpeditionDeadline = 0L;
        colony.receivedScoutIds.clear();
        colony.expeditionReports.clear();
        colony.scanning = true;
        colony.scanCursor = 0;
        colony.retryScanTick = gameTime + 1200L;
        setDirty();
    }

    private static ChunkResult scanChunk(
            ServerLevel level, ChunkAccess chunk, Colony colony, long gameTime
    ) {
        BlockPos hive = BlockPos.of(colony.hivePos);
        double closestDistance = Double.MAX_VALUE;
        long flowerPos = NO_POSITION;
        int accessibleFlowers = 0;
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            LevelChunkSection section = sections[sectionIndex];
            if (!section.maybeHas(Bee::attractsBees)) continue;
            int sectionY = chunk.getMinY() + (sectionIndex << 4);
            int minX = chunk.getPos().getMinBlockX();
            int minZ = chunk.getPos().getMinBlockZ();
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        var state = section.getBlockState(x, y, z);
                        if (!Bee.attractsBees(state)) continue;
                        pos.set(minX + x, sectionY + y, minZ + z);
                        int deltaX = pos.getX() - hive.getX();
                        int deltaZ = pos.getZ() - hive.getZ();
                        if (!isWithinSearchArea(deltaX, deltaZ)) continue;
                        double distance = (double) deltaX * deltaX + (double) deltaZ * deltaZ;
                        above.set(pos.getX(), pos.getY() + 1, pos.getZ());
                        if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                            continue;
                        }
                        accessibleFlowers++;
                        if (distance < closestDistance) {
                            closestDistance = distance;
                            flowerPos = pos.asLong();
                        }
                    }
                }
            }
        }

        double score = evaluateRegionScore(accessibleFlowers, Math.sqrt(closestDistance));
        return new ChunkResult(flowerPos, accessibleFlowers, score, gameTime);
    }

    static int expansionThreshold(int assignedScoutCount) {
        return 5 * Math.max(1, assignedScoutCount - 1);
    }

    static double evaluateRegionScore(int flowerCount, double distance) {
        return flowerCount <= 0 ? 0.0D : flowerCount * 10_000.0D / (256.0D + distance);
    }

    static boolean isWithinSearchArea(int deltaX, int deltaZ) {
        return deltaX >= -MAX_DISTANCE && deltaX < MAX_DISTANCE
                && deltaZ >= -MAX_DISTANCE && deltaZ < MAX_DISTANCE;
    }

    static List<ChunkResult> selectDiverseRegions(List<ChunkResult> ranked, int count) {
        List<ChunkResult> selected = new ArrayList<>(Math.min(count, ranked.size()));
        for (int spacing : SCOUT_SPACING_STEPS) {
            for (ChunkResult candidate : ranked) {
                if (selected.size() >= count) return List.copyOf(selected);
                if (selected.contains(candidate) || duplicatesTarget(candidate, selected)) continue;
                BlockPos pos = BlockPos.of(candidate.flowerPos);
                boolean farEnough = true;
                for (ChunkResult existing : selected) {
                    BlockPos existingPos = BlockPos.of(existing.flowerPos);
                    long dx = (long) pos.getX() - existingPos.getX();
                    long dz = (long) pos.getZ() - existingPos.getZ();
                    if (dx * dx + dz * dz < (long) spacing * spacing) {
                        farEnough = false;
                        break;
                    }
                }
                if (farEnough) selected.add(candidate);
            }
            if (selected.size() >= count) return List.copyOf(selected);
        }
        return List.copyOf(selected);
    }

    private static boolean duplicatesTarget(ChunkResult candidate, List<ChunkResult> selected) {
        for (ChunkResult existing : selected) {
            if (existing.flowerPos == candidate.flowerPos) {
                return true;
            }
        }
        return false;
    }

    static boolean shouldBlacklistRepeatedTerritory(int visitCount) {
        return visitCount >= REPEATED_TERRITORY_LIMIT;
    }

    static boolean scoutReportsComplete(int expected, int received) {
        return expected > 0 && received >= expected;
    }

    static boolean isBlacklistActive(long expiryTick, long gameTime) {
        return expiryTick > gameTime;
    }

    private static long chunkKeyFor(ChunkResult result) {
        BlockPos flower = BlockPos.of(result.flowerPos);
        return ChunkPos.pack(flower.getX() >> 4, flower.getZ() >> 4);
    }

    private static boolean isTerritoryBlacklisted(
            Colony colony, long chunkKey, long gameTime
    ) {
        Long expiry = colony.blacklistedTerritories.get(chunkKey);
        return expiry != null && isBlacklistActive(expiry, gameTime);
    }

    private static boolean pruneTerritoryBlacklist(Colony colony, long gameTime) {
        return colony.blacklistedTerritories.entrySet().removeIf(
                entry -> !isBlacklistActive(entry.getValue(), gameTime));
    }

    private static void pruneChunkResults(Colony colony, long gameTime) {
        Iterator<Map.Entry<Long, ChunkResult>> iterator =
                colony.chunkResults.entrySet().iterator();
        while (iterator.hasNext()) {
            if (gameTime - iterator.next().getValue().scannedAt >= SCAN_CACHE_LIFETIME) {
                iterator.remove();
            }
        }
        while (colony.chunkResults.size() > MAX_CHUNK_RESULTS) {
            Long oldest = null;
            long oldestScannedAt = Long.MAX_VALUE;
            for (Map.Entry<Long, ChunkResult> entry : colony.chunkResults.entrySet()) {
                long scannedAt = entry.getValue().scannedAt;
                if (oldest == null || scannedAt < oldestScannedAt) {
                    oldestScannedAt = scannedAt;
                    oldest = entry.getKey();
                }
            }
            if (oldest == null) break;
            colony.chunkResults.remove(oldest);
        }
    }

    private Colony getOrCreate(String dimension, BlockPos hivePos) {
        String key = colonyKey(dimension, hivePos.asLong());
        return colonies.computeIfAbsent(key, ignored -> {
            Colony colony = new Colony(dimension, hivePos.asLong());
            setDirty();
            return colony;
        });
    }

    private static String colonyKey(String dimension, long hivePos) {
        return dimension + "|" + Long.toUnsignedString(hivePos);
    }

    private static List<ChunkOffset> makeChunkOffsets() {
        List<ChunkOffset> offsets = new ArrayList<>();
        for (int x = -CHUNK_RADIUS; x <= CHUNK_RADIUS; x++) {
            for (int z = -CHUNK_RADIUS; z <= CHUNK_RADIUS; z++) {
                offsets.add(new ChunkOffset(x, z));
            }
        }
        offsets.sort(Comparator.comparingInt(offset -> offset.x * offset.x + offset.z * offset.z));
        return List.copyOf(offsets);
    }

    private static BeeScoutSystem load(CompoundTag root) {
        BeeScoutSystem data = new BeeScoutSystem();
        CompoundTag coloniesTag = root.getCompoundOrEmpty("Colonies");
        for (String key : coloniesTag.keySet()) {
            CompoundTag tag = coloniesTag.getCompoundOrEmpty(key);
            String dimension = tag.getStringOr("Dimension", "");
            long hivePos = tag.getLongOr("Hive", 0L);
            if (dimension.isEmpty()) continue;
            Colony colony = new Colony(dimension, hivePos);
            colony.initialRolesAssigned = tag.getBooleanOr("InitialRolesAssigned", false);
            colony.assignedScoutCount = tag.getIntOr("AssignedScoutCount", 0);
            colony.lastPopulation = tag.getIntOr("LastPopulation", 0);
            colony.lastExpansionPopulation = tag.getIntOr("LastExpansionPopulation", 0);
            colony.nextPopulationCheck = tag.getLongOr("NextPopulationCheck", 0L);
            colony.territoryPos = tag.getLongOr("Territory", NO_POSITION);
            colony.territoryScore = tag.getDoubleOr("TerritoryScore", 0.0D);
            colony.territoryUntil = tag.getLongOr("TerritoryUntil", 0L);
            colony.lastReportTick = tag.getLongOr("LastReportTick", 0L);
            colony.lastTerritoryValidation = tag.getLongOr("LastTerritoryValidation", 0L);
            colony.scanCursor = tag.getIntOr("ScanCursor", 0);
            colony.scanning = tag.getBooleanOr("Scanning", true);
            colony.retryScanTick = tag.getLongOr("RetryScanTick", 0L);
            colony.nextHiveValidation = tag.getLongOr("NextHiveValidation", 0L);
            colony.expectedScoutReports = tag.getIntOr("ExpectedScoutReports", 0);
            colony.receivedScoutReports = tag.getIntOr("ReceivedScoutReports", 0);
            colony.scoutExpeditionDeadline = tag.getLongOr("ScoutExpeditionDeadline", 0L);
            readIntMap(tag.getCompoundOrEmpty("TerritoryVisits"), colony.territoryVisits);
            readLongMap(tag.getCompoundOrEmpty("BlacklistedTerritories"),
                    colony.blacklistedTerritories);
            readChunkResults(
                    tag.getCompoundOrEmpty("ExpeditionReports"), colony.expeditionReports);
            CompoundTag receivedIds = tag.getCompoundOrEmpty("ReceivedScoutIds");
            for (String id : receivedIds.keySet()) {
                try {
                    colony.receivedScoutIds.add(UUID.fromString(id));
                } catch (IllegalArgumentException ignored) {

                }
            }
            CompoundTag results = tag.getCompoundOrEmpty("ChunkResults");
            for (String chunkKey : results.keySet()) {
                CompoundTag result = results.getCompoundOrEmpty(chunkKey);
                try {
                    colony.chunkResults.put(Long.parseLong(chunkKey), new ChunkResult(
                            result.getLongOr("Flower", NO_POSITION),
                            result.getIntOr("Count", 0),
                            result.getDoubleOr("Score", 0.0D),
                            result.getLongOr("ScannedAt", 0L)
                    ));
                } catch (NumberFormatException ignored) {

                }
            }
            data.colonies.put(key, colony);
        }
        return data;
    }

    private CompoundTag save(CompoundTag root) {
        CompoundTag coloniesTag = new CompoundTag();
        for (Map.Entry<String, Colony> entry : colonies.entrySet()) {
            Colony colony = entry.getValue();
            CompoundTag tag = new CompoundTag();
            tag.putString("Dimension", colony.dimension);
            tag.putLong("Hive", colony.hivePos);
            tag.putBoolean("InitialRolesAssigned", colony.initialRolesAssigned);
            tag.putInt("AssignedScoutCount", colony.assignedScoutCount);
            tag.putInt("LastPopulation", colony.lastPopulation);
            tag.putInt("LastExpansionPopulation", colony.lastExpansionPopulation);
            tag.putLong("NextPopulationCheck", colony.nextPopulationCheck);
            tag.putLong("Territory", colony.territoryPos);
            tag.putDouble("TerritoryScore", colony.territoryScore);
            tag.putLong("TerritoryUntil", colony.territoryUntil);
            tag.putLong("LastReportTick", colony.lastReportTick);
            tag.putLong("LastTerritoryValidation", colony.lastTerritoryValidation);
            tag.putInt("ScanCursor", colony.scanCursor);
            tag.putBoolean("Scanning", colony.scanning);
            tag.putLong("RetryScanTick", colony.retryScanTick);
            tag.putLong("NextHiveValidation", colony.nextHiveValidation);
            tag.putInt("ExpectedScoutReports", colony.expectedScoutReports);
            tag.putInt("ReceivedScoutReports", colony.receivedScoutReports);
            tag.putLong("ScoutExpeditionDeadline", colony.scoutExpeditionDeadline);
            tag.put("TerritoryVisits", writeIntMap(colony.territoryVisits));
            tag.put("BlacklistedTerritories", writeLongMap(colony.blacklistedTerritories));
            tag.put("ExpeditionReports", writeChunkResults(colony.expeditionReports));
            CompoundTag receivedIds = new CompoundTag();
            for (UUID id : colony.receivedScoutIds) receivedIds.putBoolean(id.toString(), true);
            tag.put("ReceivedScoutIds", receivedIds);
            CompoundTag results = new CompoundTag();
            for (Map.Entry<Long, ChunkResult> resultEntry : colony.chunkResults.entrySet()) {
                ChunkResult result = resultEntry.getValue();
                CompoundTag resultTag = new CompoundTag();
                resultTag.putLong("Flower", result.flowerPos);
                resultTag.putInt("Count", result.flowerCount);
                resultTag.putDouble("Score", result.score);
                resultTag.putLong("ScannedAt", result.scannedAt);
                results.put(Long.toString(resultEntry.getKey()), resultTag);
            }
            tag.put("ChunkResults", results);
            coloniesTag.put(entry.getKey(), tag);
        }
        root.put("Colonies", coloniesTag);
        return root;
    }

    private static void readIntMap(CompoundTag tag, Map<Long, Integer> output) {
        for (String key : tag.keySet()) {
            try {
                output.put(Long.parseLong(key), tag.getIntOr(key, 0));
            } catch (NumberFormatException ignored) {

            }
        }
    }

    private static void readLongMap(CompoundTag tag, Map<Long, Long> output) {
        for (String key : tag.keySet()) {
            try {
                output.put(Long.parseLong(key), tag.getLongOr(key, 0L));
            } catch (NumberFormatException ignored) {

            }
        }
    }

    private static CompoundTag writeIntMap(Map<Long, Integer> values) {
        CompoundTag tag = new CompoundTag();
        values.forEach((key, value) -> tag.putInt(Long.toString(key), value));
        return tag;
    }

    private static CompoundTag writeLongMap(Map<Long, Long> values) {
        CompoundTag tag = new CompoundTag();
        values.forEach((key, value) -> tag.putLong(Long.toString(key), value));
        return tag;
    }

    private static void readChunkResults(CompoundTag tag, Map<Long, ChunkResult> output) {
        for (String key : tag.keySet()) {
            CompoundTag result = tag.getCompoundOrEmpty(key);
            try {
                output.put(Long.parseLong(key), new ChunkResult(
                        result.getLongOr("Flower", NO_POSITION),
                        result.getIntOr("Count", 0),
                        result.getDoubleOr("Score", 0.0D),
                        result.getLongOr("ScannedAt", 0L)
                ));
            } catch (NumberFormatException ignored) {

            }
        }
    }

    private static CompoundTag writeChunkResults(Map<Long, ChunkResult> values) {
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<Long, ChunkResult> entry : values.entrySet()) {
            ChunkResult result = entry.getValue();
            CompoundTag resultTag = new CompoundTag();
            resultTag.putLong("Flower", result.flowerPos);
            resultTag.putInt("Count", result.flowerCount);
            resultTag.putDouble("Score", result.score);
            resultTag.putLong("ScannedAt", result.scannedAt);
            tag.put(Long.toString(entry.getKey()), resultTag);
        }
        return tag;
    }

    private static final class Colony {
        private final String dimension;
        private final long hivePos;
        private final Map<Long, ChunkResult> chunkResults = new HashMap<>();
        private final Map<Long, Integer> territoryVisits = new HashMap<>();
        private final Map<Long, Long> blacklistedTerritories = new HashMap<>();
        private final Map<Long, ChunkResult> expeditionReports = new HashMap<>();
        private final Set<UUID> receivedScoutIds = new HashSet<>();
        private boolean initialRolesAssigned;
        private int assignedScoutCount;
        private int lastPopulation;
        private int lastExpansionPopulation;
        private long nextPopulationCheck;
        private long territoryPos = NO_POSITION;
        private double territoryScore;
        private long territoryUntil;
        private long lastReportTick;
        private long lastTerritoryValidation;
        private int scanCursor;
        private boolean scanning = true;
        private long retryScanTick;
        private long nextHiveValidation;
        private int expectedScoutReports;
        private int receivedScoutReports;
        private long scoutExpeditionDeadline;

        private Colony(String dimension, long hivePos) {
            this.dimension = dimension;
            this.hivePos = hivePos;
        }
    }

    private record ChunkOffset(int x, int z) {
    }

    record ChunkResult(long flowerPos, int flowerCount, double score, long scannedAt) {
    }
}
