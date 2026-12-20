package com.smartanimals.client;

import com.smartanimals.client.render.MobAlertRenderer;
import com.smartanimals.network.SmartMobsClientNetwork;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class MessageVoicePageScreen extends BaseConfigPageScreen {

    private static final int SLIDER_HEIGHT = 16;
    private static final int LABEL_HEIGHT = 10;
    private static final int ROW_GAP = 8;

    private static final long PREVIEW_LINE_MS = 2000L;
    private static final long PREVIEW_STEP_MS = 1600L;
    private static final long PREVIEW_CYCLE_MS = 3200L;

    private static final long MARKER_NOTICE_CYCLE_MS = 2000L;

    private static final long VOICE_FLUSH_MS = 180L;

    private boolean voiceDirty;
    private long lastVoiceFlush;

    private final float[] glyphPresence = new float[2];

    private SmoothSliderWidget mobSlider;
    private SmoothSliderWidget systemSlider;

    private String voiceTotalFull;
    private String voiceTotalCompact;
    private int voiceTotalMob = -1;
    private int voiceTotalSystem = -1;
    private long voiceTotalEpoch = -1L;
    private ToggleSwitchWidget glyphSwitch;
    private Button sizeButton;
    private Button modeButton;
    private Button resetButton;

    private int glyphLabelX;
    private int glyphLabelY;
    private int glyphLabelRoom;
    private String glyphLabelText = "";
    private long glyphLabelEpoch = -1L;
    private int glyphLabelRoomKey = -1;

    public MessageVoicePageScreen(SmartAnimalsConfigScreen parent) {
        super(parent, Component.translatable("gui.smartanimals.page_voice"));
    }

    private int leftX() {
        return contentLeft();
    }

    private int columnWidth() {
        return compactLayout() ? contentWidth()
                : Math.max(160, Math.min(260, (int) (contentWidth() * 0.36f)));
    }

    private int rightX() {
        return compactLayout() ? contentLeft() : leftX() + columnWidth() + CARD_GAP * 2;
    }

    private int rightWidth() {
        return compactLayout() ? contentWidth() : Math.max(120, contentRight() - rightX());
    }

    private boolean compactLayout() {
        return contentWidth() < 440 || height < 280;
    }

    private int markerBoxTop() {
        return compactLayout() ? contentTop() + 86 : contentTop();
    }

    private int markerBoxHeight() {
        return compactLayout() ? 68 : 16 + (BUTTON_HEIGHT + CONTROL_GAP) * 2 + 4;
    }

    private int previewBoxTop() {
        return markerBoxTop() + markerBoxHeight() + SECTION_GAP;
    }

    private int previewBoxHeight() {
        int room = contentBottom() - previewBoxTop();
        return Math.max(0, Math.min(78, room));
    }

    @Override
    protected int drawerIndex() {
        return 1;
    }

    @Override
    protected void createPageButtons() {
        int x = leftX();
        int w = columnWidth();

        int y = contentTop() + LABEL_HEIGHT;
        mobSlider = addPercentSlider(x, y, w, true);
        y += SLIDER_HEIGHT + ROW_GAP + LABEL_HEIGHT;
        systemSlider = addPercentSlider(x, y, w, false);

        mobSlider.setPartner(systemSlider);
        systemSlider.setPartner(mobSlider);

        int innerW = Math.min(360, rightWidth() - 12);
        int innerX = rightX() + (rightWidth() - innerW) / 2;
        int innerY = markerBoxTop() + 16;
        int colW = (innerW - CONTROL_GAP) / 2;
        int secondX = innerX + colW + CONTROL_GAP;

        this.glyphLabelX = innerX;
        this.glyphLabelY = innerY + (BUTTON_HEIGHT - this.font.lineHeight) / 2;
        this.glyphLabelRoom = colW - ToggleSwitchWidget.WIDTH - 8;

        glyphSwitch = addPageWidget(new ToggleSwitchWidget(
                innerX + colW - ToggleSwitchWidget.WIDTH,
                innerY + (BUTTON_HEIGHT - ToggleSwitchWidget.HEIGHT) / 2,
                Component.translatable("gui.smartanimals.alert_glyph_label"),
                () -> clientConfig.isAlertGlyphEnabled(),
                () -> {
                    playClickSound();
                    clientConfig.setAlertGlyphEnabled(!clientConfig.isAlertGlyphEnabled());
                    commitMarkers();
                }));
        glyphSwitch.setTooltip(Tooltip.create(
                Component.translatable("gui.smartanimals.alert_glyph_tooltip")));
        modeButton = addPageButton(secondX, innerY, colW, BUTTON_HEIGHT,
                getModeMessage(),
                button -> {
                    cycleMarkerMode();
                    commitMarkers();
                });
        modeButton.setTooltip(Tooltip.create(
                Component.translatable("gui.smartanimals.marker_mode_tooltip")));

        int sizeY = innerY + BUTTON_HEIGHT + CONTROL_GAP;
        sizeButton = addPageButton(innerX, sizeY,
                compactLayout() ? innerW : colW, BUTTON_HEIGHT,
                getSizeMessage(),
                button -> {
                    clientConfig.setAlertGlyphScale(clientConfig.getAlertGlyphScale() % 2 + 1);
                    commitMarkers();
                });
        sizeButton.setTooltip(Tooltip.create(
                Component.translatable("gui.smartanimals.alert_glyph_size_tooltip")));

        resetButton = addPageButton(leftX(), footerTop(), SMALL_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.smartanimals.restore_defaults"),
                button -> {
                    playClickSound();
                    clientConfig.resetMessageVoiceDefaults();
                    clientConfig.save();
                    pushVoiceSplit();
                    voiceDirty = false;
                    refreshAll();
                });
    }

    private SmoothSliderWidget addPercentSlider(int x, int y, int w, boolean mobSide) {
        double normalized = mobSide
                ? clientConfig.getEscapeMobPercent() / 100.0
                : clientConfig.getEscapeSystemPercent() / 100.0;

        return addPageWidget(new SmoothSliderWidget(x, y, w, SLIDER_HEIGHT,
                normalized,
                value -> mirrorSplit(mobSide, value),
                (percent, room) -> Component.literal(percent + "%")));
    }

    private void mirrorSplit(boolean mobSide, double fraction) {
        int percent = (int) Math.round(fraction * 100.0);
        int other = 100 - percent;

        if (mobSide) {
            clientConfig.setEscapeMobPercent(percent);
            systemSlider.setValueQuietly(other / 100.0);
        } else {
            clientConfig.setEscapeMobPercent(other);
            mobSlider.setValueQuietly(other / 100.0);
        }

        voiceDirty = true;
        if (!isDraggingSplit()) {
            flushVoice();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastVoiceFlush >= VOICE_FLUSH_MS) {
            flushVoice();
        }
    }

    private boolean isDraggingSplit() {
        return (mobSlider != null && mobSlider.isDragging())
                || (systemSlider != null && systemSlider.isDragging());
    }

    private void flushVoice() {
        if (!voiceDirty) {
            return;
        }
        voiceDirty = false;
        lastVoiceFlush = System.currentTimeMillis();
        clientConfig.save();
        pushVoiceSplit();
    }

    private void pushVoiceSplit() {
        if (minecraft.player != null) {
            SmartMobsClientNetwork.sendVoiceSplit(clientConfig.getEscapeMobPercent());
        }
    }

    private void commitMarkers() {
        clientConfig.save();
        refreshMarkers();
    }

    private void cycleMarkerMode() {
        boolean exclam = clientConfig.isAlertExclamEnabled();
        boolean question = clientConfig.isAlertQuestionEnabled();

        if (exclam && question) {
            clientConfig.setAlertExclamEnabled(true);
            clientConfig.setAlertQuestionEnabled(false);
        } else if (exclam) {
            clientConfig.setAlertExclamEnabled(false);
            clientConfig.setAlertQuestionEnabled(true);
        } else if (question) {
            clientConfig.setAlertExclamEnabled(false);
            clientConfig.setAlertQuestionEnabled(false);
        } else {
            clientConfig.setAlertExclamEnabled(true);
            clientConfig.setAlertQuestionEnabled(true);
        }
    }

    private void refreshAll() {
        mobSlider.setValueQuietly(clientConfig.getEscapeMobPercent() / 100.0);
        systemSlider.setValueQuietly(clientConfig.getEscapeSystemPercent() / 100.0);
        refreshMarkers();
    }

    private void refreshMarkers() {
        sizeButton.setMessage(getSizeMessage());
        modeButton.setMessage(getModeMessage());
    }

    private Component getSizeMessage() {
        return Component.translatable("gui.smartanimals.alert_glyph_size",
                clientConfig.getAlertGlyphScale());
    }

    private Component getModeMessage() {
        boolean exclam = clientConfig.isAlertExclamEnabled();
        boolean question = clientConfig.isAlertQuestionEnabled();
        String key;
        if (exclam && question) {
            key = "gui.smartanimals.marker_mode_both";
        } else if (exclam) {
            key = "gui.smartanimals.marker_mode_exclam";
        } else if (question) {
            key = "gui.smartanimals.marker_mode_question";
        } else {
            key = "gui.smartanimals.marker_mode_none";
        }
        return Component.translatable(key);
    }

    @Override
    protected void renderPageContent(
            GuiGraphicsExtractor graphics,
            float alpha,
            float animationProgress,
            int mouseX, int mouseY,
            float partialTick
    ) {
        int alpha255 = (int) (alpha * 255);
        Font font = this.font;

        if (!isDraggingSplit()) {
            flushVoice();
        }

        int x = leftX();

        mobSlider.setPageAlpha(alpha);
        systemSlider.setPageAlpha(alpha);

        graphics.text(font, GuiTextCache.localized("gui.smartanimals.voice_mob"),
                x, contentTop(), (alpha255 << 24) | 0xCCCCCC, false);
        graphics.text(font, GuiTextCache.localized("gui.smartanimals.voice_system"),
                x, contentTop() + SLIDER_HEIGHT + ROW_GAP + LABEL_HEIGHT,
                (alpha255 << 24) | 0xCCCCCC, false);

        int totalY = contentTop() + (SLIDER_HEIGHT + ROW_GAP + LABEL_HEIGHT) * 2 + 2;
        int maxTotalWidth = columnWidth();
        String voiceTotal = voiceTotalLabel(maxTotalWidth);
        graphics.text(font, voiceTotal, x, totalY, (alpha255 << 24) | 0x86B4FF, false);

        if (!compactLayout()) {
            String appliesLive = GuiTextCache.localized("gui.smartanimals.voice_applies_live");
            if (GuiTextCache.width(font, appliesLive) <= columnWidth()) {
                graphics.text(font, appliesLive,
                        x, contentTop() + (SLIDER_HEIGHT + ROW_GAP + LABEL_HEIGHT) * 2 + 14,
                        (alpha255 << 24) | 0x888888, false);
            }
        }
        if (compactLayout()) {
            renderMarkerBox(graphics, alpha, alpha255);
            return;
        }

        renderMarkerBox(graphics, alpha, alpha255);
        renderPreviewBox(graphics, alpha, alpha255);
    }

    private String voiceTotalLabel(int maxWidth) {
        int mob = clientConfig.getEscapeMobPercent();
        int system = clientConfig.getEscapeSystemPercent();
        long epoch = GuiCacheCore.get().epoch();
        if (mob != voiceTotalMob || system != voiceTotalSystem
                || epoch != voiceTotalEpoch) {
            voiceTotalMob = mob;
            voiceTotalSystem = system;
            voiceTotalEpoch = epoch;
            voiceTotalFull = Component.translatable("gui.smartanimals.voice_total",
                    mob, system).getString();
            voiceTotalCompact = Component.translatable("gui.smartanimals.voice_total_compact",
                    mob, system).getString();
        }
        return GuiTextCache.width(this.font, voiceTotalFull) <= maxWidth
                ? voiceTotalFull : voiceTotalCompact;
    }

    private void renderMarkerBox(GuiGraphicsExtractor graphics, float alpha, int alpha255) {
        int boxW = rightWidth();
        if (boxW > 0) {
            renderSectionBox(graphics, rightX(), markerBoxTop(), boxW, markerBoxHeight(),
                    GuiTextCache.localized("gui.smartanimals.marker_title"), alpha);
        }

        glyphSwitch.setPageAlpha(alpha);
        long glyphEpoch = GuiCacheCore.get().epoch();
        if (glyphLabelEpoch != glyphEpoch || glyphLabelRoomKey != glyphLabelRoom) {
            glyphLabelEpoch = glyphEpoch;
            glyphLabelRoomKey = glyphLabelRoom;
            glyphLabelText = fitText(glyphSwitch.getMessage().getString(), glyphLabelRoom);
        }
        graphics.text(this.font, glyphLabelText,
                glyphLabelX, glyphLabelY, (alpha255 << 24) | 0xE4E8EF, false);
    }

    private void renderPreviewBox(GuiGraphicsExtractor graphics, float alpha, int alpha255) {
        if (compactLayout()) {
            return;
        }
        int boxTop = previewBoxTop();
        int boxH = previewBoxHeight();
        int boxW = rightWidth();
        if (boxW <= 0 || boxH < 40) {
            return;
        }

        renderSectionBox(graphics, rightX(), boxTop, boxW, boxH,
                GuiTextCache.localized("gui.smartanimals.voice_preview_title"), alpha);

        int cell = Math.max(1, Math.min(2, clientConfig.getAlertGlyphScale()));
        int markSize = 5 * cell;
        int markH = 7 * cell;

        int markY = boxTop + 18;
        int qMarkX = rightX() + 12;
        int eMarkX = rightX() + boxW - 12 - markSize;

        long now = System.currentTimeMillis();
        boolean master = clientConfig.isAlertGlyphEnabled();

        float follow = Math.min(1.0f, pageDeltaTime * 9.0f);
        boolean questionOn = master && clientConfig.isAlertQuestionEnabled();
        boolean exclamOn = master && clientConfig.isAlertExclamEnabled();
        glyphPresence[0] += ((questionOn ? 1.0f : 0.0f) - glyphPresence[0]) * follow;
        glyphPresence[1] += ((exclamOn ? 1.0f : 0.0f) - glyphPresence[1]) * follow;

        long noticeAge = now % MARKER_NOTICE_CYCLE_MS;

        drawMark(graphics, 0, qMarkX, markY, cell, alpha,
                glyphPresence[0], noticeAge);
        drawMark(graphics, 1, eMarkX, markY, cell, alpha,
                glyphPresence[1], noticeAge);

        int labelY = markY + markH + 4;
        int labelColor = (alpha255 << 24) | 0xAAAAAA;

        graphics.text(this.font, "?", qMarkX + markSize / 2 - GuiTextCache.width(this.font, "?") / 2,
                labelY, labelColor, false);
        graphics.text(this.font, "!", eMarkX + markSize / 2 - GuiTextCache.width(this.font, "!") / 2,
                labelY, labelColor, false);

        int textX = rightX() + 12;
        int textW = boxW - 24;
        int lineY = labelY + this.font.lineHeight + 4;

        if (textW < 30) {
            return;
        }

        long phase = now % PREVIEW_CYCLE_MS;
        drawPreviewLine(graphics, alpha, textX, lineY, textW,
                phase, 0L, "gui.smartanimals.voice_preview_mob");
        drawPreviewLine(graphics, alpha, textX, lineY + 12, textW,
                phase, PREVIEW_STEP_MS, "gui.smartanimals.voice_preview_system");
    }

    private void drawMark(GuiGraphicsExtractor graphics, int glyph, int ox, int oy,
                          int cell, float alpha, float on, long noticeAge) {
        float dim = alpha * 0.18F * (1.0F - on);
        if (dim > 0.004F) {
            MobAlertRenderer.drawStill(graphics, glyph, ox, oy, cell, dim);
        }
        if (on > 0.004F) {
            MobAlertRenderer.drawNotice(graphics, glyph, ox, oy, cell, noticeAge, alpha * on);

            float rest = 0.66F
                    * clamp01((noticeAge - MobAlertRenderer.DISPLAY_MS) / 220.0F)
                    * (1.0F - clamp01(noticeAge / (float) MobAlertRenderer.FADE_IN_MS));
            if (rest > 0.004F) {
                MobAlertRenderer.drawStill(graphics, glyph, ox, oy, cell, alpha * on * rest);
            }
        }
    }

    private static GuiCache<String> previewFit;

    private static GuiCache<String> previewFit() {
        GuiCache<String> c = previewFit;
        if (c == null || !c.isActive()) {
            previewFit = c = GuiCacheCore.get().tryCache("gui.voice.previewfit", String.class, 256, true);
        }
        return c;
    }

    private void drawPreviewLine(GuiGraphicsExtractor graphics, float alpha,
                                 int x, int y, int w, long phase, long startMs, String key) {
        long t = phase - startMs;
        if (t < 0L || t > PREVIEW_LINE_MS) {
            return;
        }
        long remaining = PREVIEW_LINE_MS - t;
        float in = smoothstep(Math.min(1.0F, t / 280.0F));
        float out = smoothstep(Math.min(1.0F, remaining / 420.0F));
        float lineAlpha = Math.min(in, out);
        if (lineAlpha <= 0.01F) {
            return;
        }

        int color = ((int) (lineAlpha * alpha * 255) << 24) | 0xCCCCCC;
        String text = GuiTextCache.localized(key);

        if (GuiTextCache.width(this.font, text) > w) {

            String cacheKey = w + "\u0000" + key;
            GuiCache<String> cache = previewFit();
            String fitted = cache == null ? null : cache.get(cacheKey);
            if (fitted == null) {
                fitted = fitWholeWords(text, w);
                if (cache != null) {
                    cache.put(cacheKey, fitted);
                }
            }
            graphics.text(this.font, fitted, x, y, color, false);
            return;
        }
        graphics.text(this.font, text, x, y, color, false);
    }

    private String fitWholeWords(String text, int width) {
        String fitted = text;
        int space = text.lastIndexOf(' ');
        while (space > 0 && this.font.width(fitted) > width) {
            fitted = text.substring(0, space);
            space = fitted.lastIndexOf(' ');
        }
        return this.font.width(fitted) > width
                ? GuiTextCache.fit(this.font, fitted, width)
                : fitted;
    }

    private static float smoothstep(float value) {
        return value * value * (3.0F - 2.0F * value);
    }
}
