package com.smartanimals.client;

import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.smartanimals.util.SmartIo;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

public class SmartAnimalsClientConfig {

    private static final Logger LOGGER =
            LogManager.getLogger("SmartAnimals");

    private static final String CONFIG_FILE_NAME =
            "smartanimals-client.properties";

    private static final int COLOR_COUNT = PresetColor.COLORS.length;
    private static final int BACKGROUND_COUNT = BackgroundRenderer.BACKGROUND_NAMES.length;

    private static SmartAnimalsClientConfig instance;

    public static final boolean DEFAULT_MESSAGES_ENABLED = true;
    public static final int DEFAULT_COLOR_INDEX = 0;
    public static final int DEFAULT_CUSTOM_COLOR = -1;
    public static final int DEFAULT_CUSTOM_COLOR2 = -1;
    public static final int DEFAULT_FONT_INDEX = 0;
    public static final int DEFAULT_MESSAGE_OPACITY = 100;
    public static final int DEFAULT_BACKGROUND_INDEX = 0;
    public static final boolean DEFAULT_ALERT_GLYPH_ENABLED = true;
    public static final int DEFAULT_ALERT_GLYPH_SCALE = 1;
    public static final boolean DEFAULT_ALERT_EXCLAM_ENABLED = true;
    public static final boolean DEFAULT_ALERT_QUESTION_ENABLED = true;
    public static final boolean DEFAULT_TIPS_ENABLED = true;
    public static final boolean DEFAULT_INTERESTING_GAME = false;
    public static final boolean DEFAULT_HUD_ENABLED = true;

    public static final int DRAWER_POS_AUTO = -1;
    public static final int DEFAULT_ESCAPE_MOB_PERCENT =
            com.smartanimals.util.EscapeMessageSettings.DEFAULT_MOB_PERCENT;

    private int backgroundIndex = 0;
    private int colorIndex = 0;
    private int fontIndex = 0;
    private int messageOpacity = 100;
    private boolean messagesEnabled = true;
    private int hudTransparency = 100;
    private int customColorValue = -1;

    private int customColor2Value = -1;

    private boolean alertGlyphEnabled = DEFAULT_ALERT_GLYPH_ENABLED;
    private int alertGlyphScale = DEFAULT_ALERT_GLYPH_SCALE;
    private boolean alertExclamEnabled = DEFAULT_ALERT_EXCLAM_ENABLED;
    private boolean alertQuestionEnabled = DEFAULT_ALERT_QUESTION_ENABLED;
    private boolean tipsEnabled = DEFAULT_TIPS_ENABLED;
    private boolean interestingGame = DEFAULT_INTERESTING_GAME;
    private int escapeMobPercent = DEFAULT_ESCAPE_MOB_PERCENT;

    private boolean hudEnabled = DEFAULT_HUD_ENABLED;

    public static final boolean DEFAULT_HISTORY_CLEANUP_ENABLED = false;
    public static final int DEFAULT_HISTORY_CLEANUP_INTERVAL_HOURS = 24;
    public static final int DEFAULT_HISTORY_CLEANUP_COUNT = 100;

    public static final int[] HISTORY_CLEANUP_INTERVALS = {1, 6, 12, 24};
    public static final int[] HISTORY_CLEANUP_COUNTS = {50, 100, 250, 500};

    private boolean historyCleanupEnabled = DEFAULT_HISTORY_CLEANUP_ENABLED;
    private int historyCleanupIntervalHours = DEFAULT_HISTORY_CLEANUP_INTERVAL_HOURS;
    private int historyCleanupCount = DEFAULT_HISTORY_CLEANUP_COUNT;

    private long historyCleanupNextRun = 0L;

    public static final boolean DEFAULT_HISTORY_DETAILED = false;
    private boolean historyDetailedMode = DEFAULT_HISTORY_DETAILED;

    public static final boolean DEFAULT_HISTORY_GUI_V2 = false;
    private boolean historyGuiV2 = DEFAULT_HISTORY_GUI_V2;

    private int drawerX = DRAWER_POS_AUTO;
    private int drawerY = DRAWER_POS_AUTO;

    private boolean loaded = false;

    private SmartAnimalsClientConfig() {
    }

    public static SmartAnimalsClientConfig getInstance() {
        if (instance == null) {
            instance = new SmartAnimalsClientConfig();
            instance.load();
        }
        return instance;
    }

    public int getBackgroundIndex() {
        return backgroundIndex;
    }

    public void setBackgroundIndex(int backgroundIndex) {
        int clamped = Math.max(0, Math.min(BACKGROUND_COUNT - 1, backgroundIndex));
        this.backgroundIndex = clamped;
    }

    public int getColorIndex() {
        return colorIndex;
    }

    public void setColorIndex(int colorIndex) {
        int clamped = Math.max(0, Math.min(COLOR_COUNT - 1, colorIndex));
        this.colorIndex = clamped;
    }

    public int getFontIndex() {
        return fontIndex;
    }

    public void setFontIndex(int fontIndex) {
        this.fontIndex = Math.max(0, fontIndex);
    }

    public int getMessageOpacity() {
        return messageOpacity;
    }

    public void setMessageOpacity(int messageOpacity) {
        int clamped = Math.max(0, Math.min(100, messageOpacity));
        this.messageOpacity = clamped;
        this.hudTransparency = clamped;
    }

    public boolean isMessagesEnabled() {
        return messagesEnabled;
    }

    public void setMessagesEnabled(boolean messagesEnabled) {
        this.messagesEnabled = messagesEnabled;
    }

    public int getCustomColor() {
        return customColorValue;
    }

    public void setCustomColor(int customColorValue) {
        int clamped = customColorValue < 0
                ? -1
                : (customColorValue & 0x00FFFFFF);
        this.customColorValue = clamped;
    }

    public int getCustomColor2() {
        return customColor2Value;
    }

    public void setCustomColor2(int customColor2Value) {
        this.customColor2Value = customColor2Value < 0
                ? -1
                : (customColor2Value & 0x00FFFFFF);
    }

    public int getHudTransparency() {
        return hudTransparency;
    }

    public void setHudTransparency(int hudTransparency) {
        int clamped = Math.max(0, Math.min(100, hudTransparency));
        this.hudTransparency = clamped;
    }

    public boolean isAlertGlyphEnabled() {
        return alertGlyphEnabled;
    }

    public void setAlertGlyphEnabled(boolean alertGlyphEnabled) {
        this.alertGlyphEnabled = alertGlyphEnabled;
    }

    public int getAlertGlyphScale() {
        return alertGlyphScale;
    }

    public void setAlertGlyphScale(int alertGlyphScale) {
        this.alertGlyphScale = Math.max(1, Math.min(2, alertGlyphScale));
    }

    public boolean isAlertExclamEnabled() {
        return alertExclamEnabled;
    }

    public void setAlertExclamEnabled(boolean alertExclamEnabled) {
        this.alertExclamEnabled = alertExclamEnabled;
    }

    public boolean isAlertQuestionEnabled() {
        return alertQuestionEnabled;
    }

    public void setAlertQuestionEnabled(boolean alertQuestionEnabled) {
        this.alertQuestionEnabled = alertQuestionEnabled;
    }

    public boolean isTipsEnabled() {
        return tipsEnabled;
    }

    public void setTipsEnabled(boolean tipsEnabled) {
        this.tipsEnabled = tipsEnabled;
    }

    public boolean isInterestingGame() {
        return interestingGame;
    }

    public void setInterestingGame(boolean interestingGame) {
        this.interestingGame = interestingGame;
    }

    public int getEscapeMobPercent() {
        return escapeMobPercent;
    }

    public void setEscapeMobPercent(int escapeMobPercent) {
        int clamped = Math.max(0, Math.min(100, escapeMobPercent));
        this.escapeMobPercent = clamped;
        com.smartanimals.util.EscapeMessageSettings.setDefaultMobPercent(clamped);
    }

    public int getEscapeSystemPercent() {
        return 100 - escapeMobPercent;
    }

    public boolean isEscapeMobPercentDefault() {
        return escapeMobPercent == DEFAULT_ESCAPE_MOB_PERCENT;
    }

    public boolean isHudEnabled() {
        return hudEnabled;
    }

    public void setHudEnabled(boolean hudEnabled) {
        this.hudEnabled = hudEnabled;
    }

    public boolean isHistoryDetailedMode() {
        return historyDetailedMode;
    }

    public void setHistoryDetailedMode(boolean historyDetailedMode) {
        this.historyDetailedMode = historyDetailedMode;
    }

    public boolean isHistoryGuiV2() {
        return historyGuiV2;
    }

    public void setHistoryGuiV2(boolean historyGuiV2) {
        this.historyGuiV2 = historyGuiV2;
    }

    public void saveGuiVersion() {
        SmartIo.submit(() -> {
            Properties props = new Properties();
            Path path = configPath();
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (Exception e) {

            }
            props.setProperty("history_gui_v2", Boolean.toString(historyGuiV2));
            writePropsAtomic(props);
        });
    }

    public void saveDetailMode() {
        SmartIo.submit(() -> {
            Properties props = new Properties();
            Path path = configPath();
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (Exception e) {

            }
            props.setProperty("history_detailed", Boolean.toString(historyDetailedMode));
            writePropsAtomic(props);
        });
    }

    public int getDrawerX() {
        return drawerX;
    }

    public int getDrawerY() {
        return drawerY;
    }

    public void setDrawerPos(int x, int y) {
        this.drawerX = Math.max(DRAWER_POS_AUTO, x);
        this.drawerY = Math.max(DRAWER_POS_AUTO, y);
        saveDrawerPos();
    }

    public void resetMessageVoiceDefaults() {
        setEscapeMobPercent(DEFAULT_ESCAPE_MOB_PERCENT);
        setAlertExclamEnabled(DEFAULT_ALERT_EXCLAM_ENABLED);
        setAlertQuestionEnabled(DEFAULT_ALERT_QUESTION_ENABLED);
    }

    public int getEffectiveColor() {
        if (customColorValue >= 0) {
            return customColorValue & 0x00FFFFFF;
        }
        int idx = Math.max(0, Math.min(COLOR_COUNT - 1, colorIndex));
        return PresetColor.COLORS[idx];
    }

    public int getSplitRgb1() {
        if (customColorValue >= 0 && customColor2Value >= 0) {
            return customColorValue & 0x00FFFFFF;
        }
        int idx = Math.max(0, Math.min(COLOR_COUNT - 1, colorIndex));
        if (customColorValue >= 0 && PresetColor.PRESET_COLORS[idx].isDouble()) {
            return PresetColor.PRESET_COLORS[idx].getRgb() & 0x00FFFFFF;
        }
        return -1;
    }

    public int getSplitRgb2() {
        if (customColorValue >= 0 && customColor2Value >= 0) {
            return customColor2Value & 0x00FFFFFF;
        }
        int idx = Math.max(0, Math.min(COLOR_COUNT - 1, colorIndex));
        if (customColorValue >= 0 && PresetColor.PRESET_COLORS[idx].isDouble()) {
            return PresetColor.PRESET_COLORS[idx].getRgb2() & 0x00FFFFFF;
        }
        return -1;
    }

    public boolean isLoaded() {
        return loaded;
    }

    public void reloadFromDisk() {
        load();
    }

    public void applyServerSettings(
            boolean enabled,
            int color,
            int colorIndex,
            int customColor,
            int fontIndex,
            int opacity,
            int backgroundIndex
    ) {
        this.messagesEnabled = enabled;
        this.customColorValue = customColor < 0
                ? -1
                : (customColor & 0x00FFFFFF);
        this.colorIndex = Math.max(0, Math.min(COLOR_COUNT - 1, colorIndex));
        this.fontIndex = Math.max(0, fontIndex);
        this.backgroundIndex = Math.max(0, Math.min(BACKGROUND_COUNT - 1, backgroundIndex));
        this.messageOpacity = Math.max(0, Math.min(100, opacity));
        this.hudTransparency = this.messageOpacity;

        loaded = true;

        SmartMobsHud.setHudTransparency(messageOpacity);
    }

    private static Path configPath() {
        return FabricLoader.getInstance()
                .getConfigDir()
                .resolve(CONFIG_FILE_NAME);
    }

    private void load() {
        Properties props = new Properties();
        Path path = configPath();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (Exception e) {
            return;
        }

        setMessagesEnabled(
                parseBool(
                        props.getProperty("messages"),
                        DEFAULT_MESSAGES_ENABLED
                )
        );
        setColorIndex(
                parseInt(
                        props.getProperty("color_index"),
                        DEFAULT_COLOR_INDEX
                )
        );
        setCustomColor(
                parseInt(
                        props.getProperty("custom_color"),
                        DEFAULT_CUSTOM_COLOR
                )
        );
        setCustomColor2(
                parseInt(
                        props.getProperty("custom_color2"),
                        DEFAULT_CUSTOM_COLOR2
                )
        );
        setFontIndex(
                parseInt(
                        props.getProperty("font_index"),
                        DEFAULT_FONT_INDEX
                )
        );
        setBackgroundIndex(
                parseInt(
                        props.getProperty("background_index"),
                        DEFAULT_BACKGROUND_INDEX
                )
        );

        int opacity = parseInt(
                props.getProperty("opacity"),
                DEFAULT_MESSAGE_OPACITY
        );
        setMessageOpacity(opacity);

        setAlertGlyphEnabled(
                parseBool(
                        props.getProperty("alert_glyph"),
                        DEFAULT_ALERT_GLYPH_ENABLED
                )
        );
        setAlertGlyphScale(
                parseInt(
                        props.getProperty("alert_glyph_scale"),
                        DEFAULT_ALERT_GLYPH_SCALE
                )
        );

        setAlertExclamEnabled(
                parseBool(
                        props.getProperty("alert_exclam"),
                        DEFAULT_ALERT_EXCLAM_ENABLED
                )
        );
        setAlertQuestionEnabled(
                parseBool(
                        props.getProperty("alert_question"),
                        DEFAULT_ALERT_QUESTION_ENABLED
                )
        );
        setTipsEnabled(
                parseBool(
                        props.getProperty("tips"),
                        DEFAULT_TIPS_ENABLED
                )
        );
        setInterestingGame(
                parseBool(
                        props.getProperty("interesting_game"),
                        DEFAULT_INTERESTING_GAME
                )
        );
        setEscapeMobPercent(
                parseInt(
                        props.getProperty("escape_mob_percent"),
                        DEFAULT_ESCAPE_MOB_PERCENT
                )
        );

        setHudEnabled(
                parseBool(
                        props.getProperty("hud_enabled"),
                        DEFAULT_HUD_ENABLED
                )
        );
        setHistoryCleanupEnabled(parseBool(
                props.getProperty("history_cleanup"), DEFAULT_HISTORY_CLEANUP_ENABLED));
        setHistoryCleanupIntervalHours(parseInt(
                props.getProperty("history_cleanup_interval"),
                DEFAULT_HISTORY_CLEANUP_INTERVAL_HOURS));
        setHistoryCleanupCount(parseInt(
                props.getProperty("history_cleanup_count"),
                DEFAULT_HISTORY_CLEANUP_COUNT));
        try {
            this.historyCleanupNextRun = Long.parseLong(
                    props.getProperty("history_cleanup_next", "0").trim());
        } catch (Exception e) {
            this.historyCleanupNextRun = 0L;
        }
        this.drawerX = parseInt(
                props.getProperty("drawer_x"),
                DRAWER_POS_AUTO
        );
        this.drawerY = parseInt(
                props.getProperty("drawer_y"),
                DRAWER_POS_AUTO
        );
        setHistoryDetailedMode(parseBool(
                props.getProperty("history_detailed"),
                DEFAULT_HISTORY_DETAILED));
        setHistoryGuiV2(parseBool(
                props.getProperty("history_gui_v2"),
                DEFAULT_HISTORY_GUI_V2));
        SmartMobsHud.setHudTransparency(messageOpacity);
    }

    public void save() {
        Properties props = new Properties();
        props.setProperty("messages", Boolean.toString(messagesEnabled));
        props.setProperty("color_index", Integer.toString(colorIndex));
        props.setProperty("custom_color", Integer.toString(customColorValue));
        props.setProperty("custom_color2", Integer.toString(customColor2Value));
        props.setProperty("font_index", Integer.toString(fontIndex));
        props.setProperty("background_index", Integer.toString(backgroundIndex));
        props.setProperty("opacity", Integer.toString(messageOpacity));
        props.setProperty("transparency", Integer.toString(hudTransparency));
        props.setProperty("alert_glyph", Boolean.toString(alertGlyphEnabled));
        props.setProperty("alert_glyph_scale", Integer.toString(alertGlyphScale));
        props.setProperty("alert_exclam", Boolean.toString(alertExclamEnabled));
        props.setProperty("alert_question", Boolean.toString(alertQuestionEnabled));
        props.setProperty("tips", Boolean.toString(tipsEnabled));
        props.setProperty("interesting_game", Boolean.toString(interestingGame));
        props.setProperty("escape_mob_percent", Integer.toString(escapeMobPercent));
        props.setProperty("hud_enabled", Boolean.toString(hudEnabled));
        props.setProperty("drawer_x", Integer.toString(drawerX));
        props.setProperty("drawer_y", Integer.toString(drawerY));
        props.setProperty("history_detailed", Boolean.toString(historyDetailedMode));
        props.setProperty("history_gui_v2", Boolean.toString(historyGuiV2));
        props.setProperty("history_cleanup", Boolean.toString(historyCleanupEnabled));
        props.setProperty("history_cleanup_interval", Integer.toString(historyCleanupIntervalHours));
        props.setProperty("history_cleanup_count", Integer.toString(historyCleanupCount));
        props.setProperty("history_cleanup_next", Long.toString(historyCleanupNextRun));

        SmartIo.submit(() -> writePropsAtomic(props));
    }

    private void saveDrawerPos() {
        final int x = drawerX;
        final int y = drawerY;
        SmartIo.submit(() -> {
            Properties props = new Properties();
            Path path = configPath();
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (Exception e) {

            }
            props.setProperty("drawer_x", Integer.toString(x));
            props.setProperty("drawer_y", Integer.toString(y));
            writePropsAtomic(props);
        });
    }

    public boolean isHistoryCleanupEnabled() {
        return historyCleanupEnabled;
    }

    public void setHistoryCleanupEnabled(boolean enabled) {
        this.historyCleanupEnabled = enabled;
    }

    public int getHistoryCleanupIntervalHours() {
        return historyCleanupIntervalHours;
    }

    public void setHistoryCleanupIntervalHours(int hours) {
        this.historyCleanupIntervalHours = snapTo(HISTORY_CLEANUP_INTERVALS, hours,
                DEFAULT_HISTORY_CLEANUP_INTERVAL_HOURS);
    }

    public int getHistoryCleanupCount() {
        return historyCleanupCount;
    }

    public void setHistoryCleanupCount(int count) {
        this.historyCleanupCount = snapTo(HISTORY_CLEANUP_COUNTS, count,
                DEFAULT_HISTORY_CLEANUP_COUNT);
    }

    public long getHistoryCleanupNextRun() {
        return historyCleanupNextRun;
    }

    public void setHistoryCleanupNextRun(long nextRun) {
        this.historyCleanupNextRun = nextRun;
    }

    private static int snapTo(int[] allowed, int value, int fallback) {
        for (int v : allowed) {
            if (v == value) {
                return v;
            }
        }
        return fallback;
    }

    public void saveHistoryCleanup() {
        SmartIo.submit(() -> {
            Properties props = new Properties();
            Path path = configPath();
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (Exception e) {

            }
            props.setProperty("history_cleanup", Boolean.toString(historyCleanupEnabled));
            props.setProperty("history_cleanup_interval", Integer.toString(historyCleanupIntervalHours));
            props.setProperty("history_cleanup_count", Integer.toString(historyCleanupCount));
            props.setProperty("history_cleanup_next", Long.toString(historyCleanupNextRun));
            writePropsAtomic(props);
        });
    }

    public void flush() {
        save();
        SmartIo.flush();
    }

    private void writePropsAtomic(Properties props) {
        Path path = configPath();
        Path tmp = path.resolveSibling(CONFIG_FILE_NAME + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            props.store(buffer, "Smart Animals client settings");
            try (FileChannel channel = FileChannel.open(tmp,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING)) {
                channel.write(ByteBuffer.wrap(buffer.toByteArray()));
                channel.force(true);
            }
            try {
                Files.move(tmp, path,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            LOGGER.warn("Could not save Smart Animals client config to {}", path, e);
        }
    }

    private static boolean parseBool(String value, boolean fallback) {
        if (value == null) {
            return fallback;
        }
        String trimmed = value.trim();
        if ("true".equalsIgnoreCase(trimmed)) {
            return true;
        }
        if ("false".equalsIgnoreCase(trimmed)) {
            return false;
        }
        return fallback;
    }

    private static int parseInt(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }
}
