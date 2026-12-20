package com.smartanimals.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedDataType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CowMilkData extends SavedData {
    public static final String DATA_NAME = "smartmobs_cow_milk";

    private static final Codec<CowMilkData> CODEC =
                CompoundTag.CODEC.xmap(
                    CowMilkData::load,
                    data -> data.save(new CompoundTag())
                );

    private static final SavedDataType<CowMilkData> TYPE =
                new SavedDataType<>(
                    Identifier.tryBuild("smartanimals", "smartmobs_cow_milk"),
                    CowMilkData::new,
                    CODEC,
                    DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES
                );

    static final int MILK_LIMIT = 20;

    private static final Logger LOGGER =
            LogManager.getLogger("SmartAnimals");

    private static final String MILKS_TAG =
            "Milks";

    private static final String COUNT_TAG =
            "Count";

    private static final String DAY_TAG =
            "Day";

    private final Map<UUID, MilkEntry> milks =
            new HashMap<>();

    public static int dayOf(
            long gameTime
    ) {
        return (int) (gameTime / 24000L);
    }

    static String id(
            UUID uuid
    ) {
        return Long.toHexString(
                uuid.getLeastSignificantBits()
        );
    }

    public CowMilkData() {
    }

    public static CowMilkData load(
            CompoundTag tag
    ) {

        CowMilkData data =
                new CowMilkData();

        CompoundTag milksTag =
                tag.contains(MILKS_TAG)
                        ? tag.getCompoundOrEmpty(MILKS_TAG)
                        : new CompoundTag();

        for (String key : milksTag.keySet()) {

            UUID uuid;

            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException ignored) {
                continue;
            }

            if (milksTag.contains(key)) {

                CompoundTag entryTag =
                        milksTag.getCompoundOrEmpty(key);

                MilkEntry entry = new MilkEntry();

                entry.count =
                        entryTag.contains(COUNT_TAG)
                                ? entryTag.getIntOr(COUNT_TAG, 0)
                                : 0;

                entry.savedDay =
                        entryTag.contains(DAY_TAG)
                                ? entryTag.getIntOr(DAY_TAG, 0)
                                : -1;

                data.milks.put(uuid, entry);

            } else if (milksTag.contains(key)) {

            }
        }

        return data;
    }

    public CompoundTag save(
            CompoundTag tag
    ) {

        CompoundTag milksTag =
                new CompoundTag();

        for (
                Map.Entry<UUID, MilkEntry> entry :
                milks.entrySet()
        ) {

            CompoundTag entryTag =
                    new CompoundTag();

            entryTag.putInt(
                    COUNT_TAG,
                    entry.getValue().count
            );

            entryTag.putInt(
                    DAY_TAG,
                    entry.getValue().savedDay
            );

            milksTag.put(
                    entry.getKey().toString(),
                    entryTag
            );
        }

        tag.put(
                MILKS_TAG,
                milksTag
        );

        return tag;
    }

    public static CowMilkData get(
            ServerLevel level
    ) {

        ServerLevel overworld =
                level.getServer().overworld();

        return overworld
                .getDataStorage()
                .computeIfAbsent(TYPE);
    }

    public static long gameTime(ServerLevel level) {
        return level.getServer().overworld().getGameTime();
    }

    MilkEntry entryFor(
            UUID cowId,
            long gameTime
    ) {

        int currentDay =
                dayOf(gameTime);

        MilkEntry entry =
                milks.get(cowId);

        int prevDay =
                entry == null ? -1 : entry.savedDay;

        if (entry == null
                || entry.savedDay != currentDay) {

            entry = new MilkEntry();
            entry.savedDay = currentDay;

            milks.put(
                    cowId,
                    entry
            );

            setDirty();

            LOGGER.debug(
                    "[CowMilk] RESET cow={} gameTime={} currentDay={} prevDay={} -> count=0",
                    id(cowId),
                    gameTime,
                    currentDay,
                    prevDay
            );
        }

        return entry;
    }

    public int getMilkCount(
            UUID cowId,
            long gameTime
    ) {

        return entryFor(
                cowId,
                gameTime
        ).count;
    }

    public boolean isEmptied(
            UUID cowId,
            long gameTime
    ) {

        MilkEntry entry =
                entryFor(
                        cowId,
                        gameTime
                );

        int count =
                entry.count;

        LOGGER.debug(
                "[CowMilk] CHECK cow={} gameTime={} currentDay={} savedDay={} count={}/{}",
                id(cowId),
                gameTime,
                dayOf(gameTime),
                entry.savedDay,
                count,
                MILK_LIMIT
        );

        if (count >= MILK_LIMIT) {

            LOGGER.debug(
                    "[CowMilk] BLOCK cow={} gameTime={} currentDay={} savedDay={} count={}/{}",
                    id(cowId),
                    gameTime,
                    dayOf(gameTime),
                    entry.savedDay,
                    count,
                    MILK_LIMIT
            );
        }

        return count >= MILK_LIMIT;
    }

    public void forgetCow(UUID cowId) {
        if (cowId != null && milks.remove(cowId) != null) {
            setDirty();
        }
    }

    public int addMilk(
            UUID cowId,
            long gameTime
    ) {

        MilkEntry entry =
                entryFor(
                        cowId,
                        gameTime
                );

        int before =
                entry.count;

        if (entry.count < MILK_LIMIT) {
            entry.count++;
            setDirty();
        }

        LOGGER.debug(
                "[CowMilk] MILK cow={} gameTime={} currentDay={} countBefore={} countAfter={}/{}",
                id(cowId),
                gameTime,
                dayOf(gameTime),
                before,
                entry.count,
                MILK_LIMIT
        );

        return entry.count;
    }

    private static final class MilkEntry {

        int count = 0;
        int savedDay = -1;
    }
}
