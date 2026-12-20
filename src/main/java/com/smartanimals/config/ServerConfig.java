package com.smartanimals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ServerConfig {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ServerConfig() {
    }

    public static void load(Class<?> configClass) {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("smartanimals");
        Path file = dir.resolve(configClass.getSimpleName() + ".json");
        boolean existed = Files.exists(file);

        JsonObject root = new JsonObject();
        if (existed) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed.isJsonObject()) {
                    root = parsed.getAsJsonObject();
                }
            } catch (Exception e) {
                LOGGER.warn("Could not read {}; using defaults", file, e);
            }
        }

        boolean dirty = false;
        for (Field field : configClass.getDeclaredFields()) {
            int mods = field.getModifiers();
            if (!Modifier.isStatic(mods) || !Modifier.isPublic(mods) || field.isSynthetic()) {
                continue;
            }
            Class<?> type = field.getType();
            if (!isConfigurable(type)) {
                continue;
            }
            try {
                JsonElement element = root.get(field.getName());
                if (element != null && !element.isJsonNull()) {
                    apply(field, type, element);
                } else {
                    root.add(field.getName(), GSON.toJsonTree(field.get(null)));
                    dirty = true;
                }
            } catch (Exception e) {
                LOGGER.warn("Bad value for {} in {}; keeping default", field.getName(), file, e);
            }
        }

        if (!existed || dirty) {
            try {
                Files.createDirectories(dir);
                Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
                LOGGER.info("Wrote default config to {}", file);
            } catch (Exception e) {
                LOGGER.warn("Could not write default config {}", file, e);
            }
        }
    }

    private static boolean isConfigurable(Class<?> type) {
        return type == int.class || type == float.class || type == double.class
                || type == long.class || type == boolean.class;
    }

    private static void apply(Field field, Class<?> type, JsonElement element) throws IllegalAccessException {
        if (type == int.class) {
            field.setInt(null, element.getAsInt());
        } else if (type == float.class) {
            float v = element.getAsFloat();
            if (!Float.isFinite(v)) {
                throw new IllegalArgumentException("non-finite value");
            }
            field.setFloat(null, v);
        } else if (type == double.class) {
            double v = element.getAsDouble();
            if (!Double.isFinite(v)) {
                throw new IllegalArgumentException("non-finite value");
            }
            field.setDouble(null, v);
        } else if (type == long.class) {
            field.setLong(null, element.getAsLong());
        } else if (type == boolean.class) {
            field.setBoolean(null, element.getAsBoolean());
        }
    }
}
