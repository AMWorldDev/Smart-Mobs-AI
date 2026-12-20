package com.smartanimals.mechanics;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MechanicWorldData extends SavedData {

    public static final String DATA_NAME = "smartanimals_mechanics";

    private static final Codec<MechanicWorldData> CODEC = CompoundTag.CODEC.xmap(
            MechanicWorldData::load, data -> data.save(new CompoundTag()));

    private static final SavedDataType<MechanicWorldData> TYPE = new SavedDataType<>(
            Identifier.tryBuild("smartanimals", DATA_NAME),
            MechanicWorldData::new,
            CODEC,
            DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);

    private static final int VERSION = 2;

    private static final String VERSION_TAG = "Version";
    private static final String OVERRIDES_TAG = "Overrides";
    private static final String GOLD_PICKUP_TAG = "VanillaGoldPickup";
    private static final String HAS_GOLD_PICKUP_TAG = "HasVanillaGoldPickup";
    private static final String DISCOVERED_TAG = "Discovered";
    private static final String ANNOUNCED_TAG = "Announced";

    private final Map<String, Boolean> overrides = new HashMap<>();

    private Boolean vanillaGoldPickup;

    public MechanicWorldData() {
    }

    public static MechanicWorldData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Boolean override(String id) {
        return overrides.get(id);
    }

    public void setOverride(String id, boolean value) {
        Boolean old = overrides.put(id, value);
        if (old == null || old != value) {
            setDirty();
        }
    }

    public Map<String, Boolean> overrides() {
        return Collections.unmodifiableMap(new HashMap<>(overrides));
    }

    public Boolean vanillaGoldPickup() {
        return vanillaGoldPickup;
    }

    public void setVanillaGoldPickup(boolean value) {
        if (vanillaGoldPickup == null || vanillaGoldPickup != value) {
            vanillaGoldPickup = value;
            setDirty();
        }
    }

    public static MechanicWorldData load(CompoundTag tag) {
        MechanicWorldData data = new MechanicWorldData();

        CompoundTag overrideTag = tag.getCompoundOrEmpty(OVERRIDES_TAG);
        for (String id : overrideTag.keySet()) {
            if (Mechanic.byId(id) != null) {
                data.overrides.put(id, overrideTag.getBooleanOr(id, true));
            }
        }

        if (tag.getBooleanOr(HAS_GOLD_PICKUP_TAG, false)) {
            data.vanillaGoldPickup = tag.getBooleanOr(GOLD_PICKUP_TAG, false);
        }

        if (data.handOverLegacyProgress(tag)) {
            data.setDirty();
        }
        return data;
    }

    private boolean handOverLegacyProgress(CompoundTag tag) {
        Map<UUID, Set<String>> found = readPlayerSets(tag, DISCOVERED_TAG);
        Map<UUID, Set<String>> told = readPlayerSets(tag, ANNOUNCED_TAG);
        if (found.isEmpty() && told.isEmpty()) {
            return false;
        }
        Set<UUID> players = new HashSet<>(found.keySet());
        players.addAll(told.keySet());
        for (UUID player : players) {
            MechanicStore.importProgress(player,
                    found.getOrDefault(player, Set.of()),
                    told.getOrDefault(player, Set.of()));
        }
        return true;
    }

    private static Map<UUID, Set<String>> readPlayerSets(CompoundTag tag, String name) {
        Map<UUID, Set<String>> into = new HashMap<>();
        CompoundTag root = tag.getCompoundOrEmpty(name);
        for (String key : root.keySet()) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            CompoundTag ids = root.getCompoundOrEmpty(key);
            Set<String> set = new HashSet<>();
            for (String id : ids.keySet()) {
                if (Mechanic.byId(id) != null) {
                    set.add(id);
                }
            }
            into.put(uuid, set);
        }
        return into;
    }

    public CompoundTag save(CompoundTag tag) {
        tag.putInt(VERSION_TAG, VERSION);

        CompoundTag overrideTag = new CompoundTag();
        for (Map.Entry<String, Boolean> entry : overrides.entrySet()) {
            overrideTag.putBoolean(entry.getKey(), entry.getValue());
        }
        tag.put(OVERRIDES_TAG, overrideTag);

        tag.putBoolean(HAS_GOLD_PICKUP_TAG, vanillaGoldPickup != null);
        tag.putBoolean(GOLD_PICKUP_TAG, vanillaGoldPickup != null && vanillaGoldPickup);
        return tag;
    }
}