package com.smartanimals.client.history;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import com.smartanimals.util.MessageSource;
import net.minecraft.client.Minecraft;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MessageHistoryStorage {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    public record StorageResult(boolean ok, String error) {
        public static final StorageResult OK = new StorageResult(true, null);

        public static StorageResult fail(String error) {
            return new StorageResult(false, error == null ? "unknown" : error);
        }

        public static StorageResult fail(Throwable t) {
            return fail(t == null ? "unknown" : t.toString());
        }
    }

    private static final Gson GSON = new GsonBuilder().create();

    private static final class Dirs {
        final Path root;
        final Path worlds;
        final Path tips;
        final Path discoveries;
        final Path trash;
        final Path recovery;

        Dirs(Path root) {
            this.root = root;
            this.worlds = root.resolve("worlds");
            this.tips = root.resolve("tips");
            this.discoveries = root.resolve("discoveries");
            this.trash = root.resolve(".trash");
            this.recovery = root.resolve("recovery");
        }
    }

    private static volatile Dirs dirs;
    private static volatile Path testRoot;

    private static Dirs dirs() {
        Dirs d = dirs;
        if (d == null) {
            synchronized (MessageHistoryStorage.class) {
                d = dirs;
                if (d == null) {
                    Path root = testRoot;
                    if (root == null) {
                        root = Minecraft.getInstance().gameDirectory.toPath()
                                .resolve("config").resolve("smartmobs").resolve("history");
                    }
                    d = new Dirs(root);
                    dirs = d;
                }
            }
        }
        return d;
    }

    public static void setRootForTests(Path root) {
        testRoot = root;
        dirs = null;
        dirsReady = false;
    }

    private static final long TRASH_RETENTION_MS = 7L * 24L * 60L * 60L * 1000L;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "SmartMobs-History-IO");
        t.setDaemon(true);
        IO_THREAD = t;
        return t;
    });

    private static volatile Thread IO_THREAD;

    private static volatile boolean dirsReady;

    private MessageHistoryStorage() {
    }

    public static Path root() {
        return dirs().root;
    }

    public static Path worldsDir() {
        return dirs().worlds;
    }

    public static Path tipsDir() {
        return dirs().tips;
    }

    public static List<String> archiveIds() {
        Set<String> ids = new HashSet<>();
        collectArchiveIds(dirs().worlds, ids);
        collectArchiveIds(dirs().tips, ids);
        collectArchiveIds(dirs().discoveries, ids);
        return ids.stream().sorted().toList();
    }

    private static void collectArchiveIds(Path dir, Set<String> ids) {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile).forEach(path -> {
                String name = path.getFileName().toString();
                if (name.endsWith(".ops.json") || name.endsWith(".ops.json.bak")) {
                    return;
                }
                if (name.endsWith(".json")) {
                    ids.add(name.substring(0, name.length() - 5));
                } else if (name.endsWith(".json.bak")) {
                    ids.add(name.substring(0, name.length() - 9));
                }
            });
        } catch (IOException e) {
            LOGGER.warn("Could not list history archive directory {}", dir, e);
        }
    }

    public static Path worldFile(String archiveId) {
        return resolve(dirs().worlds, archiveId);
    }

    public static long[] archiveStamp(String archiveId) {
        return new long[]{
                stampOf(worldFile(archiveId)),
                stampOf(resolve(dirs().tips, archiveId)),
                stampOf(resolve(dirs().discoveries, archiveId)),
                stampOf(worldNameFile(archiveId))
        };
    }

    private static long stampOf(Path file) {
        try {
            if (!Files.exists(file)) {
                return 0L;
            }
            return Files.size(file) * 31L + Files.getLastModifiedTime(file).toMillis();
        } catch (Exception e) {
            return -1L;
        }
    }

    private static Path worldNameFile(String archiveId) {
        return dirs().worlds.resolve(sanitize(archiveId) + ".name");
    }

    public static void saveWorldName(String archiveId, String worldName) {
        if (archiveId == null || worldName == null || worldName.isBlank()) {
            return;
        }
        Path file = worldNameFile(archiveId);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        submit(() -> {
            try {
                Files.createDirectories(dirs().worlds);

                if (Files.exists(file)
                        && worldName.equals(readQuietly(file))) {
                    return;
                }
                Files.writeString(tmp, worldName, StandardCharsets.UTF_8);
                try {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                LOGGER.warn("Could not save display name for history archive {}", archiveId, e);
            }
        });
    }

    public static String loadWorldName(String archiveId) {
        Path file = worldNameFile(archiveId);
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            LOGGER.warn("Could not read display name for history archive {}", archiveId, e);
            return null;
        }
    }

    public static Path trashDir() {
        return dirs().trash;
    }

    public static void ensureDirs() {
        if (dirsReady) {
            return;
        }
        try {
            Files.createDirectories(dirs().root);
            Files.createDirectories(dirs().worlds);
            Files.createDirectories(dirs().tips);
            Files.createDirectories(dirs().discoveries);
            Files.createDirectories(dirs().trash);
            Files.createDirectories(dirs().recovery);
            dirsReady = true;
        } catch (IOException ignored) {
        }
    }

    public static void submit(Runnable task) {
        ensureDirs();
        EXECUTOR.submit(task);
    }

    public static CompletableFuture<StorageResult> submitAsync(
            java.util.function.Supplier<StorageResult> task) {
        return submitValue(() -> {
            try {
                return task.get();
            } catch (Throwable t) {
                return StorageResult.fail(t);
            }
        });
    }

    private static <T> CompletableFuture<T> submitValue(
            java.util.function.Supplier<T> task) {
        ensureDirs();
        CompletableFuture<T> future = new CompletableFuture<>();
        EXECUTOR.submit(() -> {
            try {
                future.complete(task.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        return future;
    }

    public static boolean awaitIdle() {
        if (Thread.currentThread() == IO_THREAD) {
            return true;
        }
        for (int pass = 0; pass < 1000; pass++) {
            try {
                EXECUTOR.submit(() -> { }).get();
            } catch (Exception e) {
                LOGGER.warn("History storage did not drain before shutdown", e);
                return false;
            }
            synchronized (WORLD_SAVES_LOCK) {
                boolean pendingWork = false;
                for (WorldSaveSlot slot : WORLD_SAVES.values()) {
                    if (slot.pending != null || slot.scheduled) {
                        pendingWork = true;
                        break;
                    }
                }
                if (!pendingWork) {
                    return true;
                }
            }
        }
        LOGGER.warn("History storage did not fully quiesce before shutdown");
        return false;
    }

    public static String sanitize(String rawId) {
        if (rawId == null || rawId.isEmpty()) {
            return "unknown";
        }
        StringBuilder out = new StringBuilder(rawId.length());
        for (int i = 0; i < rawId.length(); i++) {
            char c = rawId.charAt(i);
            boolean safe = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '_' || c == '-' || c == '.' || c > 0x7F;
            out.append(safe ? c : '_');
        }
        String id = out.toString();
        while (id.startsWith(".")) {
            id = "_" + id.substring(1);
        }

        return id.length() > 120 ? id.substring(0, 120) : id;
    }

    public static void normalizeLegacyArchiveIds() {
        submitAndWait(() -> {
            if (!Files.isDirectory(dirs().worlds)) {
                return true;
            }
            try (var files = Files.list(dirs().worlds)) {
                for (Path source : files.filter(path -> path.getFileName().toString().endsWith(".json")).toList()) {
                    String fileName = source.getFileName().toString();
                    String rawId = fileName.substring(0, fileName.length() - 5);
                    String normalizedId = sanitize(rawId);
                    if (normalizedId.equals(rawId)) {
                        continue;
                    }

                    String safeId = normalizedId;
                    Path destination = dirs().worlds.resolve(safeId + ".json");
                    if (Files.exists(destination)) {
                        String suffix = "_legacy_" + Integer.toUnsignedString(rawId.hashCode(), 16);
                        int baseLength = Math.max(1, 120 - suffix.length());
                        safeId = normalizedId.substring(0, Math.min(normalizedId.length(), baseLength))
                                + suffix;
                        destination = dirs().worlds.resolve(safeId + ".json");
                        int collision = 2;
                        while (Files.exists(destination)) {
                            safeId = normalizedId.substring(0,
                                    Math.min(normalizedId.length(), Math.max(1, baseLength - 3)))
                                    + suffix + "_" + collision++;
                            destination = dirs().worlds.resolve(safeId + ".json");
                        }
                        LOGGER.warn("Renaming colliding legacy history archive {} to {}",
                                source, destination);
                    }
                    try {
                        moveWithoutReplacing(source, destination);

                        moveSidecar(dirs().worlds.resolve(rawId + ".name"),
                                dirs().worlds.resolve(safeId + ".name"));
                        moveSidecar(dirs().tips.resolve(rawId + ".json"),
                                dirs().tips.resolve(safeId + ".json"));
                        moveSidecar(dirs().discoveries.resolve(rawId + ".json"),
                                dirs().discoveries.resolve(safeId + ".json"));
                        moveSidecar(dirs().worlds.resolve(rawId + ".ops.json"),
                                dirs().worlds.resolve(safeId + ".ops.json"));
                        moveSidecar(dirs().worlds.resolve(rawId + ".json.bak"),
                                dirs().worlds.resolve(safeId + ".json.bak"));
                    } catch (IOException e) {

                        LOGGER.warn("Could not migrate legacy history archive {}", source, e);
                    }
                }
            } catch (IOException e) {
                LOGGER.warn("Could not normalize legacy message history filenames in {}", dirs().worlds, e);
            }
            return true;
        }, false);
    }

    private static String readQuietly(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private static void moveSidecar(Path source, Path destination) {
        if (Files.exists(source) && !Files.exists(destination)) {
            try {
                moveWithoutReplacing(source, destination);
            } catch (IOException e) {
                LOGGER.warn("Could not migrate history sidecar {}", source, e);
            }
        }
    }

    private static void moveWithoutReplacing(Path source, Path destination) throws IOException {
        Files.move(source, destination);
    }

    private static Path resolve(Path dir, String id) {
        return dir.resolve(sanitize(id) + ".json").normalize();
    }

    private static Path resolveTmp(Path dir, String id) {
        return dir.resolve(sanitize(id) + ".json.tmp").normalize();
    }

    private static Path resolveBak(Path dir, String id) {
        return dir.resolve(sanitize(id) + ".json.bak").normalize();
    }

    public static boolean migrateLegacy(String legacyId, String newId) {
        if (legacyId == null || legacyId.equals(newId)) {
            return false;
        }
        Path from = resolve(dirs().worlds, legacyId);
        Path to = resolve(dirs().worlds, newId);
        if (!Files.exists(from) || Files.exists(to)) {
            return false;
        }
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            return false;
        }
        Path fromTips = resolve(dirs().tips, legacyId);
        Path toTips = resolve(dirs().tips, newId);
        if (Files.exists(fromTips) && !Files.exists(toTips)) {
            try {
                Files.move(fromTips, toTips, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception ignored) {
            }
        }
        return true;
    }

    public static List<MessageHistoryEntry> loadWorld(String archiveId) {
        List<MessageHistoryEntry> out = loadWorldStrict(archiveId);
        return out == null ? new ArrayList<>() : out;
    }

    public static List<MessageHistoryEntry> loadWorldStrict(String archiveId) {
        List<MessageHistoryEntry> out = parseWorldFile(resolve(dirs().worlds, archiveId));
        if (out == null) {
            out = parseWorldFile(resolveBak(dirs().worlds, archiveId));
        }
        return out;
    }

    public static boolean worldArchiveExists(String archiveId) {
        return archiveFileExists(dirs().worlds, archiveId);
    }

    public static boolean archiveExists(String archiveId) {
        return archiveFileExists(dirs().worlds, archiveId)
                || archiveFileExists(dirs().tips, archiveId)
                || archiveFileExists(dirs().discoveries, archiveId)
                || archiveFileExists(dirs().recovery, archiveId);
    }

    private static boolean archiveFileExists(Path dir, String archiveId) {
        return Files.exists(resolve(dir, archiveId))
                || Files.exists(resolveBak(dir, archiveId));
    }

    private static Path recoveryFile(String archiveId) {
        return dirs().recovery.resolve(sanitize(archiveId) + ".json").normalize();
    }

    public static CompletableFuture<StorageResult> saveRecovery(
            String archiveId, List<MessageHistoryEntry> pending) {
        if (pending == null || pending.isEmpty()) {
            return CompletableFuture.completedFuture(StorageResult.OK);
        }
        Path file = recoveryFile(archiveId);
        List<MessageHistoryEntry> snapshot = new ArrayList<>(pending);
        return submitAsync(() -> {
            List<MessageHistoryEntry> combined = new ArrayList<>();
            String salt = null;
            List<MessageHistoryEntry> existing = loadRecovery(archiveId);
            if (existing != null && !existing.isEmpty()) {
                String existingSalt = loadRecoverySalt(archiveId);

                boolean alreadyApplied = existingSalt != null
                        && loadAppliedOps(archiveId).contains(existingSalt);
                if (!alreadyApplied) {
                    combined.addAll(existing);
                    salt = existingSalt;
                }
            }
            combined.addAll(snapshot);
            if (salt == null) {
                salt = java.util.UUID.randomUUID().toString();
            }
            return writeAtomic(file, serializeRecoveryRows(combined, salt),
                    dirs().recovery, archiveId);
        });
    }

    private static final String RECOVERY_OP_PREFIX = "__mh_op__:";

    private static String serializeRecoveryRows(
            List<MessageHistoryEntry> rows, String salt) {
        JsonArray arr = new JsonArray();
        for (MessageHistoryEntry e : rows) {
            JsonArray row = new JsonArray();
            row.add(e.mobId());
            row.add(e.description());
            row.add(e.count());
            row.add(e.lastSeen());
            row.add(e.source());
            row.add(e.cause());
            arr.add(row);
        }

        arr.add(RECOVERY_OP_PREFIX + salt);
        return GSON.toJson(arr);
    }

    public static String loadRecoverySalt(String archiveId) {
        String salt = saltFromFile(recoveryFile(archiveId));
        if (salt == null) {
            salt = saltFromFile(resolveBak(dirs().recovery, archiveId));
        }
        return salt;
    }

    private static String saltFromFile(Path file) {
        JsonArray arr = tryReadArray(file);
        if (arr == null) {
            return null;
        }
        for (JsonElement e : arr) {
            try {
                if (e.isJsonPrimitive() && e.getAsString().startsWith(RECOVERY_OP_PREFIX)) {
                    return e.getAsString().substring(RECOVERY_OP_PREFIX.length());
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public static String recoveryTransactionId(String archiveId,
                                               List<MessageHistoryEntry> pending) {
        String salt = loadRecoverySalt(archiveId);
        return salt != null ? salt : recoveryOperationId(pending);
    }

    public static List<String> listRecoveryIds() {
        List<String> ids = new ArrayList<>();
        Path dir = dirs().recovery;
        if (!Files.isDirectory(dir)) {
            return ids;
        }
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        try (var stream = Files.list(dir)) {
            stream.filter(p -> {
                String n = p.getFileName().toString();
                return n.endsWith(".json") || n.endsWith(".claimed.json");
            }).forEach(p -> {
                String name = p.getFileName().toString();
                String id = name.endsWith(".claimed.json")
                        ? name.substring(0, name.length() - ".claimed.json".length())
                        : name.substring(0, name.length() - ".json".length());
                if (seen.add(id)) {
                    ids.add(id);
                }
            });
        } catch (Exception e) {
            LOGGER.warn("Could not list history recovery files in {}", dir, e);
        }
        return ids;
    }

    public static List<MessageHistoryEntry> loadRecovery(String archiveId) {
        List<MessageHistoryEntry> out = parseWorldFile(recoveryFile(archiveId));
        if (out == null) {
            out = parseWorldFile(resolveBak(dirs().recovery, archiveId));
        }
        return out;
    }

    public static CompletableFuture<StorageResult> deleteRecovery(String archiveId) {
        return submitAsync(() -> {
            try {
                Files.deleteIfExists(recoveryFile(archiveId));
                Files.deleteIfExists(resolveTmp(dirs().recovery, archiveId));
                Files.deleteIfExists(resolveBak(dirs().recovery, archiveId));
                return StorageResult.OK;
            } catch (Exception e) {
                LOGGER.warn("Could not delete history recovery file for {}", archiveId, e);
                return StorageResult.fail(e);
            }
        });
    }

    private static Path claimedRecoveryMain(String archiveId) {
        return dirs().recovery.resolve(
                sanitize(archiveId) + ".claimed.json").normalize();
    }

    private static Path claimedRecoveryBak(String archiveId) {
        return dirs().recovery.resolve(
                sanitize(archiveId) + ".claimed.json.bak").normalize();
    }

    public static final class ClaimedRecovery {
        public final String archiveId;

        public final List<MessageHistoryEntry> rows;

        public final String salt;

        public final Path claimedMain;
        public final Path claimedBak;

        private ClaimedRecovery(String archiveId, List<MessageHistoryEntry> rows,
                                String salt, Path claimedMain, Path claimedBak) {
            this.archiveId = archiveId;
            this.rows = rows;
            this.salt = salt;
            this.claimedMain = claimedMain;
            this.claimedBak = claimedBak;
        }
    }

    public static CompletableFuture<ClaimedRecovery> claimRecovery(String archiveId) {
        String id = sanitize(archiveId);
        return submitValue(() -> {
            Path dir = dirs().recovery;
            Path claimedMain = claimedRecoveryMain(id);
            Path claimedBak = claimedRecoveryBak(id);
            Path main = recoveryFile(id);
            Path bak = resolveBak(dir, id);
            Path tmp = resolveTmp(dir, id);
            try {
                boolean hasClaimed = Files.exists(claimedMain) || Files.exists(claimedBak);
                boolean hasLive = Files.exists(main) || Files.exists(bak);
                if (!hasClaimed && !hasLive) {
                    return null;
                }

                Path srcMain = hasClaimed ? claimedMain : main;
                Path srcBak = hasClaimed ? claimedBak : bak;
                List<MessageHistoryEntry> rows = parseWorldFile(srcMain);
                String salt = rows != null ? saltFromFile(srcMain) : null;
                if (rows == null) {
                    rows = parseWorldFile(srcBak);
                    salt = rows != null ? saltFromFile(srcBak) : null;
                }
                if (rows == null) {

                    return new ClaimedRecovery(id, null, null, srcMain, srcBak);
                }
                if (!hasClaimed) {

                    boolean movedBak = false;
                    boolean movedMain = false;
                    try {
                        if (Files.exists(bak)) {
                            Files.move(bak, claimedBak, StandardCopyOption.REPLACE_EXISTING);
                            movedBak = true;
                        }
                        if (Files.exists(main)) {
                            Files.move(main, claimedMain, StandardCopyOption.REPLACE_EXISTING);
                            movedMain = true;
                        }
                        Files.deleteIfExists(tmp);
                    } catch (Exception moveFailure) {
                        try {
                            if (movedMain) {
                                Files.move(claimedMain, main, StandardCopyOption.REPLACE_EXISTING);
                            }
                            if (movedBak) {
                                Files.move(claimedBak, bak, StandardCopyOption.REPLACE_EXISTING);
                            }
                        } catch (Exception rollbackFailure) {
                            LOGGER.warn("Recovery claim rollback failed for {}", id, rollbackFailure);
                        }
                        throw moveFailure;
                    }
                }
                return new ClaimedRecovery(id, rows, salt, claimedMain, claimedBak);
            } catch (Exception e) {
                LOGGER.warn("Could not claim history recovery file for {}", id, e);
                return null;
            }
        });
    }

    public static CompletableFuture<StorageResult> deleteClaimedRecovery(ClaimedRecovery claim) {
        return submitAsync(() -> {
            try {
                Files.deleteIfExists(claim.claimedMain);
                Files.deleteIfExists(claim.claimedBak);
                return StorageResult.OK;
            } catch (Exception e) {
                LOGGER.warn("Could not delete claimed history recovery for {}",
                        claim.archiveId, e);
                return StorageResult.fail(e);
            }
        });
    }

    private static Path opsFile(String archiveId) {
        return dirs().worlds.resolve(sanitize(archiveId) + ".ops.json").normalize();
    }

    public static String recoveryOperationId(List<MessageHistoryEntry> pending) {
        List<String> parts = new ArrayList<>(pending.size());
        for (MessageHistoryEntry e : pending) {
            parts.add(e.mobId() + "" + e.description() + "" + e.count()
                    + "" + e.lastSeen() + "" + e.source() + "" + e.cause());
        }
        java.util.Collections.sort(parts);
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(String.join("", parts).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return String.valueOf(parts.hashCode());
        }
    }

    public static Set<String> loadAppliedOps(String archiveId) {
        Set<String> ops = new HashSet<>();
        JsonArray arr = tryReadArray(opsFile(archiveId));
        if (arr == null) {
            arr = tryReadArray(dirs().worlds.resolve(
                    sanitize(archiveId) + ".ops.json.bak"));
        }
        if (arr == null) {
            return ops;
        }
        for (JsonElement e : arr) {
            try {
                if (e.isJsonPrimitive()) {
                    ops.add(e.getAsString());
                }
            } catch (Exception ignored) {
            }
        }
        return ops;
    }

    public static CompletableFuture<StorageResult> commitWorldWithOps(
            String archiveId, List<MessageHistoryEntry> entries, Set<String> ops) {
        Path file = resolve(dirs().worlds, archiveId);
        List<MessageHistoryEntry> snapshot = new ArrayList<>(entries);
        Set<String> opsSnapshot = new HashSet<>(ops);
        return submitAsync(() -> {
            StorageResult worldResult = writeAtomic(
                    file, serializeWorldEntries(snapshot), dirs().worlds, archiveId);
            if (!worldResult.ok()) {
                return worldResult;
            }
            JsonArray arr = new JsonArray();
            List<String> sorted = new ArrayList<>(opsSnapshot);
            java.util.Collections.sort(sorted);
            for (String op : sorted) {
                arr.add(op);
            }
            return writeAtomic(opsFile(archiveId), GSON.toJson(arr),
                    dirs().worlds, sanitize(archiveId) + ".ops");
        });
    }

    public static CompletableFuture<StorageResult> recordAppliedOp(
            String archiveId, String opId) {
        if (opId == null || opId.isEmpty()) {
            return CompletableFuture.completedFuture(StorageResult.OK);
        }
        return submitAsync(() -> {
            Set<String> ops = loadAppliedOps(archiveId);
            if (ops.contains(opId)) {
                return StorageResult.OK;
            }
            ops.add(opId);
            JsonArray arr = new JsonArray();
            List<String> sorted = new ArrayList<>(ops);
            java.util.Collections.sort(sorted);
            for (String op : sorted) {
                arr.add(op);
            }
            return writeAtomic(opsFile(archiveId), GSON.toJson(arr),
                    dirs().worlds, sanitize(archiveId) + ".ops");
        });
    }

    private static List<MessageHistoryEntry> parseWorldFile(Path file) {
        if (!Files.exists(file)) {
            return null;
        }
        try (JsonReader reader = new JsonReader(
                Files.newBufferedReader(file, StandardCharsets.UTF_8))) {
            if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                return null;
            }
            List<MessageHistoryEntry> out = new ArrayList<>();
            reader.beginArray();
            while (reader.hasNext()) {
                MessageHistoryEntry entry = readEntryRow(reader);
                if (entry != null) {
                    out.add(entry);
                }
            }
            reader.endArray();
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    private static MessageHistoryEntry readEntryRow(JsonReader reader) throws IOException {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue();
            return null;
        }
        String[] fields = new String[6];
        int count = 0;
        reader.beginArray();
        try {
            while (reader.hasNext() && count < fields.length) {
                fields[count++] = reader.nextString();
            }
            while (reader.hasNext()) {
                reader.skipValue();
            }
            reader.endArray();
        } catch (Exception rowFailure) {

            try {
                while (reader.peek() != JsonToken.END_ARRAY) {
                    reader.skipValue();
                }
                reader.endArray();
            } catch (Exception ignored) {
            }
            return null;
        }
        if (count < 4) {
            return null;
        }
        try {
            int source = count > 4 ? toInt(fields[4]) : MessageSource.UNKNOWN;
            int cause = count > 5
                    ? toInt(fields[5])
                    : com.smartanimals.util.MessageCause.UNKNOWN;
            return new MessageHistoryEntry(
                    fields[0], fields[1], toInt(fields[2]), toLong(fields[3]),
                    source, cause);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static int toInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {

            return (int) Double.parseDouble(value);
        }
    }

    private static long toLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return (long) Double.parseDouble(value);
        }
    }

    private static final class WorldSaveSlot {
        List<MessageHistoryEntry> pending;
        List<CompletableFuture<StorageResult>> futures = new ArrayList<>();

        List<MessageHistoryEntry> failedSnapshot;
        boolean scheduled;
    }

    private static final Map<String, WorldSaveSlot> WORLD_SAVES = new HashMap<>();
    private static final Object WORLD_SAVES_LOCK = new Object();

    private static String serializeWorldEntries(List<MessageHistoryEntry> snapshot) {
        JsonArray arr = new JsonArray();
        for (MessageHistoryEntry e : snapshot) {
            JsonArray row = new JsonArray();
            row.add(e.mobId());
            row.add(e.description());
            row.add(e.count());
            row.add(e.lastSeen());
            row.add(e.source());
            row.add(e.cause());
            arr.add(row);
        }
        return GSON.toJson(arr);
    }

    public static CompletableFuture<StorageResult> saveWorld(
            String archiveId, List<MessageHistoryEntry> entries) {
        Path file = resolve(dirs().worlds, archiveId);
        List<MessageHistoryEntry> snapshot = new ArrayList<>(entries);
        CompletableFuture<StorageResult> future = new CompletableFuture<>();
        synchronized (WORLD_SAVES_LOCK) {
            WorldSaveSlot slot = WORLD_SAVES.computeIfAbsent(archiveId, id -> new WorldSaveSlot());
            slot.pending = snapshot;
            slot.futures.add(future);
            slot.failedSnapshot = null;
            if (slot.scheduled) {
                return future;
            }
            slot.scheduled = true;
        }
        submit(() -> runWorldSave(archiveId, file));
        return future;
    }

    public static void retryWorldSave(String archiveId) {
        Path file = resolve(dirs().worlds, archiveId);
        synchronized (WORLD_SAVES_LOCK) {
            WorldSaveSlot slot = WORLD_SAVES.get(archiveId);
            if (slot == null || slot.failedSnapshot == null || slot.scheduled) {
                return;
            }
            slot.pending = slot.failedSnapshot;
            slot.failedSnapshot = null;
            slot.scheduled = true;
        }
        submit(() -> runWorldSave(archiveId, file));
    }

    private static void runWorldSave(String archiveId, Path file) {
        List<MessageHistoryEntry> snapshot;
        List<CompletableFuture<StorageResult>> futures;
        synchronized (WORLD_SAVES_LOCK) {
            WorldSaveSlot slot = WORLD_SAVES.get(archiveId);
            snapshot = slot == null ? null : slot.pending;
            futures = slot == null ? List.of() : new ArrayList<>(slot.futures);
            if (slot != null) {
                slot.pending = null;
                slot.futures.clear();
                slot.scheduled = false;
            }
        }
        if (snapshot == null) {
            for (CompletableFuture<StorageResult> f : futures) {
                f.complete(StorageResult.OK);
            }
            return;
        }
        StorageResult result = writeAtomic(
                file, serializeWorldEntries(snapshot), dirs().worlds, archiveId);
        for (CompletableFuture<StorageResult> f : futures) {
            f.complete(result);
        }
        if (!result.ok()) {

            synchronized (WORLD_SAVES_LOCK) {
                WorldSaveSlot slot = WORLD_SAVES.computeIfAbsent(
                        archiveId, id -> new WorldSaveSlot());
                slot.failedSnapshot = snapshot;
            }
            LOGGER.warn("World history save failed for {}: {}", archiveId, result.error());
        }

        synchronized (WORLD_SAVES_LOCK) {
            WorldSaveSlot slot = WORLD_SAVES.get(archiveId);
            if (slot != null && slot.pending != null) {
                if (!slot.scheduled) {
                    slot.scheduled = true;
                    submit(() -> runWorldSave(archiveId, file));
                }
            } else if (slot != null && !slot.scheduled && slot.failedSnapshot == null) {

                WORLD_SAVES.remove(archiveId);
            }
        }
    }

    public static CompletableFuture<StorageResult> saveTips(String archiveId, List<ChatTip> tips) {
        Path file = resolve(dirs().tips, archiveId);
        List<ChatTip> snapshot = new ArrayList<>(tips);
        return submitAsync(() -> {
            JsonArray arr = new JsonArray();
            for (ChatTip tip : snapshot) {
                JsonArray row = new JsonArray();
                row.add(tip.description());
                row.add(tip.mobId());
                row.add(tip.timestamp());
                arr.add(row);
            }
            return writeAtomic(file, GSON.toJson(arr), dirs().tips, archiveId);
        });
    }

    private static StorageResult writeAtomic(Path file, String json, Path dir, String archiveId) {
        Path tmp = resolveTmp(dir, archiveId);
        Path bak = resolveBak(dir, archiveId);
        try {
            ensureDirs();

            try (FileChannel ch = FileChannel.open(tmp,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buf = ByteBuffer.wrap(json.getBytes(StandardCharsets.UTF_8));
                while (buf.hasRemaining()) {
                    ch.write(buf);
                }
                ch.force(true);
            }

            if (Files.exists(file) && isValidJsonArray(file)) {
                try {
                    Files.copy(file, bak, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    LOGGER.warn("Could not refresh backup for history file {}", file, e);
                }
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }

            try (FileChannel dirChannel = FileChannel.open(dir,
                    StandardOpenOption.READ)) {
                dirChannel.force(true);
            } catch (Exception ignored) {
            }
            return StorageResult.OK;
        } catch (Exception e) {
            LOGGER.warn("Could not save history file {}", file, e);
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
            }
            return StorageResult.fail(e);
        }
    }

    private static JsonArray readArrayWithBackup(Path file, Path bak) {
        JsonArray main = tryReadArray(file);
        return main != null ? main : tryReadArray(bak);
    }

    private static boolean isValidJsonArray(Path file) {
        if (!Files.exists(file)) {
            return false;
        }
        try (JsonReader reader = new JsonReader(
                Files.newBufferedReader(file, StandardCharsets.UTF_8))) {
            if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                return false;
            }
            reader.beginArray();
            while (reader.hasNext()) {
                reader.skipValue();
            }
            reader.endArray();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static JsonArray tryReadArray(Path file) {
        if (!Files.exists(file)) {
            return null;
        }
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            return parsed.isJsonArray() ? parsed.getAsJsonArray() : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static List<ChatTip> loadTips(String archiveId) {
        List<ChatTip> out = new ArrayList<>();
        JsonArray arr = readArrayWithBackup(resolve(dirs().tips, archiveId), resolveBak(dirs().tips, archiveId));
        if (arr == null) {
            return out;
        }
        for (JsonElement e : arr) {
            try {

                if (e.isJsonPrimitive()) {
                    out.add(new ChatTip(e.getAsString(), "", 0L));
                    continue;
                }
                if (!e.isJsonArray()) continue;
                JsonArray a = e.getAsJsonArray();
                if (a.size() < 1) continue;
                String desc = a.get(0).getAsString();
                String mobId = a.size() > 1 ? a.get(1).getAsString() : "";
                long ts = a.size() > 2 ? a.get(2).getAsLong() : 0L;
                out.add(new ChatTip(desc, mobId, ts));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    public static CompletableFuture<StorageResult> saveDiscoveries(String archiveId, List<Discovery> discoveries) {
        Path file = resolve(dirs().discoveries, archiveId);
        List<Discovery> snapshot = new ArrayList<>(discoveries);
        return submitAsync(() -> {
            JsonArray arr = new JsonArray();
            for (Discovery d : snapshot) {
                JsonArray row = new JsonArray();
                row.add(d.mechanicId());
                row.add(d.mobId());
                row.add(d.cause());
                row.add(d.timestamp());
                arr.add(row);
            }
            return writeAtomic(file, GSON.toJson(arr), dirs().discoveries, archiveId);
        });
    }

    public static List<Discovery> loadDiscoveries(String archiveId) {
        List<Discovery> out = new ArrayList<>();
        JsonArray arr = readArrayWithBackup(resolve(dirs().discoveries, archiveId), resolveBak(dirs().discoveries, archiveId));
        if (arr == null) {
            return out;
        }
        for (JsonElement e : arr) {
            try {
                if (!e.isJsonArray()) continue;
                JsonArray a = e.getAsJsonArray();
                if (a.size() < 1) continue;
                String mechanicId = a.get(0).getAsString();
                String mobId = a.size() > 1 ? a.get(1).getAsString() : "";
                String cause = a.size() > 2 ? a.get(2).getAsString() : "witness";
                long ts = a.size() > 3 ? a.get(3).getAsLong() : 0L;
                out.add(new Discovery(mechanicId, mobId, cause, ts));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    public static CompletableFuture<StorageResult> clearToTrash(
            String archiveId,
            List<MessageHistoryEntry> entries,
            List<ChatTip> tips,
            List<Discovery> discoveries) {
        return submitAsync(() -> {
            try {
                ensureDirs();
                Path trashFolder = dirs().trash.resolve(String.valueOf(System.currentTimeMillis()));
                Files.createDirectories(trashFolder);
                String base = sanitize(archiveId);
                StorageResult worldResult = writeAtomic(
                        trashFolder.resolve(base + ".json"),
                        serializeWorldEntries(entries), trashFolder, base);
                if (!worldResult.ok()) {
                    return worldResult;
                }
                JsonArray tipsArr = new JsonArray();
                for (ChatTip tip : tips) {
                    JsonArray row = new JsonArray();
                    row.add(tip.description());
                    row.add(tip.mobId());
                    row.add(tip.timestamp());
                    tipsArr.add(row);
                }
                StorageResult tipsResult = writeAtomic(
                        trashFolder.resolve(base + ".tips.json"),
                        GSON.toJson(tipsArr), trashFolder, base + ".tips");
                if (!tipsResult.ok()) {
                    return tipsResult;
                }
                JsonArray discArr = new JsonArray();
                for (Discovery d : discoveries) {
                    JsonArray row = new JsonArray();
                    row.add(d.mechanicId());
                    row.add(d.mobId());
                    row.add(d.cause());
                    row.add(d.timestamp());
                    discArr.add(row);
                }
                StorageResult discResult = writeAtomic(
                        trashFolder.resolve(base + ".discoveries.json"),
                        GSON.toJson(discArr), trashFolder, base + ".discoveries");
                if (!discResult.ok()) {
                    return discResult;
                }

                deleteQuietly(resolve(dirs().worlds, archiveId));
                deleteQuietly(resolveBak(dirs().worlds, archiveId));
                deleteQuietly(resolveTmp(dirs().worlds, archiveId));
                deleteQuietly(resolve(dirs().tips, archiveId));
                deleteQuietly(resolveBak(dirs().tips, archiveId));
                deleteQuietly(resolveTmp(dirs().tips, archiveId));
                deleteQuietly(resolve(dirs().discoveries, archiveId));
                deleteQuietly(resolveBak(dirs().discoveries, archiveId));
                deleteQuietly(resolveTmp(dirs().discoveries, archiveId));
                return StorageResult.OK;
            } catch (Exception e) {
                LOGGER.warn("Could not snapshot archive {} to trash", archiveId, e);
                return StorageResult.fail(e);
            }
        });
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (Exception e) {
            LOGGER.warn("Could not delete history file {}", path, e);
        }
    }

    public static Path findInTrash(String archiveId) {
        String name = sanitize(archiveId) + ".json";
        try {
            if (!Files.exists(dirs().trash)) {
                return null;
            }
            Path newest = null;
            long newestTs = Long.MIN_VALUE;
            try (var stream = Files.list(dirs().trash)) {
                for (Path dir : (Iterable<Path>) stream.filter(Files::isDirectory)::iterator) {
                    if (!Files.exists(dir.resolve(name))) {
                        continue;
                    }
                    long ts;
                    try {
                        ts = Long.parseLong(dir.getFileName().toString());
                    } catch (NumberFormatException e) {
                        ts = 0L;
                    }
                    if (ts > newestTs) {
                        newestTs = ts;
                        newest = dir;
                    }
                }
            }
            return newest;
        } catch (Exception e) {
            return null;
        }
    }

    public static CompletableFuture<StorageResult> restoreFromTrash(
            Path trashFolder, String archiveId) {
        return submitAsync(() -> {
            Path src = trashFolder.resolve(sanitize(archiveId) + ".json");
            Path dst = resolve(dirs().worlds, archiveId);
            if (!Files.exists(src)) {
                return StorageResult.fail("trash snapshot missing");
            }
            boolean worldMoved = false;
            try {
                ensureDirs();

                if (Files.exists(dst) && isValidJsonArray(dst)) {
                    try {
                        Files.copy(dst, resolveBak(dirs().worlds, archiveId),
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (IOException ignored) {
                    }
                }
                Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING);
                worldMoved = true;

                StorageResult tipsResult = restoreSidecarMerged(
                        trashFolder.resolve(sanitize(archiveId) + ".tips.json"),
                        resolve(dirs().tips, archiveId), archiveId, SidecarKind.TIPS);
                if (!tipsResult.ok()) {
                    rollbackWorldMove(src, dst, worldMoved);
                    return tipsResult;
                }
                StorageResult discResult = restoreSidecarMerged(
                        trashFolder.resolve(sanitize(archiveId) + ".discoveries.json"),
                        resolve(dirs().discoveries, archiveId), archiveId, SidecarKind.DISCOVERIES);
                if (!discResult.ok()) {
                    rollbackWorldMove(src, dst, worldMoved);
                    return discResult;
                }
                return StorageResult.OK;
            } catch (Exception e) {
                LOGGER.warn("Could not restore archive {} from trash", archiveId, e);
                rollbackWorldMove(src, dst, worldMoved);
                return StorageResult.fail(e);
            }
        });
    }

    private enum SidecarKind { TIPS, DISCOVERIES }

    private static StorageResult restoreSidecarMerged(
            Path src, Path dst, String archiveId, SidecarKind kind) {
        try {
            if (!Files.exists(src)) {
                return StorageResult.OK;
            }
            if (!Files.exists(dst)) {
                Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING);
                return StorageResult.OK;
            }
            JsonArray srcArr = tryReadArray(src);
            JsonArray dstArr = tryReadArray(dst);
            if (srcArr == null) {

                return StorageResult.fail("unreadable trash " + kind);
            }
            Set<String> seen = new HashSet<>();
            JsonArray merged = new JsonArray();
            if (dstArr != null) {
                for (JsonElement e : dstArr) {
                    String key = sidecarKey(e, kind);
                    if (key != null && seen.add(key)) {
                        merged.add(e);
                    }
                }
            }
            for (JsonElement e : srcArr) {
                String key = sidecarKey(e, kind);
                if (key == null || seen.add(key)) {
                    merged.add(e);
                }
            }
            Path dir = kind == SidecarKind.TIPS ? dirs().tips : dirs().discoveries;

            StorageResult result = writeAtomic(dst, GSON.toJson(merged), dir, archiveId);
            if (result.ok()) {
                deleteQuietly(src);
            }
            return result;
        } catch (Exception e) {
            return StorageResult.fail(e);
        }
    }

    private static String sidecarKey(JsonElement e, SidecarKind kind) {
        try {
            if (kind == SidecarKind.DISCOVERIES) {
                if (e.isJsonArray() && e.getAsJsonArray().size() > 0) {
                    return "d:" + e.getAsJsonArray().get(0).getAsString();
                }
                return null;
            }
            return "t:" + e.toString();
        } catch (Exception ex) {
            return null;
        }
    }

    private static void rollbackWorldMove(Path src, Path dst, boolean moved) {
        if (!moved) {
            return;
        }
        try {
            if (Files.exists(dst)) {
                Files.move(dst, src, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            LOGGER.warn("Could not roll back trash restore for {}", src, e);
        }
    }

    public static void purgeTrash(Path trashFolder) {
        submit(() -> {
            try {
                if (Files.exists(trashFolder)) {
                    try (var stream = Files.walk(trashFolder)) {
                        stream.sorted(java.util.Comparator.reverseOrder())
                                .forEach(p -> {
                                    try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                                });
                    }
                }
            } catch (Exception ignored) {
            }
        });
    }

    public static void cleanupOldTrash() {
        submit(() -> {
            try {
                if (!Files.exists(dirs().trash)) return;
                long now = System.currentTimeMillis();
                try (var stream = Files.list(dirs().trash)) {
                    stream.filter(Files::isDirectory).forEach(dir -> {
                        try {
                            String name = dir.getFileName().toString();
                            long ts = Long.parseLong(name);
                            if (now - ts > TRASH_RETENTION_MS) {
                                purgeTrash(dir);
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    });
                }
            } catch (Exception ignored) {
            }
        });
    }

    private static <T> T submitAndWait(java.util.concurrent.Callable<T> task, T fallback) {
        if (Thread.currentThread() == IO_THREAD) {
            try {
                return task.call();
            } catch (Exception e) {
                LOGGER.warn("History storage task failed", e);
                return fallback;
            }
        }
        try {

            return EXECUTOR.submit(task).get();
        } catch (Exception e) {
            LOGGER.warn("History storage task did not complete", e);
            return fallback;
        }
    }
}
