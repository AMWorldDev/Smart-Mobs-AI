package com.smartanimals.client;

import com.smartanimals.network.SmartMobsClientNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class SmartAnimalsConfigScreen extends BaseConfigPageScreen {

    public static final int[] COLORS = PresetColor.COLORS;
    public static final String[] COLOR_NAMES = PresetColor.COLOR_NAMES;

    private final Screen originalParent;

    boolean messagesEnabled = true;

    boolean tipsEnabled = true;

    boolean interestingGame = false;

    int currentColorIndex = 0;

    int customColorValue = -1;

    int customColorValue2 = -1;

    int currentFontIndex = 0;

    int currentBackgroundIndex = 0;

    int currentMessageOpacity = 100;

    boolean dirty = false;

    private Snapshot savedSnapshot;

    private final UiSpring[] cardLift;
    private final UiSpring[] cardFocus;

    private Button[] cardButtons = new Button[0];
    private long lastCardUpdateMs;

    private static final float CARD_OMEGA = 27.0f;
    private static final float CARD_DAMPING = 0.45f;

    private float summaryMessages = -1.0f;
    private float summaryRed;
    private float summaryGreen;
    private float summaryBlue;

    private float summaryRed2;
    private float summaryGreen2;
    private float summaryBlue2;

    private String cachedColorName;
    private long cachedColorNameKey = Long.MIN_VALUE;
    private long cachedColorNameEpoch = -1L;
    private String cachedOpacityLabel;
    private int cachedOpacityLabelValue = -1;
    private long cachedOpacityLabelEpoch = -1L;

    public SmartAnimalsConfigScreen(Screen parent) {
        super(null, Component.translatable("gui.smartanimals.config_title"));
        this.originalParent = parent;
        QuickCardDrawer.resetStackOpen();
        this.cardLift = new UiSpring[pages.length];
        this.cardFocus = new UiSpring[pages.length];
        for (int i = 0; i < pages.length; i++) {
            cardLift[i] = new UiSpring(0.0f);
            cardFocus[i] = new UiSpring(0.0f);
        }
        this.showBackButton = originalParent != null;
    }

    @Override
    protected void init() {
        SmartAnimalsClientConfig config = clientConfig;

        if (savedSnapshot == null) {
            snapshotFromConfig();
        }

        tipsEnabled = config.isTipsEnabled();
        interestingGame = config.isInterestingGame();

        SmartMobsHud.setHudTransparency(currentMessageOpacity);

        super.init();

        if (!config.isLoaded()) {
            SmartMobsClientNetwork.requestSettings(
                    sd -> { if (!dirty) snapshotFromConfig(); }
            );
        }
    }

    private void snapshotFromConfig() {
        SmartAnimalsClientConfig c = clientConfig;
        savedSnapshot = new Snapshot(
                c.isMessagesEnabled(),
                c.getColorIndex(),
                c.getCustomColor(),
                c.getCustomColor2(),
                c.getFontIndex(),
                c.getMessageOpacity(),
                c.getBackgroundIndex()
        );
        copyFromSnapshot();
    }

    private void copyFromSnapshot() {
        messagesEnabled = savedSnapshot.enabled;
        currentColorIndex = savedSnapshot.colorIndex;
        customColorValue = savedSnapshot.customColor;
        customColorValue2 = savedSnapshot.customColor2;
        currentFontIndex = savedSnapshot.fontIndex;
        currentMessageOpacity = savedSnapshot.opacity;
        currentBackgroundIndex = savedSnapshot.backgroundIndex;
    }

    @Override
    protected void createPageButtons() {
        int columns = cardColumns();
        int cardW = cardWidth(columns);
        int cardH = cardHeight(columns);
        int gridW = columns * cardW + (columns - 1) * CARD_GAP;
        int gridX = centerX(gridW);
        int pitchY = cardH + CONTROL_GAP;
        int gridY = gridTop();
        cardButtons = new Button[pages.length];
        for (int i = 0; i < pages.length; i++) {
            int column = i % columns;
            int row = i / columns;
            PageEntry entry = pages[i];
            int cardX = gridX + column * (cardW + CARD_GAP);
            int cardY = gridY + row * pitchY;
            int index = i;
            cardButtons[i] = addPageButton(cardX, cardY, cardW, cardH,
                    Component.translatable(entry.translationKey()),
                    button -> openPage(index));
        }

        int right = contentRight();
        addFooterButton(contentLeft() + SMALL_BUTTON_WIDTH, SMALL_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.smartanimals.restore_defaults")
                        .withStyle(ChatFormatting.GRAY),
                button -> restoreDefaults());
        addFooterButton(right, MEDIUM_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.smartanimals.save"),
                button -> saveAndClose());
    }

    void openPage(int index) {
        this.minecraft.setScreenAndShow(pages[index].page().get());
    }

    private void openHub() {
        restartEntrance();
        this.minecraft.setScreenAndShow(this);
    }

    @Override
    protected QuickCardDrawer.Plan drawerPlan() {

        return new QuickCardDrawer.Plan(pageStops(), -1);
    }

    QuickCardDrawer.Plan drawerPlanFor(BaseConfigPageScreen screen) {
        List<QuickCardDrawer.Stop> stops = new ArrayList<>(pageStops());
        stops.add(0, new QuickCardDrawer.Stop(
                Component.translatable("gui.smartanimals.category_hub").getString(),
                0x9CC8FF, true, this::openHub));
        int here = screen.drawerIndex();
        return new QuickCardDrawer.Plan(stops, here < 0 ? -1 : here + 1);
    }

    private List<QuickCardDrawer.Stop> pageStops() {
        List<QuickCardDrawer.Stop> stops = new ArrayList<>(pages.length);
        for (int i = 0; i < pages.length; i++) {
            PageEntry entry = pages[i];
            int index = i;
            stops.add(new QuickCardDrawer.Stop(
                    Component.translatable(entry.translationKey()).getString(),
                    entry.accent(), true, () -> openPage(index)));
        }
        return stops;
    }

    private record PageEntry(
            String translationKey,
            String descriptionKey,
            int accent,
            Supplier<Screen> page
    ) {
    }

    private final PageEntry[] pages = {
            new PageEntry("gui.smartanimals.category_messages",
                    "gui.smartanimals.category_messages_hint",
                    0x7FB0E8,
                    () -> new MessagesPageScreen(this)),
            new PageEntry("gui.smartanimals.category_voice",
                    "gui.smartanimals.category_voice_hint",
                    0x8ED6A5,
                    () -> new MessageVoicePageScreen(this)),
            new PageEntry("gui.smartanimals.category_color",
                    "gui.smartanimals.category_color_hint",
                    0xE0A6C8,
                    () -> new ColorPageScreen(this)),
            new PageEntry("gui.smartanimals.category_difficulty",
                    "gui.smartanimals.category_difficulty_hint",
                    0xE8C86A,
                    () -> new MechanicsPageScreen(this)),
            new PageEntry("gui.smartanimals.category_game_quality",
                    "gui.smartanimals.category_game_quality_hint",
                    0xE8C86A,
                    () -> new GameQualityPageScreen(this)),
    };

    private boolean showSummary() {
        return contentWidth() >= 340 && footerTop() - contentTop() >= 160;
    }

    private int cardColumns() {
        return contentWidth() < 280 ? 1 : 2;
    }

    private int gridTop() {
        return contentTop() + (showSummary() ? 46 : 0);
    }

    private int cardWidth(int columns) {
        int available = (contentWidth() - (columns - 1) * CARD_GAP) / columns;
        return Math.max(1, Math.min(420, available));
    }

    private int cardHeight(int columns) {
        int rows = (pages.length + columns - 1) / columns;
        int available = footerTop() - CONTROL_GAP - gridTop();
        int rowGapSpace = (rows - 1) * CONTROL_GAP;
        return Math.max(28, Math.min(48, (available - rowGapSpace) / rows));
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
        long now = System.currentTimeMillis();
        float deltaTime = lastCardUpdateMs == 0L ? 0.0f
                : Math.min(0.05f, Math.max(0.0f, (now - lastCardUpdateMs) / 1000.0f));
        lastCardUpdateMs = now;
        if (showSummary()) {
            int chipTarget = getEffectiveColor();
            int s1 = splitRgb1();
            int s2 = splitRgb2();
            boolean chipSplit = s1 >= 0 && s2 >= 0;
            int shade1 = chipSplit ? s1 : chipTarget;
            int shade2 = chipSplit ? s2 : chipTarget;
            float chipFollow = Math.min(1.0f, deltaTime * 9.0f);
            if (summaryMessages < 0.0f) {
                summaryRed = (shade1 >> 16) & 0xFF;
                summaryGreen = (shade1 >> 8) & 0xFF;
                summaryBlue = shade1 & 0xFF;
                summaryRed2 = (shade2 >> 16) & 0xFF;
                summaryGreen2 = (shade2 >> 8) & 0xFF;
                summaryBlue2 = shade2 & 0xFF;
                summaryMessages = messagesEnabled ? 1.0f : 0.0f;
            } else {
                summaryRed += (((shade1 >> 16) & 0xFF) - summaryRed) * chipFollow;
                summaryGreen += (((shade1 >> 8) & 0xFF) - summaryGreen) * chipFollow;
                summaryBlue += ((shade1 & 0xFF) - summaryBlue) * chipFollow;
                summaryRed2 += (((shade2 >> 16) & 0xFF) - summaryRed2) * chipFollow;
                summaryGreen2 += (((shade2 >> 8) & 0xFF) - summaryGreen2) * chipFollow;
                summaryBlue2 += ((shade2 & 0xFF) - summaryBlue2) * chipFollow;
                summaryMessages += ((messagesEnabled ? 1.0f : 0.0f) - summaryMessages) * chipFollow;
            }
            int chipRgb = ((int) summaryRed << 16) | ((int) summaryGreen << 8) | (int) summaryBlue;
            int chipRgb2 = ((int) summaryRed2 << 16) | ((int) summaryGreen2 << 8) | (int) summaryBlue2;

            int boxW = Math.min(430, contentWidth());
            int x = contentLeft() + (contentWidth() - boxW) / 2;
            int y = contentTop();
            renderSectionBox(graphics, x, y, boxW, 40,
                    GuiTextCache.localized("gui.smartanimals.current_settings"), alpha);

            int chipX = x + 8;
            int chipY = y + 18;

            fillRounded(graphics, chipX - 1, chipY - 1, 16, 16, 3,
                    (alpha255 << 24) | 0x38475E);
            if (chipSplit) {

                SmoothShapes.gradientStrip(graphics, chipX, chipY, 14, 14, 2, true, true,
                        col -> (alpha255 << 24) | (col < 7 ? chipRgb : chipRgb2));
            } else {
                fillRounded(graphics, chipX, chipY, 14, 14, 2,
                        (alpha255 << 24) | chipRgb);
            }
            String colorName = effectiveColorName();
            graphics.text(this.font,
                    GuiTextCache.fit(this.font, colorName, boxW / 3),
                    chipX + 21, chipY + 3, (alpha255 << 24) | 0xE4E8EF, false);

            String status = GuiTextCache.localized(messagesEnabled
                    ? "gui.smartanimals.messages_on"
                    : "gui.smartanimals.messages_off");
            int statusX = x + boxW - GuiTextCache.width(this.font, status) - 10;
            int statusColor = (alpha255 << 24)
                    | blendColor(0xE39B91, 0x8ED6A5, summaryMessages);
            graphics.text(this.font, status, statusX, chipY + 3, statusColor, false);

            String opacityLabel = opacityLabel();
            int opacityX = statusX - GuiTextCache.width(this.font, opacityLabel) - 12;
            graphics.text(this.font,
                    GuiTextCache.fit(this.font, opacityLabel,
                            Math.max(0, opacityX - chipX - 26)),
                    opacityX, chipY + 3, (alpha255 << 24) | 0xAEB5C2, false);
        }

        int columns = cardColumns();
        int cardW = cardWidth(columns);
        int cardH = cardHeight(columns);
        int gridW = columns * cardW + (columns - 1) * CARD_GAP;
        int gridX = centerX(gridW);
        int pitchY = cardH + CONTROL_GAP;
        int gridY = gridTop();
        for (int i = 0; i < pages.length; i++) {
            int cardX = gridX + (i % columns) * (cardW + CARD_GAP);
            int cardY = gridY + (i / columns) * pitchY;
            boolean hovered = mouseX >= cardX && mouseX < cardX + cardW
                    && mouseY >= cardY && mouseY < cardY + cardH;
            boolean keyboard = i < cardButtons.length && cardButtons[i].isFocused();

            float lift = cardLift[i].step(hovered || keyboard ? 1.0f : 0.0f, deltaTime,
                    CARD_OMEGA, CARD_DAMPING);
            float focus = cardFocus[i].step(keyboard ? 1.0f : 0.0f, deltaTime,
                    FOCUS_OMEGA, FOCUS_DAMPING);
            float press = i < cardButtons.length ? widgetPress(cardButtons[i]) : 0.0f;

            float rise = HOVER_LIFT_PX * lift - PRESS_DIP_PX * press;
            float stagger = clamp01(
                    (animationProgress - Math.min(i, STAGGER_MAX_STEPS) * STAGGER_STEP)
                            / STAGGER_WINDOW);
            float reveal = clamp01(stagger * 1.3f);
            float entrance = ITEM_RISE_PX * (1.0f - easeOutBack(stagger));
            float flip = 1.0f;
            if (i < 2) {

                entrance = -ITEM_RISE_PX * (1.0f - easeOutBack(stagger));
                flip = 0.55f + 0.45f * clamp01(stagger * 1.8f);
            }

            float pageOffset = PAGE_RISE_PX * (1.0f - easeOutBack(alpha));
            float hitTop = cardY + pageOffset + entrance + cardH * 0.5f * (1.0f - flip) - rise * flip;
            int hitY = (int) Math.floor(hitTop);
            cardButtons[i].setX(cardX);
            cardButtons[i].setY(hitY);
            cardButtons[i].setWidth(cardW);
            cardButtons[i].setHeight(Math.max(1, (int) Math.ceil(hitTop + cardH * flip) - hitY));

            PageEntry entry = pages[i];
            int accent = entry.accent();
            int cardFill = ((int) (184.0f * alpha * reveal) << 24)
                    | blendColor(0x0E1624, blendColor(accent, 0x0E1624, 0.62f), lift);

            int borderRgb = blendColor(0x34404D, accent, 0.30f + 0.70f * lift);
            int border = ((int) (alpha255 * reveal) << 24) | borderRgb;

            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0f, entrance);

            float risen = Math.max(0.0f, rise);
            float ccx = cardX + cardW * 0.5f;
            float ccy = cardY + cardH * 0.5f;
            if (flip < 0.999f) {

                graphics.pose().translate(ccx, ccy);
                graphics.pose().scale(1.0f, flip);
                graphics.pose().translate(-ccx, -ccy);
            }
            graphics.pose().translate(0.0f, -rise);
            SmoothShapes.dropShadow(graphics, cardX, cardY, cardW, cardH,
                    PANEL_RADIUS, 4 + Math.round(2.0f * clamp01(risen)), 0x060A14,
                    (int) (alpha * (84.0f + 48.0f * clamp01(risen))));
            fillRounded(graphics, cardX, cardY, cardW, cardH, PANEL_RADIUS, cardFill);
            fillRoundedOutline(graphics, cardX, cardY, cardW, cardH, PANEL_RADIUS, 1, border);
            if (focus > 0.02f) {

                renderFocusRing(graphics, cardX, cardY, cardW, cardH, PANEL_RADIUS,
                        focus, alpha, 2);
            }

            graphics.pose().popMatrix();

            int travel = Math.round(entrance - rise);
            int textCentre = cardX + cardW / 2;
            int lineHeight = this.font.lineHeight;
            boolean stacked = cardH >= 38;
            int nameTop = stacked
                    ? Math.max(3, (cardH - lineHeight - 3 - lineHeight) / 2)
                    : (cardH - lineHeight) / 2;
            int typeAlpha = (int) (alpha255 * reveal * clamp01((flip - 0.55f) / 0.45f));

            if (typeAlpha > 0) {
                String name = GuiTextCache.fit(this.font,
                        GuiTextCache.localized(pages[i].translationKey()), cardW - 16);
                int nameRgb = blendColor(0xE9ECF2, blendColor(accent, 0xFFFFFF, 0.45f), lift);
                graphics.text(this.font, name,
                        textCentre - GuiTextCache.width(this.font, name) / 2,
                        cardY + nameTop + travel,
                        (typeAlpha << 24) | nameRgb, false);

                if (stacked) {
                    String hint = GuiTextCache.fit(this.font,
                            GuiTextCache.localized(pages[i].descriptionKey()), cardW - 16);
                    int hintRgb = blendColor(0xAEB5C2, blendColor(accent, 0xFFFFFF, 0.40f), lift);
                    graphics.text(this.font, hint,
                            textCentre - GuiTextCache.width(this.font, hint) / 2,
                            cardY + cardH - lineHeight - 3 + travel,
                            (typeAlpha << 24) | hintRgb, false);
                }
            }
        }

    }

    @Override
    protected boolean ownsFullPlate(AbstractWidget widget) {
        for (int i = 0; i < cardButtons.length; i++) {
            if (cardButtons[i] == widget) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean ownsFocusRing(AbstractWidget widget) {
        for (int i = 0; i < cardButtons.length; i++) {
            if (cardButtons[i] == widget) {
                return true;
            }
        }
        return false;
    }

    private static int blendColor(int first, int second, float amount) {
        float t = Math.max(0.0f, Math.min(1.0f, amount));
        int red = (int) (((first >> 16) & 0xFF) + (((second >> 16) & 0xFF) - ((first >> 16) & 0xFF)) * t);
        int green = (int) (((first >> 8) & 0xFF) + (((second >> 8) & 0xFF) - ((first >> 8) & 0xFF)) * t);
        int blue = (int) ((first & 0xFF) + ((second & 0xFF) - (first & 0xFF)) * t);
        return (red << 16) | (green << 8) | blue;
    }

    private String fitText(Component component, int maxWidth) {
        if (maxWidth <= 0) return "";
        return GuiTextCache.fit(this.font, component.getString(), maxWidth);
    }

    int getEffectiveColor() {
        if (customColorValue >= 0) {
            return customColorValue & 0x00FFFFFF;
        }
        return COLORS[currentColorIndex];
    }

    int activeDoubleIndex() {
        if (customColorValue < 0) {
            return -1;
        }
        int ci = currentColorIndex;
        if (ci >= 0 && ci < PresetColor.PRESET_COLORS.length
                && PresetColor.PRESET_COLORS[ci].isDouble()) {
            return ci;
        }
        return -1;
    }

    int splitRgb1() {
        if (customColorValue >= 0 && customColorValue2 >= 0) {
            return customColorValue & 0x00FFFFFF;
        }
        int idx = activeDoubleIndex();
        if (idx >= 0) {
            return PresetColor.PRESET_COLORS[idx].getRgb() & 0x00FFFFFF;
        }
        return -1;
    }

    int splitRgb2() {
        if (customColorValue >= 0 && customColorValue2 >= 0) {
            return customColorValue2 & 0x00FFFFFF;
        }
        int idx = activeDoubleIndex();
        if (idx >= 0) {
            return PresetColor.PRESET_COLORS[idx].getRgb2() & 0x00FFFFFF;
        }
        return -1;
    }

    Component getEffectiveColorComponent() {
        if (customColorValue >= 0) {
            int r = (customColorValue >> 16) & 0xFF;
            int g = (customColorValue >> 8) & 0xFF;
            int b = customColorValue & 0xFF;
            return Component.literal(String.format("#%02X%02X%02X", r, g, b));
        }
        return Component.translatable(PresetColor.COLOR_KEYS[currentColorIndex]);
    }

    private String effectiveColorName() {
        long key = ((long) customColorValue << 32) | (currentColorIndex & 0xFFFFFFFFL);
        long epoch = GuiCacheCore.get().epoch();
        if (key != cachedColorNameKey || epoch != cachedColorNameEpoch) {
            cachedColorNameKey = key;
            cachedColorNameEpoch = epoch;
            if (customColorValue >= 0) {
                int r = (customColorValue >> 16) & 0xFF;
                int g = (customColorValue >> 8) & 0xFF;
                int b = customColorValue & 0xFF;
                cachedColorName = String.format("#%02X%02X%02X", r, g, b);
            } else {
                cachedColorName = GuiTextCache.localized(
                        PresetColor.COLOR_KEYS[currentColorIndex]);
            }
        }
        return cachedColorName;
    }

    private String opacityLabel() {
        long epoch = GuiCacheCore.get().epoch();
        if (currentMessageOpacity != cachedOpacityLabelValue
                || epoch != cachedOpacityLabelEpoch) {
            cachedOpacityLabelValue = currentMessageOpacity;
            cachedOpacityLabelEpoch = epoch;
            cachedOpacityLabel = Component.translatable(
                    "gui.smartanimals.opacity_label_value", currentMessageOpacity).getString();
        }
        return cachedOpacityLabel;
    }

    void markDirty() {
        dirty = true;
    }

    void applyFont() {
    }

    void applyOpacity() {
        SmartMobsHud.setHudTransparency(currentMessageOpacity);
    }

    void applySettings() {
        applyFont();
        applyOpacity();
    }

    void restoreDefaults() {
        playClickSound();
        messagesEnabled = SmartAnimalsClientConfig.DEFAULT_MESSAGES_ENABLED;
        tipsEnabled = SmartAnimalsClientConfig.DEFAULT_TIPS_ENABLED;
        interestingGame = SmartAnimalsClientConfig.DEFAULT_INTERESTING_GAME;
        currentColorIndex = SmartAnimalsClientConfig.DEFAULT_COLOR_INDEX;
        customColorValue = SmartAnimalsClientConfig.DEFAULT_CUSTOM_COLOR;
        customColorValue2 = SmartAnimalsClientConfig.DEFAULT_CUSTOM_COLOR2;
        currentFontIndex = SmartAnimalsClientConfig.DEFAULT_FONT_INDEX;
        currentMessageOpacity = SmartAnimalsClientConfig.DEFAULT_MESSAGE_OPACITY;
        currentBackgroundIndex = SmartAnimalsClientConfig.DEFAULT_BACKGROUND_INDEX;

        clientConfig.setHudEnabled(SmartAnimalsClientConfig.DEFAULT_HUD_ENABLED);
        clientConfig.save();
        applySettings();
        markDirty();
    }

    void saveSettings() {
        boolean connected = minecraft.player != null;

        if (connected) {
            SmartMobsClientNetwork.sendSettings(
                    messagesEnabled,
                    getEffectiveColor(),
                    currentColorIndex,
                    customColorValue,
                    currentFontIndex,
                    currentMessageOpacity,
                    currentBackgroundIndex
            );
            SmartMobsClientNetwork.sendTipsEnabled(tipsEnabled);
        }

        clientConfig.setTipsEnabled(tipsEnabled);
        clientConfig.setInterestingGame(interestingGame);

        clientConfig.applyServerSettings(
                messagesEnabled,
                getEffectiveColor(),
                currentColorIndex,
                customColorValue,
                currentFontIndex,
                currentMessageOpacity,
                currentBackgroundIndex
        );

        clientConfig.setCustomColor2(customColorValue2);

        clientConfig.save();

        savedSnapshot = new Snapshot(
                messagesEnabled,
                currentColorIndex,
                customColorValue,
                customColorValue2,
                currentFontIndex,
                currentMessageOpacity,
                currentBackgroundIndex
        );

        dirty = false;
    }

    void saveAndClose() {
        playClickSound();
        saveSettings();
        applySettings();
        QuickCardDrawer.resetStackOpen();
        minecraft.setScreenAndShow(originalParent);
    }

    @Override
    public void onClose() {
        commitIfDirty();
        QuickCardDrawer.resetStackOpen();
        minecraft.setScreenAndShow(originalParent);
    }

    @Override
    protected void onBackPressed() {
        playClickSound();
        commitIfDirty();
        QuickCardDrawer.resetStackOpen();
        minecraft.setScreenAndShow(originalParent);
    }

    private void commitIfDirty() {
        if (dirty) {
            saveSettings();
        }
    }

    @Override
    protected SmartAnimalsConfigScreen getEffectiveParent() {
        return this;
    }

    private record Snapshot(
            boolean enabled,
            int colorIndex,
            int customColor,
            int customColor2,
            int fontIndex,
            int opacity,
            int backgroundIndex
    ) {
    }
}