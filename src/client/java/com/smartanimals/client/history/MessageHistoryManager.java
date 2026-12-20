package com.smartanimals.client.history;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.GameType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class MessageHistoryManager {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    public static final int MAX_ENTRIES_PER_WORLD = 5000;

    private static final long PRUNE_INTERVAL_MS = 2000L;

    public static final class WorldIndex {
        public final String archiveId;
        public String worldName;
        public int uniqueCount;
        public long totalCount;
        public long lastSeen;
        public volatile boolean localSave;
        public boolean modeKnown;
        public boolean hasCommands;
        public boolean hardcore;
        public GameType gameMode = GameType.SURVIVAL;

        public final List<ChatTip> tips;

        public final List<Discovery> discoveries;

        public WorldIndex(String archiveId, String worldName) {
            this.archiveId = archiveId;
            this.worldName = worldName;
            this.uniqueCount = 0;
            this.totalCount = 0L;
            this.lastSeen = 0L;
            this.tips = new ArrayList<>();
            this.discoveries = new ArrayList<>();
        }

        public long latestActivity() {
            long latest = this.lastSeen;
            for (ChatTip tip : this.tips) {
                latest = Math.max(latest, tip.timestamp());
            }
            for (Discovery discovery : this.discoveries) {
                latest = Math.max(latest, discovery.timestamp());
            }
            return latest;
        }
    }

    private static final MessageHistoryManager INSTANCE = new MessageHistoryManager();

    private final Map<String, WorldIndex> index = new ConcurrentHashMap<>();

    private static final int ENTRIES_CACHE_MAX_ARCHIVES = 256;

    private final Map<String, List<MessageHistoryEntry>> entriesCache =
            new java.util.LinkedHashMap<String, List<MessageHistoryEntry>>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(
                        Map.Entry<String, List<MessageHistoryEntry>> eldest) {
                    return size() > ENTRIES_CACHE_MAX_ARCHIVES;
                }
            };

    private volatile boolean loadingAllWorlds;

    private final Map<EntryKey, Integer> entryKeys = new HashMap<>();

    private boolean duplicateKeysPresent;
    private String currentArchiveId = null;
    private String currentWorldName = null;
    private List<MessageHistoryEntry> currentEntries = new ArrayList<>();
    private boolean dirty = false;
    private long lastSaveTime = 0L;
    private long lastPruneMs = 0L;

    private volatile int revision;

    private volatile boolean worldsDirty = true;

    private final Map<String, long[]> scanStamps = new ConcurrentHashMap<>();

    private final Set<String> fillsInFlight = ConcurrentHashMap.newKeySet();

    private volatile boolean joinEntriesLoading;

    private volatile boolean clearJoinBuffer;

    private volatile boolean clearInFlight;

    private final java.util.Set<String> restoringArchives =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    private List<MessageHistoryEntry> pendingJoinEntries = new ArrayList<>();

    private final Map<String, List<MessageHistoryEntry>> pendingByArchive = new HashMap<>();

    private final Map<String, Integer> contentVersions = new HashMap<>();

    private int contentVersion(String archiveId) {
        Integer v = contentVersions.get(archiveId);
        return v == null ? 0 : v;
    }

    private void bumpContentVersion(String archiveId) {
        contentVersions.merge(archiveId, 1, Integer::sum);
    }

    private volatile boolean historyClosing;

    private volatile boolean shutdownLivePlaceholder;

    private int entriesLoadGen;

    public int revision() {
        return this.revision;
    }

    public boolean isLoadingAllWorlds() {
        return this.loadingAllWorlds;
    }

    private void bump() {
        this.revision++;
        this.worldsDirty = true;
    }

    private MessageHistoryManager() {
    }

    public static MessageHistoryManager get() {
        return INSTANCE;
    }

    public synchronized void setCurrentWorld(String archiveId, String worldName) {

        String outgoingArchiveId = currentArchiveId;

        if (outgoingArchiveId != null && !joinEntriesLoading && !clearJoinBuffer
                && !restoreJoinBuffer
                && !restoringArchives.contains(outgoingArchiveId)) {
            List<MessageHistoryEntry> outgoingSnapshot =
                    new ArrayList<>(currentEntries);
            entriesCache.put(outgoingArchiveId, outgoingSnapshot);
            bumpContentVersion(outgoingArchiveId);
            if (dirty) {
                MessageHistoryStorage.saveWorld(outgoingArchiveId, outgoingSnapshot);
            }
        }

        dirty = false;
        if (archiveId == null) {
            entriesLoadGen++;
            joinEntriesLoading = false;
            restoreJoinBuffer = false;
            stashPendingJoin(outgoingArchiveId);
            pendingJoinEntries = new ArrayList<>();
            currentArchiveId = null;
            currentWorldName = null;
            currentEntries = new ArrayList<>();
            entryKeys.clear();
            restoreAvailableCached = false;
            bump();
            return;
        }
        currentArchiveId = archiveId;
        currentWorldName = worldName;
        MessageHistoryStorage.saveWorldName(archiveId, worldName);
        entriesLoadGen++;
        joinEntriesLoading = false;
        restoreJoinBuffer = false;
        stashPendingJoin(outgoingArchiveId);
        pendingJoinEntries = new ArrayList<>();

        List<MessageHistoryEntry> cached = entriesCache.get(archiveId);
        if (cached == null) {
            currentEntries = new ArrayList<>();
            entryKeys.clear();
            joinEntriesLoading = true;
            final int gen = entriesLoadGen;
            final int contentGen = contentVersion(archiveId);
            SCAN_EXECUTOR.execute(() -> {
                List<MessageHistoryEntry> loaded = MessageHistoryStorage.loadWorld(archiveId);
                Minecraft.getInstance().execute(
                        () -> applyJoinedEntries(archiveId, gen, loaded, contentGen));
            });
        } else {
            currentEntries = new ArrayList<>(cached);
            rebuildEntryKeys();
        }
        index.computeIfAbsent(archiveId, id -> new WorldIndex(id, worldName));
        WorldIndex wi = index.get(archiveId);
        wi.worldName = worldName;
        wi.localSave = archiveId.startsWith("sp_");

        recomputeStats(wi);
        drainPendingArchive(archiveId);
        bump();
        refreshRestoreAvailable();
        maybeScheduleAutoCleanup();
    }

    private void stashPendingJoin(String outgoingArchiveId) {
        if (outgoingArchiveId != null && !pendingJoinEntries.isEmpty()) {
            pendingByArchive.computeIfAbsent(outgoingArchiveId,
                    id -> new ArrayList<>()).addAll(pendingJoinEntries);
        }
    }

    private void drainPendingArchive(String archiveId) {
        List<MessageHistoryEntry> extra = pendingByArchive.remove(archiveId);
        if (extra == null || extra.isEmpty()) {
            return;
        }
        if (archiveId.equals(currentArchiveId)) {
            for (MessageHistoryEntry e : extra) {
                recordEventEntry(e);
            }
            return;
        }
        List<MessageHistoryEntry> base = entriesCache.get(archiveId);
        if (base == null) {

            pendingByArchive.put(archiveId, extra);
            return;
        }
        List<MessageHistoryEntry> merged = mergePendingEntries(base, extra);
        entriesCache.put(archiveId, merged);
        bumpContentVersion(archiveId);
        MessageHistoryStorage.saveWorld(archiveId, merged);
        bump();
    }

    static int removeOldestEntries(List<MessageHistoryEntry> list, int maxRemove) {
        int size = list.size();
        if (maxRemove <= 0 || size == 0) {
            return 0;
        }
        int n = Math.min(maxRemove, size);
        Integer[] order = new Integer[size];
        for (int i = 0; i < size; i++) {
            order[i] = i;
        }
        java.util.Arrays.sort(order,
                java.util.Comparator.comparingLong(i -> list.get(i).lastSeen()));
        boolean[] drop = new boolean[size];
        for (int i = 0; i < n; i++) {
            drop[order[i]] = true;
        }
        int w = 0;
        for (int i = 0; i < size; i++) {
            if (!drop[i]) {
                list.set(w++, list.get(i));
            }
        }
        while (list.size() > w) {
            list.remove(list.size() - 1);
        }
        return n;
    }

    public synchronized int deleteOldestFromCurrent(int maxRemove) {
        if (currentArchiveId == null || maxRemove <= 0 || currentEntries.isEmpty()) {
            return 0;
        }
        int removed = removeOldestEntries(currentEntries, maxRemove);
        if (removed == 0) {
            return 0;
        }
        rebuildEntryKeys();
        entriesCache.put(currentArchiveId, new ArrayList<>(currentEntries));
        bumpContentVersion(currentArchiveId);
        WorldIndex wi = index.get(currentArchiveId);
        if (wi != null) {
            recomputeStats(wi);
        }
        dirty = true;
        flushNow();
        bump();
        return removed;
    }

    public void cleanupOldestAsync(String archiveId, int maxRemove,
                                   java.util.function.Consumer<Integer> onDone) {
        cleanupOldestAsync(archiveId, maxRemove, onDone, 0);
    }

    private void cleanupOldestAsync(String archiveId, int maxRemove,
                                    java.util.function.Consumer<Integer> onDone,
                                    int depth) {
        java.util.function.Consumer<Integer> done =
                onDone == null ? r -> { } : onDone;
        if (archiveId == null || maxRemove <= 0 || depth > 2) {
            done.accept(0);
            return;
        }
        synchronized (this) {
            if (restoringArchives.contains(archiveId)) {

                done.accept(0);
                return;
            }
        }
        if (archiveId.equals(currentArchiveId)) {
            done.accept(deleteOldestFromCurrent(maxRemove));
            return;
        }
        final int ver = contentVersion(archiveId);

        SCAN_EXECUTOR.execute(() -> {
            try {

                MessageHistoryStorage.awaitIdle();
                synchronized (this) {
                    if (restoringArchives.contains(archiveId)) {

                        done.accept(0);
                        return;
                    }
                    List<MessageHistoryEntry> cached = entriesCache.get(archiveId);
                    if (cached != null) {
                        if (cached.isEmpty()) {
                            done.accept(0);
                            return;
                        }
                        List<MessageHistoryEntry> copy = new ArrayList<>(cached);
                        int removed = removeOldestEntries(copy, maxRemove);
                        if (removed == 0) {
                            done.accept(0);
                            return;
                        }
                        entriesCache.put(archiveId, copy);
                        bumpContentVersion(archiveId);
                        WorldIndex wi = index.get(archiveId);
                        if (wi != null) {
                            recomputeStats(wi);
                        }

                        MessageHistoryStorage.saveWorld(archiveId, copy)
                                .whenComplete((res, err) -> {
                                    boolean ok = err == null && res != null && res.ok();
                                    if (!ok) {
                                        synchronized (this) {
                                            if (entriesCache.get(archiveId) == copy) {
                                                entriesCache.put(archiveId, cached);
                                            }
                                            bumpContentVersion(archiveId);
                                        }
                                        bump();
                                    }
                                    done.accept(ok ? removed : 0);
                                });
                        bump();
                        return;
                    }
                }

                List<MessageHistoryEntry> loaded =
                        MessageHistoryStorage.loadWorldStrict(archiveId);
                if (loaded == null) {
                    Minecraft.getInstance().execute(() -> done.accept(0));
                    return;
                }
                int removed = removeOldestEntries(loaded, maxRemove);
                if (removed == 0) {
                    Minecraft.getInstance().execute(() -> done.accept(0));
                    return;
                }
                boolean stale;
                synchronized (this) {
                    stale = contentVersion(archiveId) != ver
                            || entriesCache.containsKey(archiveId);
                }
                if (stale) {
                    cleanupOldestAsync(archiveId, maxRemove, done, depth + 1);
                    return;
                }

                MessageHistoryStorage.saveWorld(archiveId, loaded)
                        .whenComplete((res, err) -> {
                            boolean ok = err == null && res != null && res.ok();
                            Minecraft.getInstance().execute(() -> {
                                if (ok) {
                                    synchronized (this) {
                                        if (contentVersion(archiveId) == ver
                                                && !entriesCache.containsKey(archiveId)) {
                                            entriesCache.put(archiveId, new ArrayList<>(loaded));
                                            bumpContentVersion(archiveId);
                                        }
                                        WorldIndex wi = index.get(archiveId);
                                        if (wi != null) {
                                            recomputeStats(wi);
                                        }
                                        bump();
                                    }
                                }
                                done.accept(ok ? removed : 0);
                            });
                        });
            } catch (RuntimeException e) {
                LOGGER.warn("History cleanup failed for archive {}", archiveId, e);
                Minecraft.getInstance().execute(() -> done.accept(0));
            }
        });
    }

    private void maybeScheduleAutoCleanup() {
        if (historyClosing || currentArchiveId == null || joinEntriesLoading) {

            return;
        }
        com.smartanimals.client.SmartAnimalsClientConfig cfg;
        try {
            cfg = com.smartanimals.client.SmartAnimalsClientConfig.getInstance();
        } catch (RuntimeException | LinkageError e) {

            return;
        }
        if (!cfg.isHistoryCleanupEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < cfg.getHistoryCleanupNextRun()) {
            return;
        }
        cfg.setHistoryCleanupNextRun(
                now + cfg.getHistoryCleanupIntervalHours() * 3_600_000L);
        cfg.saveHistoryCleanup();
        String id = currentArchiveId;
        cleanupOldestAsync(id, cfg.getHistoryCleanupCount(), null);
    }

    static List<MessageHistoryEntry> mergePendingEntries(
            List<MessageHistoryEntry> base, List<MessageHistoryEntry> extra) {
        Map<EntryKey, Integer> slots = new HashMap<>();
        for (int i = 0; i < base.size(); i++) {
            slots.putIfAbsent(EntryKey.of(base.get(i)), i);
        }
        List<MessageHistoryEntry> out = new ArrayList<>(base);
        for (MessageHistoryEntry p : extra) {
            EntryKey key = EntryKey.of(p);
            Integer slot = slots.get(key);
            if (slot == null) {
                slots.put(key, out.size());
                out.add(p);
                continue;
            }
            MessageHistoryEntry cur = out.get(slot);
            out.set(slot, new MessageHistoryEntry(
                    cur.mobId(), cur.description(), cur.count() + p.count(),
                    Math.max(cur.lastSeen(), p.lastSeen()), cur.source(), cur.cause()));
        }

        enforceFifoCap(out);
        return out;
    }

    static List<MessageHistoryEntry> mergeSnapshotsMax(
            List<MessageHistoryEntry> base, List<MessageHistoryEntry> extra) {
        Map<EntryKey, Integer> slots = new HashMap<>();
        for (int i = 0; i < base.size(); i++) {
            slots.putIfAbsent(EntryKey.of(base.get(i)), i);
        }
        List<MessageHistoryEntry> out = new ArrayList<>(base);
        for (MessageHistoryEntry p : extra) {
            EntryKey key = EntryKey.of(p);
            Integer slot = slots.get(key);
            if (slot == null) {
                slots.put(key, out.size());
                out.add(p);
                continue;
            }
            MessageHistoryEntry cur = out.get(slot);
            out.set(slot, new MessageHistoryEntry(
                    cur.mobId(), cur.description(),
                    Math.max(cur.count(), p.count()),
                    Math.max(cur.lastSeen(), p.lastSeen()),
                    cur.source(), cur.cause()));
        }
        enforceFifoCap(out);
        return out;
    }

    private static void enforceFifoCap(List<MessageHistoryEntry> out) {
        int excess = out.size() - MAX_ENTRIES_PER_WORLD;
        if (excess <= 0) {
            return;
        }

        int n = out.size();
        long[] keys = new long[n];
        for (int i = 0; i < n; i++) {
            keys[i] = (out.get(i).lastSeen() << 21) | i;
        }
        java.util.Arrays.sort(keys);
        boolean[] drop = new boolean[n];
        for (int i = 0; i < excess; i++) {
            drop[(int) (keys[i] & 0x1FFFFFL)] = true;
        }
        int w = 0;
        for (int i = 0; i < n; i++) {
            if (!drop[i]) {
                out.set(w++, out.get(i));
            }
        }
        out.subList(w, n).clear();
    }

    private static volatile Thread SCAN_THREAD;

    private static final java.util.concurrent.ExecutorService SCAN_EXECUTOR =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "smartanimals-history-scan");
                t.setDaemon(true);
                SCAN_THREAD = t;
                return t;
            });

    private synchronized void applyJoinedEntries(String archiveId, int gen,
                                               List<MessageHistoryEntry> loaded,
                                               int expectedContentVersion) {
        if (gen != entriesLoadGen || !archiveId.equals(currentArchiveId)) {

            drainPendingArchive(archiveId);
            return;
        }
        if (contentVersion(archiveId) != expectedContentVersion) {

            final int retryVersion = contentVersion(archiveId);
            SCAN_EXECUTOR.execute(() -> {

                MessageHistoryStorage.awaitIdle();
                List<MessageHistoryEntry> reloaded =
                        MessageHistoryStorage.loadWorld(archiveId);
                Minecraft.getInstance().execute(() -> applyJoinedEntries(
                        archiveId, gen, reloaded, retryVersion));
            });
            return;
        }

        boolean restoreArmed = restoreJoinBuffer && archiveId.equals(currentArchiveId);
        if (!restoreArmed) {
            joinEntriesLoading = false;
        }
        entriesCache.put(archiveId, loaded);
        bumpContentVersion(archiveId);
        currentEntries = new ArrayList<>(loaded);
        rebuildEntryKeys();

        WorldIndex statsWi = index.get(archiveId);
        if (statsWi != null) {
            recomputeStats(statsWi);
        }
        if (!restoreArmed) {
            List<MessageHistoryEntry> pending = pendingJoinEntries;
            pendingJoinEntries = new ArrayList<>();
            for (MessageHistoryEntry e : pending) {
                recordEventEntry(e);
            }
        }
        drainPendingArchive(archiveId);
        bump();
        maybeScheduleAutoCleanup();
    }

    private void ensureArchiveFilled(String archiveId) {

        if (archiveId == null || !fillsInFlight.add(archiveId)) {
            return;
        }
        if (scanStamps.containsKey(archiveId)
                && !pendingByArchive.containsKey(archiveId)) {
            fillsInFlight.remove(archiveId);
            return;
        }
        SCAN_EXECUTOR.execute(() -> {
            try {
                if (scanStamps.containsKey(archiveId)
                        && !pendingByArchive.containsKey(archiveId)) {
                    return;
                }

                final int fillVersion = contentVersion(archiveId);
                List<MessageHistoryEntry> entries = MessageHistoryStorage.loadWorld(archiveId);
                List<ChatTip> tips = MessageHistoryStorage.loadTips(archiveId);
                List<Discovery> discoveries = MessageHistoryStorage.loadDiscoveries(archiveId);
                String storedName = MessageHistoryStorage.loadWorldName(archiveId);
                long[] stamp = MessageHistoryStorage.archiveStamp(archiveId);
                synchronized (this) {
                    if (contentVersion(archiveId) != fillVersion) {

                        drainPendingArchive(archiveId);
                        return;
                    }
                    WorldIndex wi = index.computeIfAbsent(archiveId,
                            id -> new WorldIndex(id,
                                    storedName == null || storedName.isBlank()
                                            ? id : storedName));
                    if (storedName != null && !storedName.isBlank()) {
                        wi.worldName = storedName;
                    }
                    for (ChatTip tip : tips) {
                        if (!wi.tips.contains(tip)) {
                            wi.tips.add(tip);
                        }
                    }
                    for (Discovery d : discoveries) {
                        boolean known = false;
                        for (Discovery existing : wi.discoveries) {
                            if (existing.mechanicId().equals(d.mechanicId())) {
                                known = true;
                                break;
                            }
                        }
                        if (!known) {
                            wi.discoveries.add(d);
                        }
                    }
                    if (!archiveId.equals(currentArchiveId)
                            && !entriesCache.containsKey(archiveId)) {
                        entriesCache.put(archiveId, entries);
                        bumpContentVersion(archiveId);
                    }
                    scanStamps.put(archiveId, stamp);
                    drainPendingArchive(archiveId);
                }
                Minecraft.getInstance().execute(this::bump);
            } catch (RuntimeException e) {
                LOGGER.warn("Could not lazily load history archive {}", archiveId, e);
            } finally {
                fillsInFlight.remove(archiveId);
            }
        });
    }

    void drainRecoveryArchives() {
        List<String> ids;
        try {
            ids = MessageHistoryStorage.listRecoveryIds();
        } catch (RuntimeException e) {
            LOGGER.warn("Could not list history recovery files", e);
            return;
        }

        MessageHistoryStorage.awaitIdle();
        for (String id : ids) {

            try {
            while (true) {
                MessageHistoryStorage.ClaimedRecovery claimed;
                try {
                    claimed = MessageHistoryStorage.claimRecovery(id).join();
                } catch (Exception e) {
                    LOGGER.warn("History recovery claim failed for archive {}", id, e);
                    break;
                }
                if (claimed == null) {
                    break;
                }
                List<MessageHistoryEntry> pending = claimed.rows;
                if (pending == null) {

                    LOGGER.warn("Unreadable history recovery file for archive {}", id);
                    break;
                }
                if (pending.isEmpty()) {
                    if (!MessageHistoryStorage.deleteClaimedRecovery(claimed).join().ok()) {
                        LOGGER.warn("Could not retire empty recovery claim for {}", id);
                        break;
                    }
                    continue;
                }

                String opId = claimed.salt != null
                        ? claimed.salt
                        : MessageHistoryStorage.recoveryOperationId(pending);
                if (MessageHistoryStorage.loadAppliedOps(id).contains(opId)) {
                    if (!MessageHistoryStorage.deleteClaimedRecovery(claimed).join().ok()) {
                        LOGGER.warn("Could not retire applied recovery claim for {}", id);
                        break;
                    }
                    continue;
                }

                boolean appliedLive;
                synchronized (this) {
                    appliedLive = id.equals(currentArchiveId);
                    if (appliedLive) {

                        for (MessageHistoryEntry e : pending) {
                            recordEventEntry(e);
                        }
                        flushNow();
                    }
                }
                if (appliedLive) {
                    MessageHistoryStorage.awaitIdle();
                    var opResult =
                            MessageHistoryStorage.recordAppliedOp(id, opId).join();
                    MessageHistoryStorage.awaitIdle();
                    if (!opResult.ok()) {
                        LOGGER.warn("Ops manifest write failed for {}; keeping "
                                + "recovery claim {}", id, id);
                        break;
                    }
                    if (!MessageHistoryStorage.deleteClaimedRecovery(claimed).join().ok()) {
                        LOGGER.warn("Claimed recovery for {} could not be deleted "
                                + "after commit; op marker prevents re-apply", id);
                    }
                    MessageHistoryStorage.awaitIdle();

                    synchronized (this) {
                        bumpContentVersion(id);
                    }
                    continue;
                }

                List<MessageHistoryEntry> strict =
                        MessageHistoryStorage.loadWorldStrict(id);
                if (strict == null && MessageHistoryStorage.worldArchiveExists(id)) {
                    LOGGER.warn("History archive {} is unreadable; keeping "
                            + "recovery claim {} pending", id, id);
                    break;
                }
                List<MessageHistoryEntry> base =
                        strict == null ? List.of() : strict;
                List<MessageHistoryEntry> merged = mergePendingEntries(base, pending);
                java.util.Set<String> ops = MessageHistoryStorage.loadAppliedOps(id);
                ops.add(opId);
                var commit = MessageHistoryStorage.commitWorldWithOps(id, merged, ops);
                if (!commit.join().ok()) {
                    LOGGER.warn("Recovery commit failed for archive {}; "
                            + "keeping recovery claim", id);
                    break;
                }
                var del = MessageHistoryStorage.deleteClaimedRecovery(claimed).join();
                if (!del.ok()) {
                    LOGGER.warn("Claimed recovery for {} could not be deleted "
                            + "after commit; op marker prevents re-apply", id);
                }
                MessageHistoryStorage.awaitIdle();
                synchronized (this) {
                    entriesCache.put(id, merged);
                    bumpContentVersion(id);
                    WorldIndex wi = index.get(id);
                    if (wi != null) {
                        wi.uniqueCount = merged.size();
                        long total = 0;
                        long last = 0;
                        for (MessageHistoryEntry e : merged) {
                            total += e.count();
                            if (e.lastSeen() > last) last = e.lastSeen();
                        }
                        wi.totalCount = total;
                        wi.lastSeen = last;
                    }
                }
            }
            } catch (RuntimeException e) {
                LOGGER.warn("History recovery drain failed for archive {}", id, e);
            }
        }
    }

    public void loadAllWorlds() {
        if (loadingAllWorlds) {
            return;
        }
        if (!this.worldsDirty) {

            return;
        }
        this.worldsDirty = false;
        loadingAllWorlds = true;
        SCAN_EXECUTOR.execute(() -> {
            try {
                drainRecoveryArchives();
                MessageHistoryStorage.normalizeLegacyArchiveIds();
                Map<String, LocalWorldMetadata> localSaves = new HashMap<>();
                try {
                    var gameDirectory = Minecraft.getInstance().gameDirectory.toPath();
                    var saveSource = LevelStorageSource.createDefault(gameDirectory.resolve("saves"));
                    var candidates = saveSource.findLevelCandidates();
                    for (LevelSummary summary : saveSource.loadLevelSummaries(candidates).join()) {
                        if (summary != null) {
                            String archiveId = MessageHistoryStorage.sanitize("sp_" + summary.getLevelId());
                            boolean modeKnown = summary.getSettings() != null;
                            localSaves.put(archiveId, new LocalWorldMetadata(
                                    summary.getLevelName(),
                                    modeKnown ? summary.getGameMode() : GameType.SURVIVAL,
                                    modeKnown && summary.hasCommands(),
                                    modeKnown && summary.isHardcore(),
                                    modeKnown
                            ));
                        }
                    }
                } catch (Exception e) {
                    LOGGER.warn("Could not scan local Minecraft saves for the message history list", e);
                }

                synchronized (this) {
                    for (WorldIndex wi : index.values()) {
                        if (wi.archiveId.startsWith("sp_")) {
                            wi.localSave = false;
                            wi.modeKnown = false;
                            wi.hasCommands = false;
                            wi.hardcore = false;
                            wi.gameMode = GameType.SURVIVAL;
                        }
                    }
                    for (Map.Entry<String, LocalWorldMetadata> save : localSaves.entrySet()) {
                        WorldIndex wi = index.computeIfAbsent(save.getKey(),
                                id -> new WorldIndex(id, save.getValue().name()));
                        LocalWorldMetadata metadata = save.getValue();
                        wi.worldName = metadata.name();
                        wi.localSave = true;
                        wi.modeKnown = metadata.modeKnown();
                        wi.hasCommands = metadata.hasCommands();
                        wi.hardcore = metadata.hardcore();
                        wi.gameMode = metadata.gameMode();
                    }
                    bump();
                }

                try {
                    List<String> ids = MessageHistoryStorage.archiveIds();

                    Set<String> seenIds = new HashSet<>(localSaves.keySet());
                    for (String id : ids) {
                        seenIds.add(id);
                        long[] stamp = MessageHistoryStorage.archiveStamp(id);
                        long[] previous = scanStamps.get(id);
                        boolean haveParsed;
                        synchronized (this) {
                            haveParsed = previous != null && java.util.Arrays.equals(previous, stamp)
                                    && index.containsKey(id)
                                    && (entriesCache.containsKey(id) || id.equals(currentArchiveId));
                        }
                        if (haveParsed) {

                            continue;
                        }

                        final int scanVersion = contentVersion(id);
                        List<MessageHistoryEntry> entries;
                        List<ChatTip> tips;
                        List<Discovery> discoveries;
                        try {
                            entries = MessageHistoryStorage.loadWorld(id);
                            tips = MessageHistoryStorage.loadTips(id);
                            discoveries = MessageHistoryStorage.loadDiscoveries(id);
                        } catch (RuntimeException parseFailure) {

                            LOGGER.warn("Could not parse history archive {}", id, parseFailure);
                            continue;
                        }
                        String storedName = MessageHistoryStorage.loadWorldName(id);
                        String resolvedName = storedName == null || storedName.isBlank()
                                ? id
                                : storedName;
                        WorldIndex loaded = new WorldIndex(id, resolvedName);
                        loaded.uniqueCount = entries.size();
                        loaded.tips.addAll(tips);
                        loaded.discoveries.addAll(discoveries);
                        for (MessageHistoryEntry entry : entries) {
                            loaded.totalCount += entry.count();
                            loaded.lastSeen = Math.max(loaded.lastSeen, entry.lastSeen());
                        }
                        boolean fresh;
                        synchronized (this) {
                            fresh = contentVersion(id) == scanVersion;
                            if (fresh) {
                            WorldIndex wi = index.computeIfAbsent(id,
                                    key -> new WorldIndex(id, loaded.worldName));
                            wi.worldName = loaded.worldName;
                            if (id.equals(currentArchiveId)) {

                                recomputeStats(wi);
                            } else {
                                wi.uniqueCount = loaded.uniqueCount;
                                wi.totalCount = loaded.totalCount;
                                wi.lastSeen = loaded.lastSeen;
                            }

                            for (ChatTip tip : loaded.tips) {
                                if (!wi.tips.contains(tip)) {
                                    wi.tips.add(tip);
                                }
                            }
                            for (Discovery d : loaded.discoveries) {
                                boolean known = false;
                                for (Discovery existing : wi.discoveries) {
                                    if (existing.mechanicId().equals(d.mechanicId())) {
                                        known = true;
                                        break;
                                    }
                                }
                                if (!known) {
                                    wi.discoveries.add(d);
                                }
                            }

                            if (!id.equals(currentArchiveId)) {
                                entriesCache.put(id, entries);
                                bumpContentVersion(id);
                            }
                            }
                        }

                        if (fresh) {
                            scanStamps.put(id, stamp);
                        }
                    }

                    synchronized (this) {
                        for (String id : new ArrayList<>(entriesCache.keySet())) {
                            if (!seenIds.contains(id) && !id.equals(currentArchiveId)) {
                                entriesCache.remove(id);
                                bumpContentVersion(id);
                            }
                        }
                        bump();
                    }
                    scanStamps.keySet().removeIf(id -> !seenIds.contains(id));

                } catch (Exception e) {
                    LOGGER.warn("Could not load message history archives", e);
                }
            } finally {
                loadingAllWorlds = false;
            }
        });
    }

    private record LocalWorldMetadata(
            String name,
            GameType gameMode,
            boolean hasCommands,
            boolean hardcore,
            boolean modeKnown
    ) {
    }

    public List<MessageHistoryEntry> currentEntries() {
        return currentEntries;
    }

    public synchronized List<MessageHistoryEntry> entriesFor(String archiveId) {
        if (archiveId == null) {
            return new ArrayList<>();
        }
        if (archiveId.equals(currentArchiveId)) {
            return new ArrayList<>(currentEntries);
        }
        List<MessageHistoryEntry> cached = entriesCache.get(archiveId);
        if (cached == null) {

            ensureArchiveFilled(archiveId);
            return new ArrayList<>();
        }
        return new ArrayList<>(cached);
    }

    public Map<String, WorldIndex> index() {
        return index;
    }

    public synchronized List<WorldIndex> worldsSnapshot() {
        refreshCurrentWorldSettings();
        pruneIndex();
        return new ArrayList<>(index.values());
    }

    private void refreshCurrentWorldSettings() {
        Minecraft minecraft = Minecraft.getInstance();
        var server = minecraft.getSingleplayerServer();
        if (server == null || currentArchiveId == null || !currentArchiveId.startsWith("sp_")) {
            return;
        }

        WorldIndex current = index.get(currentArchiveId);
        if (current == null) {
            return;
        }

        var worldData = server.getWorldData();
        current.gameMode = worldData.getGameType();
        current.hasCommands = worldData.isAllowCommands();
        current.hardcore = worldData.isHardcore();
        current.modeKnown = true;
        current.localSave = true;
    }

    public synchronized void recordEvent(String mobId, String description, int source) {
        recordEvent(mobId, description, source, com.smartanimals.util.MessageCause.UNKNOWN);
    }

    public synchronized void recordEvent(String mobId, String description, int source, int cause) {
        recordEventEntry(new MessageHistoryEntry(mobId, description, 1,
                System.currentTimeMillis() / 1000L, source, cause));
    }

    public synchronized void recordEventEntry(MessageHistoryEntry e) {
        if (currentArchiveId == null) return;
        if (joinEntriesLoading || clearJoinBuffer) {

            pendingJoinEntries.add(e);
            dirty = true;
            bump();
            return;
        }
        EntryKey key = EntryKey.of(e);
        Integer slot = entryKeys.get(key);
        if (slot != null) {
            MessageHistoryEntry cur = currentEntries.get(slot);
            currentEntries.set(slot, new MessageHistoryEntry(
                    e.mobId(), e.description(), cur.count() + e.count(),
                    Math.max(cur.lastSeen(), e.lastSeen()), e.source(), e.cause()));
            dirty = true;
            flushIfNeeded();

            WorldIndex wi = touchCurrentIndex();
            wi.totalCount += e.count();
            if (e.lastSeen() > wi.lastSeen) wi.lastSeen = e.lastSeen();
            bump();
            return;
        }

        if (currentEntries.size() >= MAX_ENTRIES_PER_WORLD) {

            int oldest = 0;
            for (int i = 1; i < currentEntries.size(); i++) {
                if (currentEntries.get(i).lastSeen() < currentEntries.get(oldest).lastSeen()) {
                    oldest = i;
                }
            }
            MessageHistoryEntry evicted = currentEntries.remove(oldest);

            shiftEntryKeysAfterRemove(oldest, EntryKey.of(evicted));

            WorldIndex ewi = touchCurrentIndex();
            ewi.uniqueCount--;
            ewi.totalCount -= evicted.count();
        }
        entryKeys.put(key, currentEntries.size());
        currentEntries.add(e);
        dirty = true;
        flushIfNeeded();
        WorldIndex wi = touchCurrentIndex();
        wi.uniqueCount++;
        wi.totalCount += e.count();
        if (e.lastSeen() > wi.lastSeen) wi.lastSeen = e.lastSeen();
        bump();
    }

    private WorldIndex touchCurrentIndex() {
        WorldIndex wi = index.computeIfAbsent(currentArchiveId,
                id -> new WorldIndex(id, currentWorldName));
        wi.worldName = currentWorldName;
        return wi;
    }

    private void refreshLastSeen(WorldIndex wi) {
        long last = 0;
        for (MessageHistoryEntry e : currentEntries) {
            if (e.lastSeen() > last) last = e.lastSeen();
        }
        wi.lastSeen = last;
    }

    private record EntryKey(String mobId, String description, int source, int cause) {
        private static EntryKey of(MessageHistoryEntry e) {
            return new EntryKey(e.mobId(), e.description(), e.source(), e.cause());
        }
    }

    private void rebuildEntryKeys() {
        entryKeys.clear();
        duplicateKeysPresent = false;
        for (int i = 0; i < currentEntries.size(); i++) {
            MessageHistoryEntry e = currentEntries.get(i);
            if (entryKeys.putIfAbsent(EntryKey.of(e), i) != null) {
                duplicateKeysPresent = true;
            }
        }
    }

    private void shiftEntryKeysAfterRemove(int removedIndex, EntryKey removedKey) {
        if (duplicateKeysPresent) {

            rebuildEntryKeys();
            return;
        }
        entryKeys.remove(removedKey);
        for (Map.Entry<EntryKey, Integer> en : entryKeys.entrySet()) {
            int slot = en.getValue();
            if (slot > removedIndex) {
                en.setValue(slot - 1);
            }
        }
    }

    public synchronized boolean deleteEntry(int entryIndex) {
        if (currentArchiveId == null
                || entryIndex < 0
                || entryIndex >= currentEntries.size()) {
            return false;
        }
        MessageHistoryEntry removed = currentEntries.remove(entryIndex);
        shiftEntryKeysAfterRemove(entryIndex, EntryKey.of(removed));
        entriesCache.put(currentArchiveId, new ArrayList<>(currentEntries));
        bumpContentVersion(currentArchiveId);
        dirty = true;
        flushNow();
        WorldIndex wi = touchCurrentIndex();
        wi.uniqueCount--;
        wi.totalCount -= removed.count();
        if (removed.lastSeen() >= wi.lastSeen) {
            refreshLastSeen(wi);
        }
        bump();
        return true;
    }

    public synchronized boolean deleteEntryFrom(String archiveId, int entryIndex) {
        if (archiveId == null) return false;
        if (archiveId.equals(currentArchiveId)) return deleteEntry(entryIndex);

        List<MessageHistoryEntry> entries = entriesCache.get(archiveId);
        if (entries == null) {

            return false;
        }
        return applyArchiveDelete(archiveId, new ArrayList<>(entries), entryIndex);
    }

    private boolean applyArchiveDelete(String archiveId,
                                       List<MessageHistoryEntry> entries,
                                       int entryIndex) {
        if (entryIndex < 0 || entryIndex >= entries.size()) return false;
        entries.remove(entryIndex);
        entriesCache.put(archiveId, entries);
        bumpContentVersion(archiveId);
        MessageHistoryStorage.saveWorld(archiveId, entries);

        WorldIndex wi = index.get(archiveId);
        if (wi != null) {
            wi.uniqueCount = entries.size();
            long total = 0;
            long last = 0;
            for (MessageHistoryEntry e : entries) {
                total += e.count();
                if (e.lastSeen() > last) last = e.lastSeen();
            }
            wi.totalCount = total;
            wi.lastSeen = last;
        }
        bump();
        return true;
    }

    private static int indexOfEntry(List<MessageHistoryEntry> list,
                                    MessageHistoryEntry expected) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).equals(expected)) {
                return i;
            }
        }
        return -1;
    }

    public synchronized boolean deleteEntryMatching(String archiveId,
                                                    MessageHistoryEntry expected) {
        if (archiveId == null || expected == null) {
            return false;
        }
        if (archiveId.equals(currentArchiveId)) {
            int idx = indexOfEntry(currentEntries, expected);
            return idx >= 0 && deleteEntry(idx);
        }
        List<MessageHistoryEntry> cached = entriesCache.get(archiveId);
        if (cached == null) {
            return false;
        }
        int idx = indexOfEntry(cached, expected);
        return idx >= 0 && applyArchiveDelete(archiveId, new ArrayList<>(cached), idx);
    }

    public synchronized void deleteEntryMatchingAsync(String archiveId,
                                                      MessageHistoryEntry expected,
                                                      java.util.function.Consumer<Boolean> onDone) {
        if (archiveId == null || expected == null) {
            onDone.accept(false);
            return;
        }
        if (archiveId.equals(currentArchiveId)
                || entriesCache.containsKey(archiveId)) {
            onDone.accept(deleteEntryMatching(archiveId, expected));
            return;
        }
        scheduleArchiveMatchLoad(archiveId, expected, contentVersion(archiveId), 0, onDone);
    }

    private void scheduleArchiveMatchLoad(String archiveId, MessageHistoryEntry expected,
                                          int expectedVersion, int attempt,
                                          java.util.function.Consumer<Boolean> onDone) {
        SCAN_EXECUTOR.execute(() -> {
            List<MessageHistoryEntry> loaded = MessageHistoryStorage.loadWorld(archiveId);
            Minecraft.getInstance().execute(() -> {
                synchronized (this) {
                    if (contentVersion(archiveId) != expectedVersion) {
                        if (attempt < 3) {
                            scheduleArchiveMatchLoad(archiveId, expected,
                                    contentVersion(archiveId), attempt + 1, onDone);
                        } else {
                            onDone.accept(false);
                        }
                        return;
                    }
                    List<MessageHistoryEntry> base = entriesCache.get(archiveId);
                    List<MessageHistoryEntry> list = base != null ? base : loaded;
                    int idx = indexOfEntry(list, expected);
                    onDone.accept(idx >= 0
                            && applyArchiveDelete(archiveId, new ArrayList<>(list), idx));
                }
            });
        });
    }

    public synchronized void deleteEntryFromAsync(String archiveId, int entryIndex,
                                                  java.util.function.Consumer<Boolean> onDone) {
        if (archiveId == null) {
            onDone.accept(false);
            return;
        }
        if (archiveId.equals(currentArchiveId)) {
            onDone.accept(deleteEntry(entryIndex));
            return;
        }
        if (entriesCache.containsKey(archiveId)) {
            onDone.accept(deleteEntryFrom(archiveId, entryIndex));
            return;
        }
        scheduleArchiveDeleteLoad(archiveId, entryIndex, contentVersion(archiveId), 0, onDone);
    }

    private void scheduleArchiveDeleteLoad(String archiveId, int entryIndex,
                                           int expectedVersion, int attempt,
                                           java.util.function.Consumer<Boolean> onDone) {
        SCAN_EXECUTOR.execute(() -> {
            List<MessageHistoryEntry> loaded = MessageHistoryStorage.loadWorld(archiveId);
            Minecraft.getInstance().execute(() -> {
                synchronized (this) {
                    if (contentVersion(archiveId) != expectedVersion) {
                        if (attempt < 3) {
                            scheduleArchiveDeleteLoad(archiveId, entryIndex,
                                    contentVersion(archiveId), attempt + 1, onDone);
                        } else {
                            onDone.accept(false);
                        }
                        return;
                    }

                    List<MessageHistoryEntry> base = entriesCache.get(archiveId);
                    onDone.accept(applyArchiveDelete(archiveId,
                            base != null ? new ArrayList<>(base) : loaded, entryIndex));
                }
            });
        });
    }

    public synchronized boolean addTip(String description, String mobId) {
        if (currentArchiveId == null || description == null) return false;
        WorldIndex wi = index.computeIfAbsent(
                currentArchiveId,
                id -> new WorldIndex(id, currentWorldName)
        );
        for (ChatTip existing : wi.tips) {
            if (existing.description().equals(description)) {
                return false;
            }
        }
        wi.tips.add(new ChatTip(description, mobId == null ? "" : mobId,
                System.currentTimeMillis() / 1000L));
        MessageHistoryStorage.saveTips(currentArchiveId, wi.tips);
        bump();
        return true;
    }

    public synchronized boolean addDiscovery(String mechanicId, String mobId, String cause) {
        if (currentArchiveId == null || mechanicId == null || mechanicId.isBlank()) return false;
        WorldIndex wi = index.computeIfAbsent(
                currentArchiveId,
                id -> new WorldIndex(id, currentWorldName)
        );
        for (Discovery existing : wi.discoveries) {
            if (existing.mechanicId().equals(mechanicId)) {
                return false;
            }
        }
        wi.discoveries.add(new Discovery(mechanicId,
                mobId == null ? "" : mobId,
                cause == null ? "witness" : cause,
                System.currentTimeMillis() / 1000L));
        MessageHistoryStorage.saveDiscoveries(currentArchiveId, wi.discoveries);
        bump();
        return true;
    }

    public String currentArchiveId() {
        return currentArchiveId;
    }

    public synchronized String worldNameFor(String archiveId) {
        if (archiveId == null) {
            return "";
        }
        if (archiveId.equals(currentArchiveId)
                && currentWorldName != null && !currentWorldName.isBlank()) {
            return currentWorldName;
        }
        WorldIndex world = index.get(archiveId);
        return world == null || world.worldName == null || world.worldName.isBlank()
                ? archiveId
                : world.worldName;
    }

    public synchronized List<ChatTip> tipsFor(String archiveId) {
        if (archiveId == null) return List.of();
        WorldIndex wi = index.get(archiveId);
        if (wi == null) {
            ensureArchiveFilled(archiveId);
            return List.of();
        }
        ensureArchiveFilled(archiveId);
        return new ArrayList<>(wi.tips);
    }

    public synchronized List<Discovery> discoveriesFor(String archiveId) {
        if (archiveId == null) return List.of();
        WorldIndex wi = index.get(archiveId);
        if (wi == null) {
            ensureArchiveFilled(archiveId);
            return List.of();
        }
        ensureArchiveFilled(archiveId);
        return new ArrayList<>(wi.discoveries);
    }

    private void updateIndex() {
        if (currentArchiveId == null) return;
        WorldIndex wi = index.computeIfAbsent(currentArchiveId, id -> new WorldIndex(id, currentWorldName));
        wi.worldName = currentWorldName;
        recomputeStats(wi);
    }

    private void recomputeStats(WorldIndex wi) {
        wi.uniqueCount = currentEntries.size();
        long total = 0;
        long last = 0;
        for (MessageHistoryEntry e : currentEntries) {
            total += e.count();
            if (e.lastSeen() > last) last = e.lastSeen();
        }
        wi.totalCount = total;
        wi.lastSeen = last;
    }

    private void flushIfNeeded() {
        long now = System.currentTimeMillis();
        if (dirty && now - lastSaveTime > 2000L) {
            flushNow();
        }
    }

    public synchronized java.util.concurrent.CompletableFuture<MessageHistoryStorage.StorageResult> flushNow() {

        if (!dirty || currentArchiveId == null
                || joinEntriesLoading || restoreJoinBuffer) {
            return java.util.concurrent.CompletableFuture.completedFuture(
                    MessageHistoryStorage.StorageResult.OK);
        }

        var future = MessageHistoryStorage.saveWorld(currentArchiveId, currentEntries);
        dirty = false;
        lastSaveTime = System.currentTimeMillis();
        return future;
    }

    public void clearCurrent() {
        clearCurrentAsync(null);
    }

    public void clearCurrentAsync(java.util.function.Consumer<Boolean> onDone) {
        final String clearedId;
        final List<MessageHistoryEntry> snapshotEntries;
        final List<ChatTip> snapshotTips;
        final List<Discovery> snapshotDisc;
        synchronized (this) {
            if (currentArchiveId == null) {
                if (onDone != null) onDone.accept(false);
                return;
            }
            clearedId = currentArchiveId;
            if (clearInFlight || historyClosing) {
                if (onDone != null) onDone.accept(false);
                return;
            }
            clearInFlight = true;
            snapshotEntries = new ArrayList<>(currentEntries);
            WorldIndex wi = index.get(clearedId);
            snapshotTips = wi == null ? new ArrayList<>() : new ArrayList<>(wi.tips);
            snapshotDisc = wi == null ? new ArrayList<>() : new ArrayList<>(wi.discoveries);

            clearJoinBuffer = true;
        }

        final java.util.concurrent.CompletableFuture<MessageHistoryStorage.StorageResult> clearFuture;
        try {
            clearFuture = MessageHistoryStorage.clearToTrash(
                    clearedId, snapshotEntries, snapshotTips, snapshotDisc);
        } catch (Throwable t) {

            LOGGER.warn("Clear of history archive {} could not be queued",
                    clearedId, t);
            synchronized (this) {
                clearJoinBuffer = false;
                clearInFlight = false;

                if (!pendingJoinEntries.isEmpty()) {
                    pendingByArchive
                            .computeIfAbsent(clearedId, k -> new ArrayList<>())
                            .addAll(pendingJoinEntries);
                    pendingJoinEntries = new ArrayList<>();
                }
                if (onDone != null) onDone.accept(false);
                if (historyClosing) {
                    finalizePendingArchives();
                }
            }
            return;
        }
        clearFuture.whenComplete((result, error) -> {
                    boolean ok = error == null && result != null && result.ok();
                    if (!ok) {
                        LOGGER.warn("Clear of history archive {} failed: {}",
                                clearedId, error != null ? error : result);
                    }
                    SCAN_EXECUTOR.execute(() -> {
                        synchronized (MessageHistoryManager.this) {
                            clearJoinBuffer = false;
                            clearInFlight = false;
                            if (historyClosing) {

                                if (!pendingJoinEntries.isEmpty()) {
                                    pendingByArchive
                                            .computeIfAbsent(clearedId,
                                                    k -> new ArrayList<>())
                                            .addAll(pendingJoinEntries);
                                    pendingJoinEntries = new ArrayList<>();
                                }
                                if (onDone != null) onDone.accept(ok);
                                finalizePendingArchives();
                                return;
                            }
                            if (!ok || !clearedId.equals(currentArchiveId)) {

                                List<MessageHistoryEntry> pending = pendingJoinEntries;
                                pendingJoinEntries = new ArrayList<>();
                                for (MessageHistoryEntry e : pending) {
                                    recordEventEntry(e);
                                }
                                if (onDone != null) onDone.accept(false);
                                return;
                            }

                            List<MessageHistoryEntry> pending = pendingJoinEntries;
                            pendingJoinEntries = new ArrayList<>();
                            currentEntries = new ArrayList<>();
                            entryKeys.clear();
                            duplicateKeysPresent = false;
                            entriesCache.put(clearedId, new ArrayList<>());
                            bumpContentVersion(clearedId);
                            WorldIndex w = index.get(clearedId);
                            if (w != null) {
                                w.tips.clear();
                                w.discoveries.clear();
                            }
                            dirty = true;
                            for (MessageHistoryEntry e : pending) {
                                recordEventEntry(e);
                            }
                            flushNow();
                            MessageHistoryStorage.saveTips(clearedId, new ArrayList<>());
                            MessageHistoryStorage.saveDiscoveries(clearedId, new ArrayList<>());
                            restoreAvailableCached = true;
                            updateIndex();
                            bump();
                            if (onDone != null) onDone.accept(true);
                        }
                    });
                });
    }

    private boolean restoreJoinBuffer;

    public void restoreCurrentAsync(java.util.function.Consumer<Boolean> onDone) {
        final String id = currentArchiveId;
        if (id == null) {
            onDone.accept(false);
            return;
        }
        final List<MessageHistoryEntry> liveAtRestore = new ArrayList<>();

        synchronized (this) {
            if (id.equals(currentArchiveId)) {

                joinEntriesLoading = true;
                restoreJoinBuffer = true;

                liveAtRestore.addAll(currentEntries);
            }

            restoringArchives.add(id);
        }

        final List<MessageHistoryEntry> pendingAtRestore;
        synchronized (this) {
            List<MessageHistoryEntry> claimed = pendingByArchive.remove(id);
            pendingAtRestore = claimed == null ? List.of() : claimed;
        }
        SCAN_EXECUTOR.execute(() -> {
            java.nio.file.Path trash = MessageHistoryStorage.findInTrash(id);
            List<MessageHistoryEntry> entries = null;
            List<ChatTip> tips = null;
            List<Discovery> discoveries = null;
            boolean ok = false;
            if (trash != null) {

                var result = MessageHistoryStorage.restoreFromTrash(trash, id).join();
                if (result.ok()) {
                    entries = MessageHistoryStorage.loadWorld(id);
                    tips = MessageHistoryStorage.loadTips(id);
                    discoveries = MessageHistoryStorage.loadDiscoveries(id);
                    ok = true;
                } else {
                    LOGGER.warn("Trash restore of history archive {} failed: {}",
                            id, result.error());
                }
            }
            final boolean done = ok;
            final List<MessageHistoryEntry> fe = entries;
            final List<ChatTip> ft = tips;
            final List<Discovery> fd = discoveries;
            final List<MessageHistoryEntry> fx = liveAtRestore;
            final List<MessageHistoryEntry> fp = pendingAtRestore;
            Minecraft.getInstance().execute(() -> {
                synchronized (this) {
                    if (done) {
                        applyRestoredArchive(id, fe, ft, fd, fx, fp);
                    } else {

                        if (!fp.isEmpty()) {
                            pendingByArchive.computeIfAbsent(id,
                                    k -> new ArrayList<>()).addAll(fp);
                        }
                        releaseRestoreBuffer(id);
                    }
                }
                onDone.accept(done);
            });
        });
    }

    private void releaseRestoreBuffer(String id) {
        restoringArchives.remove(id);
        if (!restoreJoinBuffer || !id.equals(currentArchiveId)) {
            return;
        }
        restoreJoinBuffer = false;
        joinEntriesLoading = false;
        List<MessageHistoryEntry> pending = pendingJoinEntries;
        pendingJoinEntries = new ArrayList<>();
        for (MessageHistoryEntry e : pending) {
            recordEventEntry(e);
        }
    }

    private void applyRestoredArchive(String id,
                                      List<MessageHistoryEntry> entries,
                                      List<ChatTip> tips,
                                      List<Discovery> discoveries,
                                      List<MessageHistoryEntry> liveAtRestore,
                                      List<MessageHistoryEntry> pendingAtRestore) {

        List<MessageHistoryEntry> merged = mergePendingEntries(entries, liveAtRestore);
        if (!pendingAtRestore.isEmpty()) {
            merged = mergePendingEntries(merged, pendingAtRestore);
        }
        if (!id.equals(currentArchiveId)) {

            List<MessageHistoryEntry> cached = entriesCache.get(id);
            if (cached != null && !cached.isEmpty()) {
                merged = mergeSnapshotsMax(merged, cached);
            }
        }
        restoringArchives.remove(id);
        entriesCache.put(id, new ArrayList<>(merged));
        bumpContentVersion(id);

        MessageHistoryStorage.saveWorld(id, merged);
        if (id.equals(currentArchiveId)) {
            currentEntries = merged;
            rebuildEntryKeys();
            joinEntriesLoading = false;
            restoreJoinBuffer = false;

            List<MessageHistoryEntry> pending = pendingJoinEntries;
            pendingJoinEntries = new ArrayList<>();
            for (MessageHistoryEntry e : pending) {
                recordEventEntry(e);
            }

            dirty = !liveAtRestore.isEmpty() || !pending.isEmpty();
            maybeScheduleAutoCleanup();
        }
        WorldIndex wi = index.computeIfAbsent(
                id,
                key -> new WorldIndex(key, id.equals(currentArchiveId) ? currentWorldName : key)
        );
        if (id.equals(currentArchiveId)) {
            wi.worldName = currentWorldName;
        }

        for (ChatTip tip : tips) {
            if (!wi.tips.contains(tip)) {
                wi.tips.add(tip);
            }
        }
        for (Discovery d : discoveries) {
            boolean known = false;
            for (Discovery existing : wi.discoveries) {
                if (existing.mechanicId().equals(d.mechanicId())) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                wi.discoveries.add(d);
            }
        }
        wi.uniqueCount = merged.size();
        long total = 0;
        long last = 0;
        for (MessageHistoryEntry e : merged) {
            total += e.count();
            if (e.lastSeen() > last) last = e.lastSeen();
        }
        wi.totalCount = total;
        wi.lastSeen = last;

        drainPendingArchive(id);
        bump();
        refreshRestoreAvailable();
    }

    private volatile boolean restoreAvailableCached;

    public boolean canRestoreCurrent() {
        return currentArchiveId != null && restoreAvailableCached;
    }

    public void refreshRestoreAvailable() {
        String id = currentArchiveId;
        if (id == null) {
            restoreAvailableCached = false;
            return;
        }
        MessageHistoryStorage.submit(() -> {
            boolean found = MessageHistoryStorage.findInTrash(id) != null;
            if (id.equals(currentArchiveId)) {
                restoreAvailableCached = found;
            }
        });
    }

    public void flushPendingArchivesAsync() {
        List<String> ids;
        synchronized (this) {
            if (historyClosing) {

                return;
            }
            ids = new ArrayList<>(pendingByArchive.keySet());
        }
        if (ids.isEmpty()) {
            return;
        }
        SCAN_EXECUTOR.execute(() -> {
            for (String id : ids) {
                List<MessageHistoryEntry> extra;
                synchronized (this) {
                    if (restoringArchives.contains(id)) {

                        continue;
                    }
                    extra = pendingByArchive.remove(id);
                }
                if (extra == null || extra.isEmpty()) {
                    continue;
                }

                boolean needsDiskLoad = false;
                synchronized (this) {
                    if (id.equals(currentArchiveId)) {
                        for (MessageHistoryEntry e : extra) {
                            recordEventEntry(e);
                        }
                        continue;
                    }
                    List<MessageHistoryEntry> current = entriesCache.get(id);
                    if (current != null) {
                        List<MessageHistoryEntry> target =
                                mergePendingEntries(current, extra);
                        entriesCache.put(id, target);
                        bumpContentVersion(id);
                        MessageHistoryStorage.saveWorld(id, target);
                        bump();
                        continue;
                    }
                    needsDiskLoad = true;
                }
                if (!needsDiskLoad) {
                    continue;
                }
                List<MessageHistoryEntry> base = MessageHistoryStorage.loadWorld(id);
                synchronized (this) {
                    if (id.equals(currentArchiveId)) {
                        for (MessageHistoryEntry e : extra) {
                            recordEventEntry(e);
                        }
                        continue;
                    }
                    List<MessageHistoryEntry> current = entriesCache.get(id);
                    List<MessageHistoryEntry> target = current != null
                            ? mergePendingEntries(current, extra)
                            : mergePendingEntries(base, extra);
                    entriesCache.put(id, target);
                    bumpContentVersion(id);
                    MessageHistoryStorage.saveWorld(id, target);
                    bump();
                }
            }
        });
    }

    public void shutdownFlush() {
        synchronized (this) {
            historyClosing = true;

            shutdownLivePlaceholder = joinEntriesLoading && !restoreJoinBuffer;
            if (shutdownLivePlaceholder) {

                dirty = false;
            }
            joinEntriesLoading = false;
            restoreJoinBuffer = false;

            clearJoinBuffer = false;
            stashPendingJoin(currentArchiveId);
            pendingJoinEntries = new ArrayList<>();
        }
        flushNow();
        finalizePendingArchives();
    }

    void scanBarrier() {
        if (Thread.currentThread() == SCAN_THREAD) {
            return;
        }
        try {
            SCAN_EXECUTOR.submit(() -> null).get();
        } catch (Exception e) {
            LOGGER.warn("History shutdown scan barrier failed", e);
        }
    }

    private void resolveShutdownBases(List<String> needLoad,
                                      Map<String, List<MessageHistoryEntry>> bases,
                                      Set<String> recoveryIds) {
        for (String id : needLoad) {
            try {
                List<MessageHistoryEntry> strict = MessageHistoryStorage.loadWorldStrict(id);
                if (strict == null && MessageHistoryStorage.worldArchiveExists(id)) {
                    recoveryIds.add(id);
                } else {
                    bases.put(id, strict == null ? List.of() : strict);
                }
            } catch (RuntimeException e) {
                LOGGER.warn("Shutdown load failed for history archive {}", id, e);
                recoveryIds.add(id);
            }
        }
    }

    private void finalizePendingArchives() {
        Map<String, List<MessageHistoryEntry>> claimed = new HashMap<>();
        String liveId;
        synchronized (this) {
            liveId = currentArchiveId;
            for (String id : new ArrayList<>(pendingByArchive.keySet())) {
                List<MessageHistoryEntry> extra = pendingByArchive.remove(id);
                if (extra != null && !extra.isEmpty()) {
                    claimed.put(id, extra);
                }
            }
        }
        if (claimed.isEmpty()) {

            scanBarrier();
            MessageHistoryStorage.awaitIdle();
            return;
        }

        scanBarrier();

        Map<String, List<MessageHistoryEntry>> bases = new HashMap<>();
        Set<String> recoveryIds = new HashSet<>();
        List<String> needLoad = new ArrayList<>();
        boolean livePlaceholder = shutdownLivePlaceholder;
        synchronized (this) {
            for (String id : claimed.keySet()) {
                if (id.equals(liveId) && !livePlaceholder) {
                    continue;
                }
                List<MessageHistoryEntry> cached = entriesCache.get(id);
                if (cached != null) {
                    bases.put(id, cached);
                } else {
                    needLoad.add(id);
                }
            }
        }
        if (!needLoad.isEmpty()) {
            if (Thread.currentThread() == SCAN_THREAD) {
                resolveShutdownBases(needLoad, bases, recoveryIds);
            } else {
                try {
                    SCAN_EXECUTOR.submit(() -> {
                        resolveShutdownBases(needLoad, bases, recoveryIds);
                        return null;
                    }).get();
                } catch (Exception e) {
                    LOGGER.warn("Pending-history shutdown scan failed", e);

                    for (String id : needLoad) {
                        if (!bases.containsKey(id)) {
                            recoveryIds.add(id);
                        }
                    }
                }
            }
        }

        Map<String, java.util.concurrent.CompletableFuture<MessageHistoryStorage.StorageResult>> writeFutures =
                new HashMap<>();
        Map<String, List<MessageHistoryEntry>> mergedById = new HashMap<>();
        for (Map.Entry<String, List<MessageHistoryEntry>> en : claimed.entrySet()) {
            String id = en.getKey();
            List<MessageHistoryEntry> extra = en.getValue();
            if (id.equals(liveId) && !livePlaceholder) {

                for (MessageHistoryEntry e : extra) {
                    recordEventEntry(e);
                }
                continue;
            }
            if (recoveryIds.contains(id)) {
                writeFutures.put(id, MessageHistoryStorage.saveRecovery(id, extra));
                mergedById.put(id, extra);
                continue;
            }
            List<MessageHistoryEntry> base = bases.get(id);
            if (base == null) {

                writeFutures.put(id, MessageHistoryStorage.saveRecovery(id, extra));
                mergedById.put(id, extra);
                continue;
            }
            List<MessageHistoryEntry> merged = mergePendingEntries(base, extra);
            synchronized (this) {
                entriesCache.put(id, merged);
                bumpContentVersion(id);
            }
            writeFutures.put(id, MessageHistoryStorage.saveWorld(id, merged));
            mergedById.put(id, merged);
        }

        var liveFuture = flushNow();
        if (liveId != null && !livePlaceholder
                && !writeFutures.containsKey(liveId)) {
            List<MessageHistoryEntry> liveSnapshot;
            synchronized (this) {
                liveSnapshot = new ArrayList<>(currentEntries);
            }
            writeFutures.put(liveId, liveFuture);
            mergedById.put(liveId, liveSnapshot);
        }
        boolean drained = MessageHistoryStorage.awaitIdle();

        boolean needsRecoveryPass = !drained;
        Map<String, List<MessageHistoryEntry>> failed = new HashMap<>();
        for (Map.Entry<String, java.util.concurrent.CompletableFuture<MessageHistoryStorage.StorageResult>> e :
                writeFutures.entrySet()) {
            try {
                if (!e.getValue().get().ok()) {
                    failed.put(e.getKey(), mergedById.get(e.getKey()));
                }
            } catch (Exception ex) {
                failed.put(e.getKey(), mergedById.get(e.getKey()));
            }
        }
        if (!failed.isEmpty()) {
            LOGGER.warn("{} history writes failed at shutdown; parking to recovery",
                    failed.size());
            for (Map.Entry<String, List<MessageHistoryEntry>> e : failed.entrySet()) {
                if (e.getValue() != null && !e.getValue().isEmpty()) {
                    MessageHistoryStorage.saveRecovery(e.getKey(), e.getValue());
                }
            }
            needsRecoveryPass = true;
        }
        if (needsRecoveryPass) {
            MessageHistoryStorage.awaitIdle();
        }

        synchronized (this) {
            if (dirty && currentArchiveId != null) {
                flushNow();
            }
        }
        MessageHistoryStorage.awaitIdle();
    }

    public synchronized void markDeleted(String archiveId) {
        if (archiveId == null) return;
        index.remove(archiveId);
        entriesCache.remove(archiveId);
        bumpContentVersion(archiveId);

        if (archiveId.equals(currentArchiveId) && !dirty) {
            currentEntries = new ArrayList<>();
            entryKeys.clear();
            duplicateKeysPresent = false;
        }
        bump();
    }

    public synchronized void pruneIndex() {
        long now = System.currentTimeMillis();
        if (now - this.lastPruneMs < PRUNE_INTERVAL_MS) return;
        this.lastPruneMs = now;
        List<String> candidates = new ArrayList<>();
        for (String id : index.keySet()) {
            WorldIndex wi = index.get(id);
            if (wi != null && !wi.localSave) {
                candidates.add(id);
            }
        }
        if (candidates.isEmpty()) return;
        MessageHistoryStorage.submit(() -> {
            List<String> gone = new ArrayList<>();
            for (String id : candidates) {

                if (!MessageHistoryStorage.archiveExists(id)) {
                    gone.add(id);
                }
            }
            if (gone.isEmpty()) return;
            synchronized (this) {
                for (String id : gone) {

                    WorldIndex wi = index.get(id);
                    if (wi != null && !wi.localSave
                            && !MessageHistoryStorage.archiveExists(id)) {
                        markDeleted(id);
                    }
                }
            }
        });
    }
}
