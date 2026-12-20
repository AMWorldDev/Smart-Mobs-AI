package com.smartanimals.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.sdl.SDLMouse.SDL_BUTTON_LEFT;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class ColorPageScreen extends BaseConfigPageScreen {

    private static final int COLUMN_GAP = 12;
    private static final int PALETTE_MIN_W = 100;
    private static final int PALETTE_MAX_W = 168;

    private static final int SWATCH_SPACING = 5;
    private static final int SWATCH_MIN = 12;
    private static final int SWATCH_MAX = 20;
    private static final int MIN_COLS = 3;
    private static final int MAX_COLS = 6;

    private static final int GRADIENT_SAMPLES = 256;

    private static final int SLIDER_PITCH_MAX = 32;

    private static final int SECTION_HEADER_H = 13;
    private static final int SECTION_DIVIDER_H = 10;
    private static final String[] PALETTE_GROUPS = {
            "Reds", "Oranges", "Yellows", "Greens", "Cyans", "Blues",
            "Purples", "Pinks", "Dark", "Special", "Doubles"
    };

    private static final String[] SECTION_NAMES = new String[PALETTE_GROUPS.length];
    private static final long[] SECTION_NAME_EPOCHS = new long[PALETTE_GROUPS.length];

    private static final long SELECT_FLASH_MS = 320L;
    private static final long SELECT_PULSE_MS = 900L;

    private static final long SELECT_PULSE_DECAY_MS = 2200L;

    private static final String[] HSV_LABELS = {
            "gui.smartanimals.hue_slider",
            "gui.smartanimals.saturation_slider",
            "gui.smartanimals.brightness_slider"
    };

    private float hsvHue = 0f;
    private float hsvSat = 0.5f;
    private float hsvVal = 1.0f;

    private final int[] cachedHue = new int[GRADIENT_SAMPLES];
    private final int[] cachedSat = new int[GRADIENT_SAMPLES];
    private final int[] cachedBri = new int[GRADIENT_SAMPLES];
    private boolean gradientsDirty = true;
    private boolean hueTableBuilt;

    private SmoothSliderWidget hueSlider;
    private SmoothSliderWidget satSlider;
    private SmoothSliderWidget briSlider;

    private static final class SwatchPos {
        final int colorIndex;
        final int x;
        final int y;
        SwatchPos(int ci, int x, int y) { this.colorIndex = ci; this.x = x; this.y = y; }
    }
    private final List<SwatchPos> swatchPositions = new ArrayList<>();
    private final List<List<Integer>> groupedPresets = new ArrayList<>();

    private UiSpring[] swatchHover = new UiSpring[0];
    private UiSpring[] swatchSelect = new UiSpring[0];

    private int hoveredPreset = -1;

    private int doubleSelection = -1;

    private boolean mixDouble;

    private int activeHalf;

    private float hueB = 0.5f;
    private float satB = 0.5f;
    private float valB = 1.0f;

    private final UiSpring halfSwitch = new UiSpring(0.0f);

    private final UiSpring mixGrow = new UiSpring(0.0f);

    private int flashedIndex = -1;
    private long selectFlashAt;
    private long setFlashAt;

    private int mainX, mainY, mainW, mainH;
    private int paletteX, paletteY, paletteW, paletteH;
    private int switcherX, switcherY, switcherW, switcherH;
    private int previewX, previewY, previewSize;
    private int sliderX, sliderW, sliderTop, sliderPitch, sliderHeight;

    private int toggleX, toggleY, toggleW, toggleH, toggleSegW;

    private int gridLeft, gridViewTop, gridViewBottom, gridW;
    private int swatchSize, cols, rowH;
    private final int[] sectionHeaderY = new int[PALETTE_GROUPS.length];
    private final int[] sectionGridTop = new int[PALETTE_GROUPS.length];
    private int sectionDividerY;
    private int gridContentBottom;
    private float gridScroll;
    private float gridScrollTarget;
    private int gridMaxScroll;

    private int hexRgb = -1;
    private String hexText = "";

    public ColorPageScreen(SmartAnimalsConfigScreen parent) {
        super(parent, Component.translatable("gui.smartanimals.page_color"));
    }

    @Override
    protected int drawerIndex() {
        return 2;
    }

    @Override
    protected void init() {

        int c1 = parent.customColorValue;
        int c2 = parent.customColorValue2;
        if (c1 >= 0 && c2 >= 0) {
            mixDouble = true;
            activeHalf = 0;
            doubleSelection = -1;
            applyHsv(c1);
            applyHsvB(c2);
        } else {
            mixDouble = false;
            activeHalf = 0;
            doubleSelection = parent.activeDoubleIndex();
            initHsvFromCurrentColor();
            if (doubleSelection >= 0) {
                PresetColor preset = PresetColor.PRESET_COLORS[doubleSelection];
                mixDouble = true;
                applyHsv(preset.getRgb());
                applyHsvB(preset.getRgb2());
            }
        }
        layout();
        super.init();

        halfSwitch.snap(activeHalf);
        mixGrow.snap(mixDouble ? 1.0f : 0.0f);
        syncSlidersToHsv();
    }

    private void layout() {
        int top = contentTop();
        int height = Math.max(40, contentBottom() - top);

        paletteW = Math.max(PALETTE_MIN_W,
                Math.min(PALETTE_MAX_W, Math.round(contentWidth() * 0.36f)));
        paletteX = contentRight() - paletteW;
        paletteY = top;
        paletteH = height;

        mainX = contentLeft();
        mainY = top;
        mainW = Math.max(90, paletteX - COLUMN_GAP - mainX);
        mainH = height;

        int innerTop = mainY + 18;
        int innerBottom = mainY + mainH - 8;

        int available = Math.max(30, innerBottom - innerTop);
        int previewCap = Math.min(48, Math.max(18, mainW - 64));

        previewSize = Math.min(previewCap,
                Math.max(18, available - 3 * SLIDER_PITCH_MAX - 10));
        previewX = mainX + 8;
        previewY = innerTop;
        switcherX = previewX + previewSize + 10;
        switcherY = previewY + Math.max(0, (previewSize - 29) / 2);
        switcherW = 38;
        switcherH = 12;

        int sliderTopBase = previewY + previewSize + 10;
        int sliderRoom = Math.max(3 * 18, innerBottom - sliderTopBase);
        sliderPitch = Math.max(19, Math.min(SLIDER_PITCH_MAX, sliderRoom / 3));
        int extra = Math.max(0, sliderRoom - sliderPitch * 3);
        sliderTop = sliderTopBase + extra / 2;
        sliderHeight = Math.max(14, Math.min(BUTTON_HEIGHT - 4, sliderPitch - 4));

        sliderX = mainX + 8;
        sliderW = Math.max(40, mainW - 16);

        toggleSegW = 18;
        toggleH = 12;
        toggleW = toggleSegW * 2 + 1;
        toggleX = mainX + mainW - toggleW - 7;
        toggleY = mainY + 4;

        gridViewTop = paletteY + 18;
        gridViewBottom = paletteY + paletteH - 6;
        int availX = paletteX + 6;
        int availW = Math.max(24, paletteW - 14);
        cols = Math.max(MIN_COLS, Math.min(MAX_COLS, Math.round(availW / 22.0f)));
        swatchSize = Math.max(SWATCH_MIN,
                Math.min(SWATCH_MAX, (availW - (cols - 1) * SWATCH_SPACING) / cols));
        gridW = cols * swatchSize + (cols - 1) * SWATCH_SPACING;
        gridLeft = availX + Math.max(0, (availW - gridW) / 2);
        rowH = swatchSize + SWATCH_SPACING;

        groupedPresets.clear();
        for (int i = 0; i < PALETTE_GROUPS.length; i++) {
            groupedPresets.add(new ArrayList<>());
        }
        for (int i = 0; i < PresetColor.PRESET_COLORS.length; i++) {
            int group = paletteGroupIndex(PresetColor.PRESET_COLORS[i]);
            groupedPresets.get(group).add(i);
        }

        int contentY = gridViewTop + 2;
        sectionDividerY = -1;
        int activeSections = PALETTE_GROUPS.length;
        for (int s = 0; s < activeSections; s++) {
            List<Integer> presets = presetsOf(s);
            if (presets.isEmpty()) {
                sectionHeaderY[s] = -1;
                sectionGridTop[s] = -1;
                continue;
            }
            sectionHeaderY[s] = contentY;
            contentY += SECTION_HEADER_H;
            sectionGridTop[s] = contentY;
            int rows = (presets.size() + cols - 1) / cols;
            contentY += rows * rowH;
            if (s == activeSections - 2) {
                sectionDividerY = contentY + 3;
                contentY += SECTION_DIVIDER_H;
            }
        }
        gridContentBottom = contentY;

        int viewport = Math.max(1, gridViewBottom - gridViewTop);
        gridMaxScroll = Math.max(0, gridContentBottom - gridViewBottom + 2);
        gridScrollTarget = Math.max(0f, Math.min(gridMaxScroll, gridScrollTarget));
        gridScroll = Math.max(0f, Math.min(gridMaxScroll, gridScroll));

        swatchPositions.clear();
        for (int s = 0; s < activeSections; s++) {
            List<Integer> presets = presetsOf(s);
            for (int j = 0; j < presets.size(); j++) {
                int row = j / cols;
                int col = j % cols;
                swatchPositions.add(new SwatchPos(presets.get(j),
                        gridLeft + col * (swatchSize + SWATCH_SPACING),
                        sectionGridTop[s] + row * rowH));
            }
        }
        swatchHover = resized(swatchHover, PresetColor.PRESET_COLORS.length);
        swatchSelect = resized(swatchSelect, PresetColor.PRESET_COLORS.length);
    }

    private List<Integer> presetsOf(int section) {
        return groupedPresets.get(section);
    }

    private static int paletteGroupIndex(PresetColor preset) {
        String group = preset.isDouble() ? "Doubles"
                : preset.getGroup().equals("Doubles") ? "Special" : preset.getGroup();
        for (int i = 0; i < PALETTE_GROUPS.length; i++) {
            if (PALETTE_GROUPS[i].equals(group)) {
                return i;
            }
        }
        throw new IllegalStateException("Unknown preset color group: " + group);
    }

    private static UiSpring[] resized(UiSpring[] values, int length) {
        if (values.length == length) {
            return values;
        }
        UiSpring[] next = new UiSpring[length];
        System.arraycopy(values, 0, next, 0, Math.min(values.length, length));
        for (int i = 0; i < length; i++) {
            if (next[i] == null) {
                next[i] = new UiSpring(0f);
            }
        }
        return next;
    }

    @Override
    protected void createPageButtons() {
        hueSlider = addPageWidget(new SmoothSliderWidget(
                sliderX, sliderTop, sliderW, sliderHeight, hsvHue,
                value -> {
                    setActiveHue((float) value);
                    onCustomSliderChanged();
                },
                (percent, room) -> Component.translatable(
                        HSV_LABELS[0], Math.round(percent * 3.6f) + "\u00B0")));
        hueSlider.setTrackGradient(col -> cachedHue[clampSample(col)]);
        hueSlider.setBubbleFormatter((percent, room) ->
                Component.literal(Math.round(percent * 3.6f) + "\u00B0"));

        satSlider = addPageWidget(new SmoothSliderWidget(
                sliderX, sliderTop + sliderPitch, sliderW, sliderHeight, hsvSat,
                value -> {
                    setActiveSat((float) value);
                    onCustomSliderChanged();
                },
                (percent, room) -> Component.translatable(
                        HSV_LABELS[1], percent + "%")));
        satSlider.setTrackGradient(col -> cachedSat[clampSample(col)]);
        satSlider.setBubbleFormatter((percent, room) ->
                Component.literal(percent + "%"));

        briSlider = addPageWidget(new SmoothSliderWidget(
                sliderX, sliderTop + sliderPitch * 2, sliderW, sliderHeight, hsvVal,
                value -> {
                    setActiveVal((float) value);
                    onCustomSliderChanged();
                },
                (percent, room) -> Component.translatable(
                        HSV_LABELS[2], percent + "%")));
        briSlider.setTrackGradient(col -> cachedBri[clampSample(col)]);
        briSlider.setBubbleFormatter((percent, room) ->
                Component.literal(percent + "%"));

        hueSlider.active = true;
        satSlider.active = true;
        briSlider.active = true;

        addFooterButton(contentRight(), MEDIUM_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.smartanimals.set_color"),
                button -> {
                    commitColor();
                    playClickSound();
                });
    }

    private static int clampSample(int col) {
        return Math.max(0, Math.min(GRADIENT_SAMPLES - 1, col));
    }

    private void initHsvFromCurrentColor() {
        applyHsv(parent.getEffectiveColor());
    }

    private int hsvToRgb() {
        return Color.HSBtoRGB(hsvHue, hsvSat, hsvVal) & 0x00FFFFFF;
    }

    private int hsvToRgbB() {
        return Color.HSBtoRGB(hueB, satB, valB) & 0x00FFFFFF;
    }

    private void applyHsv(int rgb) {
        float[] hsv = toHsv(rgb);
        hsvHue = hsv[0];
        hsvSat = hsv[1];
        hsvVal = hsv[2];
        gradientsDirty = true;
        syncSlidersToHsv();
    }

    private void applyHsvB(int rgb) {
        float[] hsv = toHsv(rgb);
        hueB = hsv[0];
        satB = hsv[1];
        valB = hsv[2];
    }

    private static float[] toHsv(int rgb) {
        return Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
    }

    private void setActiveHue(float v) {
        if (activeHalf == 0) {
            hsvHue = v;
        } else {
            hueB = v;
        }
    }

    private void setActiveSat(float v) {
        if (activeHalf == 0) {
            hsvSat = v;
        } else {
            satB = v;
        }
    }

    private void setActiveVal(float v) {
        if (activeHalf == 0) {
            hsvVal = v;
        } else {
            valB = v;
        }
    }

    private void syncSlidersToHsv() {
        if (hueSlider == null || satSlider == null || briSlider == null) {
            return;
        }
        hueSlider.setValueQuietly(activeHalf == 0 ? hsvHue : hueB);
        satSlider.setValueQuietly(activeHalf == 0 ? hsvSat : satB);
        briSlider.setValueQuietly(activeHalf == 0 ? hsvVal : valB);
    }

    private void onCustomSliderChanged() {
        gradientsDirty = true;

        doubleSelection = -1;
        parent.currentColorIndex = 0;
        stageCustomMix();
    }

    private void stageCustomMix() {
        if (mixDouble) {
            parent.customColorValue = hsvToRgb();
            parent.customColorValue2 = hsvToRgbB();
        } else {
            parent.customColorValue = hsvToRgb();
            parent.customColorValue2 = -1;
        }
        parent.markDirty();
    }

    private void toggleMix(boolean toDouble) {
        if (toDouble == mixDouble) {
            return;
        }
        if (toDouble) {
            mixDouble = true;
            activeHalf = 1;
        } else {
            mixDouble = false;
            activeHalf = 0;
        }
        doubleSelection = -1;
        parent.currentColorIndex = 0;
        gradientsDirty = true;
        syncSlidersToHsv();
        stageCustomMix();
        playClickSound();
    }

    private boolean handleMixClick(int mx, int my) {
        if (mx >= toggleX && mx < toggleX + toggleW
                && my >= toggleY && my <= toggleY + toggleH) {
            toggleMix(mx >= toggleX + toggleSegW + 1);
            return true;
        }
        boolean overHalfSwitcher = switcherW > 0 && mx >= switcherX && mx < switcherX + switcherW
                && my >= switcherY && my < switcherY + switcherH;
        if (mixDouble && (overHalfSwitcher || isInsideRounded(mx, my, previewX - 1, previewY - 1,
                previewSize + 2, previewSize + 2, 4))) {
            int half = overHalfSwitcher ? (mx < switcherX + switcherW / 2 ? 0 : 1)
                    : (mx < previewX + previewSize / 2 ? 0 : 1);
            if (half != activeHalf) {
                activeHalf = half;
                gradientsDirty = true;
                syncSlidersToHsv();
                playClickSound();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isMouseOver) {
        if (super.mouseClicked(event, isMouseOver)) {
            return true;
        }
        if (event.button() != SDL_BUTTON_LEFT) {
            return false;
        }
        if (handleMixClick((int) event.x(), (int) event.y())) {
            return true;
        }
        return handlePaletteClick((int) event.x(), (int) event.y());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        boolean overPalette = mouseX >= paletteX && mouseX <= paletteX + paletteW
                && mouseY >= paletteY && mouseY <= paletteY + paletteH;
        if (!overPalette || gridMaxScroll <= 0) {
            return false;
        }

        gridScrollTarget = (float) Math.max(0.0,
                Math.min(gridMaxScroll, gridScrollTarget - verticalAmount * rowH));
        return true;
    }

    private boolean handlePaletteClick(int mx, int my) {
        if (mx < paletteX || mx > paletteX + paletteW
                || my < gridViewTop || my > gridViewBottom) {
            return false;
        }
        for (SwatchPos sp : swatchPositions) {
            int sy = (int) (sp.y - gridScroll);
            if (sy + swatchSize <= gridViewTop || sy >= gridViewBottom) {
                continue;
            }
            if (isInsideRounded(mx, my, sp.x, sy, swatchSize, swatchSize, 3)) {
                selectPreset(sp.colorIndex);
                playClickSound();
                return true;
            }
        }
        return false;
    }

    private void selectPreset(int index) {
        PresetColor preset = PresetColor.PRESET_COLORS[index];
        if (mixDouble && !preset.isDouble()) {
            if (activeHalf == 0) {
                applyHsv(preset.getRgb());
            } else {
                applyHsvB(preset.getRgb());
            }
            onCustomSliderChanged();
            syncSlidersToHsv();
            return;
        }
        mixDouble = preset.isDouble();
        activeHalf = 0;
        doubleSelection = mixDouble ? index : -1;
        applyHsv(preset.getRgb());
        if (mixDouble) {
            applyHsvB(preset.getRgb2());
        }
        parent.currentColorIndex = index;
        parent.customColorValue = mixDouble ? blendRgb(preset.getRgb(), preset.getRgb2(), 0.5f) : -1;
        parent.customColorValue2 = -1;
        parent.markDirty();
    }

    private void commitColor() {
        if (doubleSelection < 0 && parent.customColorValue >= 0) {
            parent.customColorValue = hsvToRgb();
            parent.customColorValue2 = mixDouble ? hsvToRgbB() : -1;
        }
        parent.markDirty();
        parent.saveSettings();
        parent.applySettings();
        setFlashAt = System.currentTimeMillis();
    }

    @Override
    protected void renderPageContent(
            GuiGraphicsExtractor graphics,
            float alpha,
            float animationProgress,
            int mouseX, int mouseY,
            float partialTick
    ) {
        rebuildGradients();
        if (hueSlider != null) {
            hueSlider.setPageAlpha(alpha);
            satSlider.setPageAlpha(alpha);
            briSlider.setPageAlpha(alpha);
        }

        gridScroll += (gridScrollTarget - gridScroll)
                * Math.min(1f, pageDeltaTime * 12f);
        if (Math.abs(gridScrollTarget - gridScroll) < 0.05f) {
            gridScroll = gridScrollTarget;
        }

        easeSwatches(mouseX, mouseY);

        renderCustomPanel(graphics, alpha);
        renderPalette(graphics, alpha, animationProgress);
    }

    private void easeSwatches(int mx, int my) {
        long now = System.currentTimeMillis();
        int selected = doubleSelection >= 0 ? doubleSelection
                : (parent.customColorValue < 0 ? parent.currentColorIndex : -1);
        if (selected != flashedIndex) {

            if (selected >= 0 && animationProgress >= 1.0f) {
                selectFlashAt = now;
            }
            flashedIndex = selected;
        }

        int hovered = -1;
        for (SwatchPos sp : swatchPositions) {
            int sy = (int) (sp.y - gridScroll);
            boolean visible = sy + swatchSize > gridViewTop && sy < gridViewBottom;
            boolean hot = visible && isInsideRounded(mx, my, sp.x, sy,
                    swatchSize, swatchSize, 3);
            if (hot) {
                hovered = sp.colorIndex;
            }
            swatchHover[sp.colorIndex].step(hot ? 1f : 0f, pageDeltaTime, 34f, 0.62f);
            swatchSelect[sp.colorIndex].step(selected == sp.colorIndex ? 1f : 0f,
                    pageDeltaTime, 30f, 0.70f);
        }
        hoveredPreset = hovered;
    }

    private void renderCustomPanel(GuiGraphicsExtractor graphics, float alpha) {
        renderSectionBox(graphics, mainX, mainY, mainW, mainH,
                fitText(GuiTextCache.localized("gui.smartanimals.color_custom"),
                        mainW - toggleW - 22), alpha);

        mixGrow.step(mixDouble ? 1f : 0f, pageDeltaTime, 22f, 0.66f);
        halfSwitch.step(activeHalf, pageDeltaTime, 30f, 0.70f);

        int alpha255 = (int) (alpha * 255f);
        PresetColor splitPreset = doubleSelection >= 0
                ? PresetColor.PRESET_COLORS[doubleSelection] : null;
        int rgbA = hsvToRgb();
        int rgbB = hsvToRgbB();
        float open = clamp01(mixGrow.value);
        int rgb = activeHalf == 0 ? rgbA : rgbB;
        SmoothShapes.dropShadow(graphics, previewX, previewY, previewSize, previewSize,
                3, 2, 0x000000, (int) (alpha * 70f));
        if (splitPreset != null) {
            int rgbL = splitPreset.getRgb();
            int rgbR = splitPreset.getRgb2();
            SmoothShapes.gradientStrip(graphics, previewX, previewY, previewSize, previewSize,
                    3, true, true,
                    col -> (alpha255 << 24) | (col < previewSize / 2 ? rgbL : rgbR));
        } else if (open > 0.004f) {
            int shownB = blendRgb(rgbA, rgbB, open);
            SmoothShapes.gradientStrip(graphics, previewX, previewY, previewSize, previewSize,
                    3, true, true,
                    col -> (alpha255 << 24) | (col < previewSize / 2 ? rgbA : shownB));
        } else {
            fillRounded(graphics, previewX, previewY, previewSize, previewSize, 3,
                    (alpha255 << 24) | rgbA);
        }
        fillRoundedOutline(graphics, previewX, previewY, previewSize, previewSize, 3, 1,
                (alpha255 << 24) | blendRgb(0x33445C, 0x6E86A6, open));
        if (open > 0.05f && previewSize >= 16) {
            int barW = previewSize / 2 - 6;
            int barX = previewX + 3 + Math.round(clamp01(halfSwitch.value) * (previewSize / 2));
            fillRounded(graphics, barX, previewY + previewSize - 5, barW, 2, 1,
                    ((int) (alpha * 255f * open) << 24) | 0x9CC8FF);
        }
        int textX = previewX + previewSize + 10;
        int textW = mainX + mainW - 8 - textX;
        if (textW > 24) {
            int captionY = previewY + Math.max(0, (previewSize - 29) / 2);
            String captionKey = (doubleSelection >= 0 || mixDouble)
                    ? "gui.smartanimals.color_mixin" : "gui.smartanimals.color_preview";
            if (hexRgb != rgb) {
                hexRgb = rgb;
                hexText = String.format("#%06X", rgb);
            }
            graphics.text(font, hexText, textX, captionY + (mixDouble ? 17 : 11),
                    (alpha255 << 24) | 0xEAF2FC, false);
            if (mixDouble && switcherW > 24) {
                int halfW = switcherW / 2;
                for (int half = 0; half < 2; half++) {
                    int x = switcherX + half * halfW;
                    float selected = half == 0 ? 1f - clamp01(halfSwitch.value) : clamp01(halfSwitch.value);
                    fillRounded(graphics, x, switcherY, halfW - 2, switcherH, 3,
                            (alpha255 << 24) | blendRgb(0x111D2D, 0x2A4564, selected));
                    String label = Integer.toString(half + 1);
                    graphics.text(font, label, x + (halfW - 2 - GuiTextCache.width(font, label)) / 2,
                            switcherY + (switcherH - font.lineHeight) / 2,
                            (alpha255 << 24) | blendRgb(0x8193AC, 0xEAF2FC, selected), false);
                }
            } else {
                graphics.text(font, fitText(GuiTextCache.localized(captionKey), textW),
                        textX, captionY, ((int) (alpha * 160f) << 24) | 0x93A6C0, false);
                String mode = doubleSelection >= 0 ? presetName(doubleSelection)
                        : parent.customColorValue >= 0
                        ? GuiTextCache.localized("gui.smartanimals.color_custom")
                        : presetName(parent.currentColorIndex);
                graphics.text(font, fitText(mode, textW), textX, captionY + 22,
                        (alpha255 << 24) | 0x9CC8FF, false);
            }
        }
        renderMixToggle(graphics, alpha);
    }

    private void renderMixToggle(GuiGraphicsExtractor graphics, float alpha) {
        int a255 = (int) (alpha * 255f);

        fillRounded(graphics, toggleX, toggleY, toggleW, toggleH, 3, (a255 << 24) | 0x0B1320);
        fillRoundedOutline(graphics, toggleX, toggleY, toggleW, toggleH, 3, 1,
                ((int) (alpha * 130f) << 24) | 0x3E506C);

        float open = clamp01(mixGrow.value);
        int thumbX = toggleX + Math.round(open * (toggleSegW + 1));
        SmoothShapes.dropShadow(graphics, thumbX, toggleY, toggleSegW, toggleH, 3, 1,
                0x000000, (int) (alpha * 90f));
        fillRounded(graphics, thumbX, toggleY, toggleSegW, toggleH, 3,
                (a255 << 24) | blendRgb(0x2A5580, 0x3F80BE, open));

        drawToggleGlyph(graphics, a255, "1\u00D7", 0, 1f - open);
        drawToggleGlyph(graphics, a255, "2\u00D7", 1, open);
    }

    private void drawToggleGlyph(GuiGraphicsExtractor graphics, int a255, String label,
                                 int seg, float lit) {
        int cx = toggleX + seg * (toggleSegW + 1) + toggleSegW / 2;
        int tx = cx - GuiTextCache.width(this.font, label) / 2;
        int ty = toggleY + (toggleH - this.font.lineHeight) / 2;
        float clamped = clamp01(lit);
        int rgb = blendRgb(0x8FA6C2, 0xF2F8FF, clamped);
        int ga = (int) (a255 * (0.55f + 0.45f * clamped));
        graphics.text(this.font, label, tx, ty, (ga << 24) | rgb, false);
    }

    private void renderPalette(GuiGraphicsExtractor graphics, float alpha, float animationProgress) {
        int slot = 1;
        float reveal = clamp01(
                (animationProgress - Math.min(slot, STAGGER_MAX_STEPS) * STAGGER_STEP)
                        / STAGGER_WINDOW);
        float in = easeOutBack(reveal);
        float fade = clamp01(reveal * 1.35f);
        if (fade <= 0.004f) {
            return;
        }

        graphics.pose().pushMatrix();
        graphics.pose().translate(0f, ITEM_RISE_PX * (1f - in));

        int alpha255 = (int) (alpha * 255f * fade);
        fillRounded(graphics, paletteX, paletteY, paletteW, paletteH, PANEL_RADIUS,
                (int) (alpha * 238f * fade) << 24 | 0x070B12);

        SmoothShapes.fadedVeil(graphics, paletteX + PANEL_RADIUS,
                paletteY + PANEL_RADIUS,
                paletteW - PANEL_RADIUS * 2,
                paletteH - PANEL_RADIUS,
                0x02040A, (int) (alpha * 0.40f * fade), false);
        fillRoundedOutline(graphics, paletteX, paletteY, paletteW, paletteH,
                PANEL_RADIUS, 1, (int) (alpha * 198f * fade) << 24 | 0x2A3A55);
        SmoothShapes.fadedBar(graphics, paletteX + PANEL_RADIUS + 2, paletteY + 1,
                paletteW - 2 * (PANEL_RADIUS + 2), 1, 0xBFD8FF,
                (int) (alpha * 42f * fade));

        int selected = doubleSelection >= 0 ? doubleSelection
                : (parent.customColorValue < 0 ? parent.currentColorIndex : -1);
        String title;
        if (hoveredPreset >= 0) {
            title = presetName(hoveredPreset);
        } else if (selected >= 0) {
            title = presetName(selected);
        } else {
            title = GuiTextCache.localized("gui.smartanimals.color_palette");
        }
        graphics.text(this.font, fitText(title, paletteW - 16), paletteX + 8, paletteY + 5,
                (alpha255 << 24) | 0xBACBE0, false);
        SmoothShapes.fadedBar(graphics, paletteX + 6, paletteY + 15,
                paletteW - 12, 1, 0x4A6A92, (int) (alpha * 76f * fade));

        long now = System.currentTimeMillis();
        float breathe = clamp01(1f - (now - selectFlashAt) / (float) SELECT_PULSE_DECAY_MS);
        float pulse = 0.5f + 0.5f * (float) Math.sin(now * (Math.PI * 2.0 / SELECT_PULSE_MS));
        float pickedFlash = 1f - clamp01((now - selectFlashAt) / (float) SELECT_FLASH_MS);

        graphics.enableScissor(paletteX + 1, gridViewTop,
                paletteX + paletteW - 1, gridViewBottom);

        for (int s = 0; s < PALETTE_GROUPS.length; s++) {
            if (sectionHeaderY[s] < 0) {
                continue;
            }
            int hy = sectionHeaderY[s] - (int) gridScroll;
            if (hy + this.font.lineHeight < gridViewTop || hy > gridViewBottom) {
                continue;
            }
            String label = sectionName(s);
            int markerY = hy + (this.font.lineHeight - 2) / 2;
            int accent = groupAccent(s);
            fillRounded(graphics, paletteX + 7, markerY, 2, 2, 1,
                    (alpha255 << 24) | accent);
            graphics.text(this.font, fitText(label, paletteW - 24), paletteX + 13, hy,
                    (int) (alpha * 195f * fade) << 24 | 0x8FA6C2, false);
        }
        int dy = sectionDividerY - (int) gridScroll;
        if (sectionDividerY >= 0 && dy >= gridViewTop && dy <= gridViewBottom) {
            int lineX = paletteX + 8;
            int lineW = Math.max(2, paletteW - 16);

            SmoothShapes.fadedBar(graphics, lineX, dy, lineW, 1,
                    0x9FC6EE, (int) (alpha * 150f * fade));
        }

        for (SwatchPos sp : swatchPositions) {
            int sy = (int) (sp.y - gridScroll);
            if (sy + swatchSize <= gridViewTop || sy >= gridViewBottom) {
                continue;
            }

            float hv = swatchHover[sp.colorIndex].value;
            float sel = swatchSelect[sp.colorIndex].value;
            float ring = sel * (0.82f + 0.18f * pulse * breathe);
            float flash = sel * pickedFlash;

            int grow = Math.round(flash * 2f);
            int x = sp.x - grow / 2;
            int y = sy - grow / 2 - Math.round(hv);
            int size = swatchSize + grow;
            int radius = 3 + grow / 2;

            int color = PresetColor.COLORS[sp.colorIndex];
            boolean isDouble = PresetColor.PRESET_COLORS[sp.colorIndex].isDouble();
            int bezel = blendRgb(0x1C2740, 0x3E5B82, hv);
            fillRounded(graphics, x, y, size, size, radius, (alpha255 << 24) | bezel);
            if (isDouble) {
                PresetColor swatchPreset = PresetColor.PRESET_COLORS[sp.colorIndex];
                SmoothShapes.gradientStrip(graphics, x + 1, y + 1, size - 2, size - 2,
                        Math.max(1, radius - 1), true, true,
                        col -> (alpha255 << 24) | splitColorAt(swatchPreset, col, size - 2));
            } else {
                fillRounded(graphics, x + 1, y + 1, size - 2, size - 2,
                        Math.max(1, radius - 1), (alpha255 << 24) | color);
            }

            if (sel > 0.02f) {
                fillRoundedOutline(graphics, x - 2, y - 2, size + 4, size + 4,
                        radius + 2, 1,
                        (alpha255 << 24) | blendRgb(0x5C7A9E, 0x9CC8FF, ring));
            }

            if (flash > 0.02f) {
                int halo = 2 + Math.round((1f - flash) * 3f);
                fillRoundedOutline(graphics, x - halo, y - halo,
                        size + halo * 2, size + halo * 2, radius + halo, 1,
                        (int) (flash * alpha * 150f) << 24 | 0x86B4FF);
            }
        }
        graphics.disableScissor();

        if (gridMaxScroll > 0) {
            int viewport = Math.max(1, gridViewBottom - gridViewTop);
            int total = Math.max(viewport + 1, gridContentBottom - gridViewTop + 2);
            int thumbH = Math.max(10, (int) ((long) viewport * viewport / total));
            int thumbY = gridViewTop
                    + (int) ((viewport - thumbH) * (gridScroll / gridMaxScroll));
            int trackX = paletteX + paletteW - 4;
            fillRounded(graphics, trackX, gridViewTop, 2, viewport, 1,
                    (int) (alpha * 44f * fade) << 24 | 0x24344A);
            fillRounded(graphics, trackX, thumbY, 2, thumbH, 1,
                    (int) (alpha * 150f * fade) << 24 | 0x6F93BC);
        }

        graphics.pose().popMatrix();
    }

    private static int splitColorAt(PresetColor preset, double column, int width) {
        return column < width / 2.0 ? preset.getRgb() : preset.getRgb2();
    }

    private void rebuildGradients() {
        if (!gradientsDirty) {
            return;
        }
        gradientsDirty = false;
        if (!hueTableBuilt) {

            hueTableBuilt = true;
            for (int i = 0; i < GRADIENT_SAMPLES; i++) {
                cachedHue[i] = Color.HSBtoRGB((float) i / (GRADIENT_SAMPLES - 1), 1f, 1f)
                        & 0x00FFFFFF;
            }
        }

        float hue = activeHalf == 0 ? hsvHue : hueB;
        float sat = activeHalf == 0 ? hsvSat : satB;
        float val = activeHalf == 0 ? hsvVal : valB;
        for (int i = 0; i < GRADIENT_SAMPLES; i++) {
            float frac = (float) i / (GRADIENT_SAMPLES - 1);
            cachedSat[i] = Color.HSBtoRGB(hue, frac, val) & 0x00FFFFFF;
            cachedBri[i] = Color.HSBtoRGB(hue, sat, frac) & 0x00FFFFFF;
        }
    }

    private static String presetName(int index) {
        if (index < 0 || index >= PresetColor.COLOR_KEYS.length) {
            return "";
        }
        return GuiTextCache.localized(PresetColor.COLOR_KEYS[index]);
    }

    private static String sectionName(int section) {
        long epoch = GuiCacheCore.get().epoch();
        if (SECTION_NAMES[section] == null || SECTION_NAME_EPOCHS[section] != epoch) {
            String key = "gui.smartanimals.color_group_"
                    + PALETTE_GROUPS[section].toLowerCase(java.util.Locale.ROOT);
            SECTION_NAMES[section] = GuiTextCache.localized(key);
            SECTION_NAME_EPOCHS[section] = epoch;
        }
        return SECTION_NAMES[section];
    }

    private int groupAccent(int section) {
        List<Integer> presets = presetsOf(section);
        if (presets.isEmpty()) {
            return 0x6A9FD8;
        }
        return PresetColor.COLORS[presets.get(0)];
    }
}
