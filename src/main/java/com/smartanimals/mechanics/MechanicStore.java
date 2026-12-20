package com.smartanimals.mechanics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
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
import com.smartanimals.util.SmartIo;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MechanicStore {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals/Mechanics");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final int VERSION = 2;

    private static final Object STATE_LOCK = new Object();

    private static final Object WRITE_LOCK = new Object();

    private static final Object WRITE_SCHEDULE = new Object();
    private static boolean writeScheduled;

    private static final Map<String, Boolean> GLOBAL = new HashMap<>();

    private static final Map<UUID, Progress> PLAYERS = new HashMap<>();

    private static boolean vanillaGoldPickup;

    private static String difficultyPreset = "normal";

    private static double difficultyEase = 1.0D;

    private static volatile boolean loaded;

    private static final AtomicBoolean DIRTY = new AtomicBoolean();

    private static Path directory;

    private MechanicStore() {
    }

    static void useDirectory(Path dir) {

        SmartIo.flush();
        synchronized (WRITE_SCHEDULE) {
            writeScheduled = false;
        }
        synchronized (STATE_LOCK) {
            directory = dir;
            loaded = false;
            GLOBAL.clear();
            PLAYERS.clear();
            vanillaGoldPickup = false;
            difficultyPreset = "normal";
            difficultyEase = 1.0D;
            DIRTY.set(false);
        }
    }

    private static final class Progress {
        final Set<String> discovered = new HashSet<>();
        final Set<String> announced = new HashSet<>();
        final Set<String> deathUnlocked = new HashSet<>();
    }

    private static Path dir() {
        Path overridden = directory;
        return overridden != null
                ? overridden
                : FabricLoader.getInstance().getConfigDir().resolve("smartanimals");
    }

    private static Path file() {
        return dir().resolve("mechanics.json");
    }

    private static Path backup() {
        return dir().resolve("mechanics.json.bak");
    }

    private static Path temporary() {
        return dir().resolve("mechanics.json.tmp");
    }

    private static Path legacyFile() {
        return dir().resolve("mechanics-global.json");
    }

    private static void ensureLoaded() {
        if (loaded) {
            return;
        }
        synchronized (STATE_LOCK) {
            if (loaded) {
                return;
            }
            loaded = true;
            read();
        }
    }

    public static void preload() {
        if (loaded) {
            return;
        }
        Thread warmup = new Thread(MechanicStore::ensureLoaded,
                "smartanimals-mechanics-preload");
        warmup.setDaemon(true);
        warmup.start();
    }

    public static Boolean global(String id) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            return GLOBAL.get(id);
        }
    }

    public static Map<String, Boolean> globalAll() {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            return new HashMap<>(GLOBAL);
        }
    }

    public static void setGlobal(String id, boolean value) {
        if (Mechanic.byId(id) == null) {
            return;
        }
        ensureLoaded();
        synchronized (STATE_LOCK) {
            Boolean old = GLOBAL.put(id, value);
            if (old != null && old == value) {
                return;
            }
        }
        markDirty();
    }

    public static boolean vanillaGoldPickup() {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            return vanillaGoldPickup;
        }
    }

    public static void setVanillaGoldPickup(boolean value) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            if (vanillaGoldPickup == value) {
                return;
            }
            vanillaGoldPickup = value;
        }
        markDirty();
    }

    public static String difficultyPreset() {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            return difficultyPreset;
        }
    }

    public static double difficultyEase() {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            return difficultyEase;
        }
    }

    public static void setDifficulty(String preset, double ease) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            if (difficultyPreset.equals(preset) && difficultyEase == ease) {
                return;
            }
            difficultyPreset = preset;
            difficultyEase = ease;
        }
        markDirty();
    }

    private static Progress progress(UUID player) {
        return PLAYERS.computeIfAbsent(player, key -> new Progress());
    }

    public static boolean isDiscovered(UUID player, String id) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            Progress p = PLAYERS.get(player);
            return p != null && p.discovered.contains(id);
        }
    }

    public static Set<String> discovered(UUID player) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            Progress p = PLAYERS.get(player);
            return p == null ? Set.of() : new HashSet<>(p.discovered);
        }
    }

    public static boolean discover(UUID player, String id) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            if (!progress(player).discovered.add(id)) {
                return false;
            }
        }
        markDirty();
        return true;
    }

    public static boolean markAnnounced(UUID player, String id) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            if (!progress(player).announced.add(id)) {
                return false;
            }
        }
        markDirty();
        return true;
    }

    public static boolean isDeathUnlocked(UUID player, String id) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            Progress p = PLAYERS.get(player);
            return p != null && p.deathUnlocked.contains(id);
        }
    }

    public static Set<String> deathUnlocked(UUID player) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            Progress p = PLAYERS.get(player);
            return p == null ? Set.of() : new HashSet<>(p.deathUnlocked);
        }
    }

    public static boolean unlockByDeath(UUID player, String id) {
        ensureLoaded();
        synchronized (STATE_LOCK) {
            if (!progress(player).deathUnlocked.add(id)) {
                return false;
            }
        }
        markDirty();
        return true;
    }

    static void importProgress(UUID player, Set<String> discoveredIds, Set<String> announcedIds) {
        ensureLoaded();
        boolean changed = false;
        synchronized (STATE_LOCK) {
            Progress p = progress(player);
            changed |= p.discovered.addAll(discoveredIds);
            changed |= p.announced.addAll(announcedIds);
        }
        if (changed) {
            markDirty();
        }
    }

    private static void markDirty() {
        DIRTY.set(true);

        synchronized (WRITE_SCHEDULE) {
            if (writeScheduled) {
                return;
            }
            writeScheduled = true;
        }
        SmartIo.submit(() -> {
            try {
                writeOnce();
            } finally {
                synchronized (WRITE_SCHEDULE) {
                    writeScheduled = false;
                }

                if (DIRTY.get()) {
                    markDirty();
                }
            }
        });
    }

    public static void flush() {
        if (!loaded) {
            return;
        }
        SmartIo.submit(MechanicStore::writeOnce);
        SmartIo.flush();
    }

    private static void writeOnce() {
        if (!DIRTY.compareAndSet(true, false)) {
            return;
        }
        String json;
        synchronized (STATE_LOCK) {
            json = GSON.toJson(serialize());
        }
        synchronized (WRITE_LOCK) {
            try {
                Files.createDirectories(dir());
                Path tmp = temporary();
                try (FileChannel channel = FileChannel.open(tmp,
                        StandardOpenOption.WRITE,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING)) {
                    channel.write(ByteBuffer.wrap(json.getBytes(StandardCharsets.UTF_8)));
                    channel.force(true);
                }
                Path live = file();
                if (Files.exists(live)) {
                    try {
                        Files.copy(live, backup(), StandardCopyOption.REPLACE_EXISTING);
                    } catch (IOException e) {
                        LOGGER.warn("Could not refresh the mechanics backup", e);
                    }
                }
                try {
                    Files.move(tmp, live,
                            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, live, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Exception e) {
                DIRTY.set(true);
                LOGGER.warn("Could not write {}; the change is still in memory", file(), e);
            }
        }
    }

    private static JsonObject serialize() {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        JsonObject global = new JsonObject();
        for (Map.Entry<String, Boolean> entry : GLOBAL.entrySet()) {
            global.addProperty(entry.getKey(), entry.getValue());
        }
        root.add("global", global);
        root.addProperty("vanillaGoldPickup", vanillaGoldPickup);
        root.addProperty("difficultyPreset", difficultyPreset);
        root.addProperty("difficultyEase", difficultyEase);
        JsonObject players = new JsonObject();
        for (Map.Entry<UUID, Progress> entry : PLAYERS.entrySet()) {
            JsonObject p = new JsonObject();
            p.add("discovered", array(entry.getValue().discovered));
            p.add("announced", array(entry.getValue().announced));
            p.add("deathUnlocked", array(entry.getValue().deathUnlocked));
            players.add(entry.getKey().toString(), p);
        }
        root.add("players", players);
        return root;
    }

    private static JsonArray array(Set<String> ids) {
        JsonArray out = new JsonArray();
        List<String> sorted = new ArrayList<>(ids);
        sorted.sort(String::compareTo);
        for (String id : sorted) {
            out.add(id);
        }
        return out;
    }

    private static void read() {
        Path live = file();
        if (Files.exists(live) && readInto(live)) {
            migrateLegacy();
            return;
        }
        if (Files.exists(live)) {
            preserveCorrupt(live);
        }
        Path bak = backup();
        if (Files.exists(bak) && readInto(bak)) {
            LOGGER.warn("Loaded mechanics from the backup; the main file was unreadable");
            DIRTY.set(true);
            migrateLegacy();
            return;
        }
        migrateLegacy();
    }

    private static void preserveCorrupt(Path live) {
        try {
            Path kept = dir().resolve("mechanics.json.corrupt");
            Files.move(live, kept, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("Unreadable mechanics file kept at {} instead of being overwritten", kept);
        } catch (IOException e) {
            LOGGER.warn("Could not move the unreadable mechanics file aside", e);
        }
    }

    private static boolean readInto(Path path) {
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                return false;
            }
            JsonObject root = parsed.getAsJsonObject();
            Map<String, Boolean> global = new HashMap<>();
            if (root.has("global") && root.get("global").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("global").entrySet()) {
                    if (Mechanic.byId(entry.getKey()) != null && entry.getValue().isJsonPrimitive()) {
                        global.put(entry.getKey(), entry.getValue().getAsBoolean());
                    }
                }
            }
            Map<UUID, Progress> players = new HashMap<>();
            if (root.has("players") && root.get("players").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("players").entrySet()) {
                    UUID uuid = parseUuid(entry.getKey());
                    if (uuid == null || !entry.getValue().isJsonObject()) {
                        continue;
                    }
                    JsonObject p = entry.getValue().getAsJsonObject();
                    Progress progress = new Progress();
                    readIds(p, "discovered", progress.discovered);
                    readIds(p, "announced", progress.announced);
                    readIds(p, "deathUnlocked", progress.deathUnlocked);
                    players.put(uuid, progress);
                }
            }
            boolean gold = root.has("vanillaGoldPickup")
                    && root.get("vanillaGoldPickup").isJsonPrimitive()
                    && root.get("vanillaGoldPickup").getAsBoolean();
            String preset = root.has("difficultyPreset")
                    && root.get("difficultyPreset").isJsonPrimitive()
                    ? root.get("difficultyPreset").getAsString()
                    : "normal";
            double ease = root.has("difficultyEase")
                    && root.get("difficultyEase").isJsonPrimitive()
                    ? root.get("difficultyEase").getAsDouble()
                    : 1.0D;
            synchronized (STATE_LOCK) {
                GLOBAL.clear();
                GLOBAL.putAll(global);
                PLAYERS.clear();
                PLAYERS.putAll(players);
                vanillaGoldPickup = gold;
                difficultyPreset = preset;
                difficultyEase = ease;
            }
            return true;
        } catch (Exception e) {
            LOGGER.warn("Could not read {}", path, e);
            return false;
        }
    }

    private static void readIds(JsonObject owner, String key, Set<String> into) {
        if (!owner.has(key) || !owner.get(key).isJsonArray()) {
            return;
        }
        for (JsonElement element : owner.getAsJsonArray(key)) {
            if (element.isJsonPrimitive()) {
                String id = element.getAsString();
                if (Mechanic.byId(id) != null) {
                    into.add(id);
                }
            }
        }
    }

    private static UUID parseUuid(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void migrateLegacy() {
        Path legacy = legacyFile();
        if (!Files.exists(legacy)) {
            return;
        }
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(legacy, StandardCharsets.UTF_8));
            if (parsed.isJsonObject()) {
                synchronized (STATE_LOCK) {
                    for (Map.Entry<String, JsonElement> entry : parsed.getAsJsonObject().entrySet()) {
                        if (Mechanic.byId(entry.getKey()) != null
                                && entry.getValue().isJsonPrimitive()
                                && !GLOBAL.containsKey(entry.getKey())) {
                            GLOBAL.put(entry.getKey(), entry.getValue().getAsBoolean());
                        }
                    }
                }
                DIRTY.set(true);
            }
            Files.move(legacy, dir().resolve("mechanics-global.json.migrated"),
                    StandardCopyOption.REPLACE_EXISTING);
            LOGGER.info("Migrated the old mechanics-global.json into mechanics.json");
        } catch (Exception e) {
            LOGGER.warn("Could not migrate {}", legacy, e);
        }
    }
}