package com.smartanimals.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SmartMobsMessages extends SavedData {
    public static final String DATA_NAME = "smartmobs_messages";

    private static final Codec<SmartMobsMessages> CODEC =
                CompoundTag.CODEC.xmap(
                    SmartMobsMessages::load,
                    data -> data.save(new CompoundTag())
                );

    private static final SavedDataType<SmartMobsMessages> TYPE =
                new SavedDataType<>(
                    Identifier.tryBuild("smartanimals", "smartmobs_messages"),
                    SmartMobsMessages::new,
                    CODEC,
                    DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES
                );

    private static final String PLAYERS_TAG =
            "Players";

    private static final String WELCOME_TAG =
            "WelcomeMessages";

    private static final String TIPS_ENABLED_TAG =
            "TipsEnabled";

    private static final String SHOWN_TIPS_TAG =
            "ShownTips";

    private static final String KEY_ENABLED =
            "Enabled";
    private static final String KEY_COLOR =
            "Color";
    private static final String KEY_COLOR_INDEX =
            "ColorIndex";
    private static final String KEY_CUSTOM_COLOR =
            "CustomColor";
    private static final String KEY_FONT_INDEX =
            "FontIndex";
    private static final String KEY_OPACITY =
            "Opacity";

    private static final int MAX_COLOR_INDEX = 255;
    private static final int MAX_FONT_INDEX = 21;

    static final boolean DEFAULT_ENABLED = true;
    static final int DEFAULT_COLOR_INDEX = 0;
    static final int DEFAULT_CUSTOM_COLOR = -1;
    static final int DEFAULT_FONT_INDEX = 0;
    static final int DEFAULT_OPACITY = 100;

    static final int DEFAULT_COLOR_RGB = 0xDC143C;

    static final boolean DEFAULT_TIPS_ENABLED = true;

    private final Map<UUID, PlayerData> settings =
            new HashMap<>();

    private final Map<UUID, Boolean> welcomeMessages =
            new HashMap<>();

    private final Map<UUID, Boolean> tipsEnabled =
            new HashMap<>();

    private final Map<UUID, Set<String>> shownTips =
            new HashMap<>();

    public SmartMobsMessages() {
    }

    public static SmartMobsMessages load(
            CompoundTag tag
    ) {

        SmartMobsMessages data =
                new SmartMobsMessages();

        CompoundTag playersTag =
                tag.contains(PLAYERS_TAG)
                        ? tag.getCompoundOrEmpty(PLAYERS_TAG)
                        : new CompoundTag();

        java.util.Set<String> playerKeys = playersTag.keySet();
        for (String uuidString : playerKeys) {

            if (!playersTag.contains(uuidString)) {
                continue;
            }

            try {
                UUID uuid = UUID.fromString(uuidString);
                data.settings.put(
                        uuid,
                        new PlayerData(playersTag.getCompoundOrEmpty(uuidString))
                );
            } catch (IllegalArgumentException ignored) {
            }
        }

        CompoundTag welcomeTag =
                tag.contains(WELCOME_TAG)
                        ? tag.getCompoundOrEmpty(WELCOME_TAG)
                        : new CompoundTag();

        java.util.Set<String> welcomeKeys = welcomeTag.keySet();
        for (String uuidString : welcomeKeys) {

            try {
                UUID uuid = UUID.fromString(uuidString);
                if (welcomeTag.contains(uuidString)) {
                    data.welcomeMessages.put(uuid, welcomeTag.getBooleanOr(uuidString, false));
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        CompoundTag tipsEnabledTag =
                tag.contains(TIPS_ENABLED_TAG)
                        ? tag.getCompoundOrEmpty(TIPS_ENABLED_TAG)
                        : new CompoundTag();

        for (String uuidString : tipsEnabledTag.keySet()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                data.tipsEnabled.put(uuid, tipsEnabledTag.getBooleanOr(uuidString, DEFAULT_TIPS_ENABLED));
            } catch (IllegalArgumentException ignored) {
            }
        }

        CompoundTag shownTipsTag =
                tag.contains(SHOWN_TIPS_TAG)
                        ? tag.getCompoundOrEmpty(SHOWN_TIPS_TAG)
                        : new CompoundTag();

        for (String uuidString : shownTipsTag.keySet()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                CompoundTag tipKeys =
                        shownTipsTag.getCompoundOrEmpty(uuidString);
                for (String key : tipKeys.keySet()) {
                    data.shownTips
                            .computeIfAbsent(uuid, k -> new HashSet<>())
                            .add(key);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        return data;
    }

    public CompoundTag save(
            CompoundTag tag
    ) {

        CompoundTag playersTag =
                new CompoundTag();

        for (
                Map.Entry<UUID, PlayerData> entry :
                settings.entrySet()
        ) {

            CompoundTag playerTag =
                    new CompoundTag();

            entry.getValue().save(playerTag);

            playersTag.put(
                    entry.getKey().toString(),
                    playerTag
            );
        }

        tag.put(
                PLAYERS_TAG,
                playersTag
        );

        CompoundTag welcomeTag =
                new CompoundTag();

        for (
                Map.Entry<UUID, Boolean> entry :
                welcomeMessages.entrySet()
        ) {

            welcomeTag.putBoolean(
                    entry.getKey().toString(),
                    entry.getValue()
            );
        }

        tag.put(
                WELCOME_TAG,
                welcomeTag
        );

        CompoundTag tipsEnabledTag =
                new CompoundTag();

        for (Map.Entry<UUID, Boolean> entry : tipsEnabled.entrySet()) {
            tipsEnabledTag.putBoolean(
                    entry.getKey().toString(),
                    entry.getValue()
            );
        }

        tag.put(
                TIPS_ENABLED_TAG,
                tipsEnabledTag
        );

        CompoundTag shownTipsTag =
                new CompoundTag();

        for (Map.Entry<UUID, Set<String>> entry : shownTips.entrySet()) {
            CompoundTag tipKeys = new CompoundTag();
            for (String key : entry.getValue()) {
                tipKeys.putBoolean(key, true);
            }
            shownTipsTag.put(entry.getKey().toString(), tipKeys);
        }

        tag.put(
                SHOWN_TIPS_TAG,
                shownTipsTag
        );

        return tag;
    }

    public static SmartMobsMessages get(
            ServerLevel level
    ) {

        ServerLevel overworld =
                level.getServer().overworld();

        return overworld
                .getDataStorage()
                .computeIfAbsent(TYPE);
    }

    private static SmartMobsMessages get(
            ServerPlayer player
    ) {
        return get(player.level());
    }

    private static PlayerData getOrCreate(
            SmartMobsMessages data,
            UUID uuid
    ) {
        return data.settings.computeIfAbsent(
                uuid,
                k -> new PlayerData()
        );
    }

    private static PlayerData get(
            SmartMobsMessages data,
            UUID uuid
    ) {
        return data.settings.get(uuid);
    }

    private static int clamp(
            int value,
            int min,
            int max
    ) {
        return Math.max(min, Math.min(max, value));
    }

    public static boolean isEnabled(
            ServerPlayer player
    ) {

        PlayerData pd = get(
                get(player),
                player.getUUID()
        );

        return pd == null
                ? DEFAULT_ENABLED
                : pd.enabled;
    }

    public static void setEnabled(
            ServerPlayer player,
            boolean enabled
    ) {

        SmartMobsMessages data = get(player);
        PlayerData pd = getOrCreate(data, player.getUUID());

        if (pd.enabled == enabled) {
            return;
        }

        pd.enabled = enabled;
        data.setDirty();
    }

    public static boolean toggle(
            ServerPlayer player
    ) {

        SmartMobsMessages data = get(player);
        PlayerData pd = getOrCreate(data, player.getUUID());

        pd.enabled = !pd.enabled;
        data.setDirty();

        return pd.enabled;
    }

    public static boolean hasSeenWelcomeMessage(
            ServerPlayer player
    ) {

        SmartMobsMessages data = get(player);

        Boolean seen =
                data.welcomeMessages.get(player.getUUID());

        return seen != null
                && seen;
    }

    public static void markWelcomeMessageSeen(
            ServerPlayer player
    ) {

        SmartMobsMessages data = get(player);
        UUID uuid = player.getUUID();

        Boolean oldState =
                data.welcomeMessages.get(uuid);

        if (oldState != null
                && oldState) {
            return;
        }

        data.welcomeMessages.put(uuid, true);
        data.setDirty();
    }

    public static boolean areTipsEnabled(
            ServerPlayer player
    ) {

        SmartMobsMessages data = get(player);

        Boolean enabled =
                data.tipsEnabled.get(player.getUUID());

        return enabled == null
                ? DEFAULT_TIPS_ENABLED
                : enabled;
    }

    public static void setTipsEnabled(
            ServerPlayer player,
            boolean enabled
    ) {

        SmartMobsMessages data = get(player);
        UUID uuid = player.getUUID();

        Boolean current = data.tipsEnabled.get(uuid);
        if (current != null && current == enabled) {
            return;
        }

        data.tipsEnabled.put(uuid, enabled);
        data.setDirty();
    }

    public static boolean hasSeenTip(
            ServerPlayer player,
            String tipKey
    ) {

        if (tipKey == null) {
            return true;
        }

        SmartMobsMessages data = get(player);
        Set<String> seen = data.shownTips.get(player.getUUID());

        return seen != null && seen.contains(tipKey);
    }

    public static void markTipSeen(
            ServerPlayer player,
            String tipKey
    ) {

        if (tipKey == null) {
            return;
        }

        SmartMobsMessages data = get(player);
        Set<String> seen =
                data.shownTips.computeIfAbsent(
                        player.getUUID(),
                        k -> new HashSet<>()
                );

        if (seen.add(tipKey)) {
            data.setDirty();
        }
    }

    public static int getMessageColor(
            ServerPlayer player
    ) {

        PlayerData pd = get(
                get(player),
                player.getUUID()
        );

        return pd == null
                ? DEFAULT_COLOR_RGB
                : pd.color;
    }

    public static void setMessageColor(
            ServerPlayer player,
            int color
    ) {

        SmartMobsMessages data = get(player);
        PlayerData pd = getOrCreate(data, player.getUUID());

        int rgb = color & 0x00FFFFFF;

        if (pd.color == rgb
                && pd.customColor == rgb
                && pd.colorIndex == DEFAULT_COLOR_INDEX) {
            return;
        }

        pd.color = rgb;
        pd.customColor = rgb;
        pd.colorIndex = DEFAULT_COLOR_INDEX;

        data.setDirty();
    }

    public static int getColorIndex(
            ServerPlayer player
    ) {

        PlayerData pd = get(
                get(player),
                player.getUUID()
        );

        return pd == null
                ? DEFAULT_COLOR_INDEX
                : pd.colorIndex;
    }

    public static void setColorIndex(
            ServerPlayer player,
            int colorIndex
    ) {

        SmartMobsMessages data = get(player);
        PlayerData pd = getOrCreate(data, player.getUUID());

        int clamped = clamp(
                colorIndex,
                0,
                MAX_COLOR_INDEX
        );

        if (pd.colorIndex == clamped) {
            return;
        }

        pd.colorIndex = clamped;
        data.setDirty();
    }

    public static int getCustomColor(
            ServerPlayer player
    ) {

        PlayerData pd = get(
                get(player),
                player.getUUID()
        );

        return pd == null
                ? DEFAULT_CUSTOM_COLOR
                : pd.customColor;
    }

    public static void setCustomColor(
            ServerPlayer player,
            int customColor
    ) {

        SmartMobsMessages data = get(player);
        PlayerData pd = getOrCreate(data, player.getUUID());

        int value = customColor < 0
                ? -1
                : (customColor & 0x00FFFFFF);

        if (pd.customColor == value) {
            return;
        }

        pd.customColor = value;
        data.setDirty();
    }

    public static int getFontIndex(
            ServerPlayer player
    ) {

        PlayerData pd = get(
                get(player),
                player.getUUID()
        );

        return pd == null
                ? DEFAULT_FONT_INDEX
                : pd.fontIndex;
    }

    public static void setFontIndex(
            ServerPlayer player,
            int fontIndex
    ) {

        SmartMobsMessages data = get(player);
        PlayerData pd = getOrCreate(data, player.getUUID());

        int clamped = clamp(
                fontIndex,
                0,
                MAX_FONT_INDEX
        );

        if (pd.fontIndex == clamped) {
            return;
        }

        pd.fontIndex = clamped;
        data.setDirty();
    }

    public static int getOpacity(
            ServerPlayer player
    ) {

        PlayerData pd = get(
                get(player),
                player.getUUID()
        );

        return pd == null
                ? DEFAULT_OPACITY
                : pd.opacity;
    }

    public static void setOpacity(
            ServerPlayer player,
            int opacity
    ) {

        SmartMobsMessages data = get(player);
        PlayerData pd = getOrCreate(data, player.getUUID());

        int clamped = clamp(
                opacity,
                0,
                100
        );

        if (pd.opacity == clamped) {
            return;
        }

        pd.opacity = clamped;
        data.setDirty();
    }

    public static void setSettings(
            ServerPlayer player,
            boolean enabled,
            int color,
            int colorIndex,
            int customColor,
            int fontIndex,
            int opacity
    ) {
        setSettings(
                player.level(),
                player.getUUID(),
                enabled, color, colorIndex, customColor,
                fontIndex, opacity
        );
    }

    public static void setSettings(
            ServerLevel level,
            UUID playerId,
            boolean enabled,
            int color,
            int colorIndex,
            int customColor,
            int fontIndex,
            int opacity
    ) {
        SmartMobsMessages data = get(level);
        PlayerData pd = getOrCreate(data, playerId);
        pd.enabled = enabled;
        pd.color = color & 0x00FFFFFF;
        pd.colorIndex = clamp(colorIndex, 0, MAX_COLOR_INDEX);
        pd.customColor = customColor < 0
                ? -1
                : (customColor & 0x00FFFFFF);
        pd.fontIndex = clamp(fontIndex, 0, MAX_FONT_INDEX);
        pd.opacity = clamp(opacity, 0, 100);
        data.setDirty();
    }

    public static final class SettingsView {
        public final boolean enabled;
        public final int color;
        public final int colorIndex;
        public final int customColor;
        public final int fontIndex;
        public final int opacity;

        public SettingsView(
                boolean enabled,
                int color,
                int colorIndex,
                int customColor,
                int fontIndex,
                int opacity
        ) {
            this.enabled = enabled;
            this.color = color;
            this.colorIndex = colorIndex;
            this.customColor = customColor;
            this.fontIndex = fontIndex;
            this.opacity = opacity;
        }
    }

    public static SettingsView getSettings(
            ServerLevel level,
            UUID playerId
    ) {
        SmartMobsMessages data = get(level);
        PlayerData pd = get(data, playerId);
        if (pd == null) {
            return new SettingsView(
                    DEFAULT_ENABLED,
                    DEFAULT_COLOR_RGB,
                    DEFAULT_COLOR_INDEX,
                    DEFAULT_CUSTOM_COLOR,
                    DEFAULT_FONT_INDEX,
                    DEFAULT_OPACITY
            );
        }
        return new SettingsView(
                pd.enabled,
                pd.color,
                pd.colorIndex,
                pd.customColor,
                pd.fontIndex,
                pd.opacity
        );
    }

    private static final class PlayerData {
        boolean enabled;
        int color;
        int colorIndex;
        int customColor;
        int fontIndex;
        int opacity;

        PlayerData() {
            this.enabled = DEFAULT_ENABLED;
            this.color = DEFAULT_COLOR_RGB;
            this.colorIndex = DEFAULT_COLOR_INDEX;
            this.customColor = DEFAULT_CUSTOM_COLOR;
            this.fontIndex = DEFAULT_FONT_INDEX;
            this.opacity = DEFAULT_OPACITY;
        }

        PlayerData(CompoundTag tag) {
            this.enabled = tag.getBooleanOr(KEY_ENABLED, DEFAULT_ENABLED);
            this.color = tag.getIntOr(KEY_COLOR, DEFAULT_COLOR_RGB);
            this.colorIndex = clamp(tag.getIntOr(KEY_COLOR_INDEX, 0), 0, MAX_COLOR_INDEX);
            this.customColor = tag.getIntOr(KEY_CUSTOM_COLOR, DEFAULT_CUSTOM_COLOR);
            this.fontIndex = clamp(tag.getIntOr(KEY_FONT_INDEX, 0), 0, MAX_FONT_INDEX);
            this.opacity = clamp(tag.getIntOr(KEY_OPACITY, 100), 0, 100);
        }

        void save(CompoundTag tag) {
            tag.putBoolean(KEY_ENABLED, enabled);
            tag.putInt(KEY_COLOR, color);
            tag.putInt(KEY_COLOR_INDEX, colorIndex);
            tag.putInt(KEY_CUSTOM_COLOR, customColor);
            tag.putInt(KEY_FONT_INDEX, fontIndex);
            tag.putInt(KEY_OPACITY, opacity);
        }
    }
}
