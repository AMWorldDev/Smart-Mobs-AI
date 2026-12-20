package com.smartanimals.client;

import com.smartanimals.mechanics.Difficulty;
import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.network.MechanicsClient;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class MechanicsPageScreen extends BaseConfigPageScreen {

    private static final int DIFF_CARD_HEIGHT = 48;
    private static final int SLIDER_HEIGHT = 16;
    private static final int HEADER_HEIGHT = 16;
    private static final int ROW_PITCH = BUTTON_HEIGHT + GAP;
    private static final int SCROLLBAR_WIDTH = 3;

    private static final float CARD_OMEGA = 32.0f;
    private static final float CARD_DAMPING = 0.42f;
    private static final float SCROLL_RATE = 14.0f;
    private static final float WHEEL_STEP = 24.0f;

    private static final float REVEAL_OMEGA = 26.0f;
    private static final float REVEAL_DAMPING = 0.5f;
    private static final float REVEAL_RISE_PX = 12.0f;

    private static final Difficulty.Preset[] PRESETS = {
            Difficulty.Preset.BASIC, Difficulty.Preset.NORMAL};
    private static final String[] PRESET_KEYS = {
            "gui.smartanimals.difficulty_basic",
            "gui.smartanimals.difficulty_normal"};
    private static final String[] PRESET_SHORT_KEYS = {
            "gui.smartanimals.difficulty_basic_short",
            "gui.smartanimals.difficulty_normal_short"};
    private static final int[] PRESET_ACCENTS = {0x8ED6A5, 0xC9A227};

    private static final String[] SCOPE_HINTS_CONNECTED = {
            "gui.smartanimals.mechanics_scope_world_hint",
            "gui.smartanimals.mechanics_scope_all_hint"};
    private static final String[] SCOPE_HINTS_OFFLINE = {
            "gui.smartanimals.mechanics_offline_hint",
            "gui.smartanimals.mechanics_offline_hint"};
    private static final int[] SCOPE_ACCENTS = {0x7FB0E8, 0x8ED6A5};

    private final boolean listMode;
    private final boolean worldScope;

    private final Button[] scopeCards = new Button[2];
    private final UiSpring[] cardLift = {new UiSpring(0.0f), new UiSpring(0.0f)};

    private final Button[] difficultyButtons = new Button[PRESETS.length];
    private final UiSpring[] diffLift = {new UiSpring(0.0f), new UiSpring(0.0f)};

    private String statusText;
    private String statusId;
    private int statusIndex = -2;
    private double statusEase;
    private long statusEpoch = -1L;

    private String progressText;
    private int progressCount = -1;
    private long progressEpoch = -1L;

    private Tooltip[] lockTips = new Tooltip[0];
    private long tipsEpoch = -1L;

    private final UiSpring reveal = new UiSpring(0.0f);

    private final Mechanic[] mechanics = Mechanic.all();
    private final ToggleSwitchWidget[] switches = new ToggleSwitchWidget[mechanics.length];

    private final List<Integer> visible = new ArrayList<>();
    private long visibleRevision = -1L;

    private float scroll;
    private float scrollTarget;

    public MechanicsPageScreen(SmartAnimalsConfigScreen parent) {
        super(parent, Component.translatable("gui.smartanimals.difficulty_title"));
        this.listMode = false;
        this.worldScope = true;
    }

    public MechanicsPageScreen(SmartAnimalsConfigScreen parent, boolean worldScope) {
        super(parent, Component.translatable(worldScope
                ? "gui.smartanimals.page_mechanics_world"
                : "gui.smartanimals.page_mechanics_all"));
        this.listMode = true;
        this.worldScope = worldScope;
    }

    @Override
    protected int drawerIndex() {
        return 3;
    }

    @Override
    protected void createPageButtons() {
        MechanicsClient.request();
        if (!listMode) {
            createDifficultyCards();
            createRevealControls();
            return;
        }
        createRows();
        addFooterButton(contentRight(), MEDIUM_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.smartanimals.mechanics_done"),
                button -> this.minecraft.setScreenAndShow(parent));
    }

    private void createDifficultyCards() {
        int width = diffCardWidth();
        int y = contentTop();
        for (int i = 0; i < PRESETS.length; i++) {
            final Difficulty.Preset preset = PRESETS[i];
            int x = contentLeft() + i * (width + CONTROL_GAP);
            difficultyButtons[i] = addPageButton(x, y, width, DIFF_CARD_HEIGHT,
                    Component.translatable(PRESET_KEYS[i]),
                    button -> selectDifficulty(preset));
            difficultyButtons[i].setTooltip(Tooltip.create(
                    Component.translatable(PRESET_KEYS[i] + "_hint")));
        }
    }

    private void createRevealControls() {
        int innerLeft = contentLeft() + 8;

        String[] keys = {"gui.smartanimals.mechanics_scope_world", "gui.smartanimals.mechanics_scope_all"};
        boolean[] scopes = {true, false};
        int cardWidth = scopeCardWidth();
        int cardHeight = scopeCardHeight();
        for (int i = 0; i < 2; i++) {
            int x = innerLeft + i * (cardWidth + CONTROL_GAP);
            final boolean scope = scopes[i];
            scopeCards[i] = addPageButton(x, sliderY(), cardWidth, cardHeight,
                    Component.translatable(keys[i]),
                    button -> this.minecraft.setScreenAndShow(new MechanicsPageScreen(parent, scope)));
        }
    }

    private void selectDifficulty(Difficulty.Preset preset) {
        if (!MechanicsClient.canEdit()) {
            return;
        }
        double ease = preset.defaultEase();
        MechanicsClient.setDifficulty(preset.id(), ease);

    }

    private int diffCardWidth() {
        return (contentWidth() - CONTROL_GAP) / PRESETS.length;
    }

    private int revealTop() {
        return contentTop() + DIFF_CARD_HEIGHT + SECTION_GAP;
    }

    private int sliderY() {
        return revealTop() + 20;
    }

    private int scopeY() {
        return revealTop() + 42;
    }

    private int scopeCardWidth() {
        return (contentWidth() - 16 - CONTROL_GAP) / 2;
    }

    private int scopeCardHeight() {
        return Math.max(34, Math.min(56, contentBottom() - scopeY() - 8));
    }

    private void createRows() {
        int left = contentLeft();
        int width = contentWidth() - SCROLLBAR_WIDTH - CONTROL_GAP;
        for (int i = 0; i < mechanics.length; i++) {
            Mechanic mechanic = mechanics[i];
            int x = left + width - 8 - ToggleSwitchWidget.WIDTH;
            int y = rowsTop() + i * ROW_PITCH + (BUTTON_HEIGHT - ToggleSwitchWidget.HEIGHT) / 2;
            ToggleSwitchWidget widget = new ToggleSwitchWidget(x, y,
                    Component.translatable(mechanic.titleKey()),
                    () -> MechanicsClient.effective(mechanic.id(), worldScope),
                    () -> MechanicsClient.set(mechanic.id(), worldScope,
                            !MechanicsClient.effective(mechanic.id(), worldScope)));
            switches[i] = addPageWidget(widget);
        }
    }

    private int rowsTop() {
        return contentTop() + HEADER_HEIGHT;
    }

    private int viewportBottom() {
        return contentBottom();
    }

    private int rowWidth() {
        return contentWidth() - SCROLLBAR_WIDTH - CONTROL_GAP;
    }

    private float maxScroll() {
        int span = visible.size() * ROW_PITCH - GAP;
        return Math.max(0.0f, span - (viewportBottom() - rowsTop()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!listMode || maxScroll() <= 0.0f) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        scrollTarget = clampScroll(scrollTarget - (float) verticalAmount * WHEEL_STEP);
        return true;
    }

    private float clampScroll(float value) {
        return Math.max(0.0f, Math.min(maxScroll(), value));
    }

    @Override
    protected void onBackPressed() {
        playClickSound();
        this.minecraft.setScreenAndShow(listMode ? new MechanicsPageScreen(parent) : parent);
    }

    @Override
    protected boolean ownsFullPlate(AbstractWidget widget) {
        for (Button button : difficultyButtons) {
            if (widget == button) {
                return true;
            }
        }
        return widget == scopeCards[0] || widget == scopeCards[1];
    }

    @Override
    protected boolean ownsFocusRing(AbstractWidget widget) {
        return ownsFullPlate(widget);
    }

    @Override
    protected void beginWidgetClip(GuiGraphicsExtractor graphics) {
        if (listMode) {
            engageWidgetClip(graphics, contentLeft(), rowsTop(), contentRight(), viewportBottom());
        }
    }

    @Override
    protected void endWidgetClip(GuiGraphicsExtractor graphics) {
        if (listMode) {
            releaseWidgetClip(graphics);
        }
    }

    @Override
    protected boolean widgetClipped(AbstractWidget widget) {
        return widget instanceof ToggleSwitchWidget;
    }

    @Override
    protected void renderPageContent(GuiGraphicsExtractor graphics, float alpha, float animationProgress,
                                     int mouseX, int mouseY, float partialTick) {
        if (listMode) {
            renderList(graphics, alpha);
        } else {
            renderGate(graphics, alpha);
        }
    }

    private void renderGate(GuiGraphicsExtractor graphics, float alpha) {
        renderDifficultyCards(graphics, alpha);
        renderCurrentStatus(graphics, alpha);

        boolean unlocked = !MechanicsClient.mechanicsLocked();
        float open = clamp01(reveal.step(unlocked ? 1.0f : 0.0f, pageDeltaTime, REVEAL_OMEGA, REVEAL_DAMPING));
        float rise = (1.0f - easeOutBack(open)) * REVEAL_RISE_PX;

        renderReveal(graphics, alpha, open, rise, unlocked && MechanicsClient.canEdit());
        if (MechanicsClient.canEdit()) {
            renderNormalNote(graphics, alpha, 1.0f - open);
        } else {
            renderOwnerNote(graphics, alpha, 1.0f - open);
        }
    }

    private void renderDifficultyCards(GuiGraphicsExtractor graphics, float alpha) {
        String current = MechanicsClient.difficultyPreset();
        int width = diffCardWidth();
        int y = contentTop();
        for (int i = 0; i < PRESETS.length; i++) {
            Button button = difficultyButtons[i];
            if (button == null) {
                continue;
            }
            button.active = MechanicsClient.canEdit();
            int x = contentLeft() + i * (width + CONTROL_GAP);
            boolean selected = PRESETS[i].id().equals(current);
            renderDifficultyCard(graphics, alpha, button, x, y, width,
                    PRESET_ACCENTS[i], PRESET_KEYS[i], PRESET_SHORT_KEYS[i], selected, diffLift[i]);
        }
    }

    private void renderCurrentStatus(GuiGraphicsExtractor graphics, float alpha) {
        String id = MechanicsClient.difficultyPreset();
        int index = -1;
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i].id().equals(id)) {
                index = i;
                break;
            }
        }
        String name = index >= 0
                ? GuiTextCache.localized(PRESET_KEYS[index])
                : id;

        double ease = index >= 0 && !PRESETS[index].easeAdjustable()
                ? PRESETS[index].defaultEase()
                : MechanicsClient.difficultyEase();
        long epoch = GuiCacheCore.get().epoch();
        if (statusText == null || statusEpoch != epoch || statusIndex != index
                || statusEase != ease || !java.util.Objects.equals(statusId, id)) {
            statusEpoch = epoch;
            statusIndex = index;
            statusEase = ease;
            statusId = id;

            String value = ease != 1.0D
                    ? "  ×" + String.format(Locale.ROOT, "%.1f", ease)
                    : "";
            Component line = Component.translatable(
                    "gui.smartanimals.difficulty_current", name + value);
            statusText = fitText(line.getString(), contentWidth());
        }
        int x = contentLeft();
        int y = contentTop() + DIFF_CARD_HEIGHT + 1;
        graphics.text(this.font, statusText, x, y,
                ((int) (alpha * 214.0f) << 24) | 0xC8D2E6, false);
    }

    private void renderDifficultyCard(GuiGraphicsExtractor graphics, float alpha, Button button,
                                      int x, int y, int w, int accent, String key, String shortKey,
                                      boolean selected, UiSpring lift) {
        float hover = button.isHovered() ? 1.0f : 0.0f;
        float focus = button.isFocused() ? 1.0f : 0.0f;
        float risen = clamp01(lift.step(Math.max(hover, focus), pageDeltaTime, CARD_OMEGA, CARD_DAMPING));
        float press = clamp01(widgetPress(button));
        float liftPx = HOVER_LIFT_PX * risen - PRESS_DIP_PX * press + (selected ? 1.0f : 0.0f);
        float highlight = clamp01(Math.max(risen, press));

        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0f, -liftPx);
        SmoothShapes.dropShadow(graphics, x, y, w, DIFF_CARD_HEIGHT, PANEL_RADIUS,
                4 + Math.round(2.0f * risen), 0x060A14,
                (int) (alpha * (80.0f + 48.0f * risen + (selected ? 28.0f : 0.0f))));
        int baseFill = blendRgb(0x111722, accent, selected ? 0.28f : 0.0f);
        fillRounded(graphics, x, y, w, DIFF_CARD_HEIGHT, PANEL_RADIUS,
                ((int) (alpha * 236.0f) << 24) | blendRgb(baseFill, 0x1E2A3A, highlight * (selected ? 0.3f : 1.0f)));
        int borderBase = selected ? accent : 0x3A4658;
        fillRoundedOutline(graphics, x, y, w, DIFF_CARD_HEIGHT, PANEL_RADIUS, selected ? 2 : 1,
                ((int) (alpha * (selected ? 240.0f : 180.0f)) << 24) | blendRgb(borderBase, accent, highlight));
        fillRounded(graphics, x + 8, y + 7, w - 16, 2, 1,
                ((int) (alpha * (selected ? 255.0f : 110.0f)) << 24) | accent);
        if (focus > 0.02f) {
            renderFocusRing(graphics, x, y, w, DIFF_CARD_HEIGHT, PANEL_RADIUS, focus, alpha, 2);
        }

        String title = fitText(GuiTextCache.localized(key), w - 14);
        int titleX = x + (w - GuiTextCache.width(this.font, title)) / 2;
        graphics.text(this.font, title, titleX, y + 15,
                ((int) (alpha * 255.0f) << 24) | (selected ? 0xFFFFFF : 0xE9ECF2));
        String subtitle = fitText(GuiTextCache.localized(shortKey), w - 12);
        int subX = x + (w - GuiTextCache.width(this.font, subtitle)) / 2;
        graphics.text(this.font, subtitle, subX, y + 15 + this.font.lineHeight + 3,
                ((int) (alpha * (selected ? 205.0f : 150.0f)) << 24) | (selected ? accent : 0x9AA3B4));

        if (selected) {
            GuiIcons.draw(graphics, GuiIcons.CHECK, x + w - 16, y + DIFF_CARD_HEIGHT - 16,
                    ((int) (alpha * 255.0f) << 24) | accent);
        }
        graphics.pose().popMatrix();
    }

    private void renderReveal(GuiGraphicsExtractor graphics, float alpha, float open, float rise, boolean unlocked) {
        int left = contentLeft();
        int top = revealTop();
        int width = contentWidth();
        int height = contentBottom() - top;
        boolean interactive = unlocked && open > 0.5f && MechanicsClient.canEdit();
        int offset = Math.round(rise);

        if (open > 0.02f) {
            int plateTop = top + offset;
            fillRounded(graphics, left, plateTop, width, height, PANEL_RADIUS,
                    ((int) (alpha * open * 235.0f) << 24) | 0x101A2A);
            fillRoundedOutline(graphics, left, plateTop, width, height, PANEL_RADIUS, 1,
                    ((int) (alpha * open * 120.0f) << 24) | 0x3E506C);
            graphics.text(this.font,
                    fitText(GuiTextCache.localized("gui.smartanimals.page_mechanics"), width - 16),
                    left + 8, plateTop + 6, ((int) (alpha * open * 200.0f) << 24) | 0xA8B2C4);
        }

        boolean adjustable = MechanicsClient.easeAdjustable();

        boolean connected = MechanicsClient.connected();

        String[] hints = connected ? SCOPE_HINTS_CONNECTED : SCOPE_HINTS_OFFLINE;
        int cardWidth = scopeCardWidth();
        int cardHeight = scopeCardHeight();
        for (int i = 0; i < 2; i++) {
            Button card = scopeCards[i];
            if (card == null) {
                continue;
            }
            ClientWidgetCompat.setVisible(card, interactive);

            card.active = interactive && (i == 1 || connected);
            int x = contentLeft() + 8 + i * (cardWidth + CONTROL_GAP);

            int y = (adjustable ? scopeY() : sliderY()) + offset;
            card.setX(x);
            card.setY(y);
            if (open > 0.02f) {
                renderScopeCard(graphics, alpha * open, card, x, y, cardWidth, cardHeight,
                        SCOPE_ACCENTS[i], hints[i], cardLift[i]);
            }
        }
    }

    private void renderScopeCard(GuiGraphicsExtractor graphics, float alpha, Button card,
                                 int x, int y, int w, int h, int accent, String hintKey, UiSpring lift) {
        float hover = card.isHovered() ? 1.0f : 0.0f;
        float focus = card.isFocused() ? 1.0f : 0.0f;
        float risen = clamp01(lift.step(Math.max(hover, focus), pageDeltaTime, CARD_OMEGA, CARD_DAMPING));
        float press = clamp01(widgetPress(card));
        float liftPx = HOVER_LIFT_PX * risen - PRESS_DIP_PX * press;
        float highlight = clamp01(Math.max(risen, press));

        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0f, -liftPx);
        SmoothShapes.dropShadow(graphics, x, y, w, h, PANEL_RADIUS,
                4 + Math.round(2.0f * risen), 0x060A14, (int) (alpha * (84.0f + 48.0f * risen)));
        fillRounded(graphics, x, y, w, h, PANEL_RADIUS,
                ((int) (alpha * 236.0f) << 24) | blendRgb(0x111722, 0x1E2A3A, highlight));
        fillRoundedOutline(graphics, x, y, w, h, PANEL_RADIUS, 1,
                ((int) (alpha * 208.0f) << 24) | blendRgb(0x3A4658, accent, highlight));
        if (focus > 0.02f) {
            renderFocusRing(graphics, x, y, w, h, PANEL_RADIUS, focus, alpha, 2);
        }
        int textLeft = x + 10;
        int room = w - 20;
        int titleY = y + (h - this.font.lineHeight * 2 - 3) / 2;
        graphics.text(this.font, fitText(buttonText(card), room),
                textLeft, titleY, ((int) (alpha * 255.0f) << 24) | 0xE9ECF2);
        graphics.text(this.font,
                fitText(GuiTextCache.localized(hintKey), room),
                textLeft, titleY + this.font.lineHeight + 3,
                ((int) (alpha * 168.0f) << 24) | 0x9AA3B4);
        graphics.pose().popMatrix();
    }

    private void renderNormalNote(GuiGraphicsExtractor graphics, float alpha, float show) {
        renderNote(graphics, alpha, show,
                "gui.smartanimals.difficulty_normal_note",
                "gui.smartanimals.difficulty_normal_unlock_hint");
    }

    private void renderOwnerNote(GuiGraphicsExtractor graphics, float alpha, float show) {
        renderNote(graphics, alpha, show,
                "gui.smartanimals.mechanics_not_owner",
                "gui.smartanimals.mechanics_not_owner_hint");
    }

    private void renderNote(GuiGraphicsExtractor graphics, float alpha, float show,
                            String titleKey, String hintKey) {
        if (show <= 0.02f) {
            return;
        }
        int left = contentLeft();
        int top = revealTop();
        int width = contentWidth();
        int height = Math.min(96, contentBottom() - top);
        fillRounded(graphics, left, top, width, height, PANEL_RADIUS,
                ((int) (alpha * show * 245.0f) << 24) | 0x101A2A);
        fillRoundedOutline(graphics, left, top, width, height, PANEL_RADIUS, 1,
                ((int) (alpha * show * 150.0f) << 24) | 0x3E506C);
        GuiIcons.draw(graphics, GuiIcons.LOCK, left + 12, top + 14,
                ((int) (alpha * show * 220.0f) << 24) | 0xC9A227);
        int textLeft = left + 32;
        int room = width - 44;
        graphics.text(this.font,
                fitText(GuiTextCache.localized(titleKey), room),
                textLeft, top + 14, ((int) (alpha * show * 255.0f) << 24) | 0xE9ECF2);
        graphics.text(this.font,
                fitText(GuiTextCache.localized(hintKey), room),
                textLeft, top + 14 + this.font.lineHeight + 5,
                ((int) (alpha * show * 170.0f) << 24) | 0x9AA3B4);
    }

    private void renderList(GuiGraphicsExtractor graphics, float alpha) {

        if (!MechanicsClient.canEdit() || MechanicsClient.mechanicsLocked()) {
            renderLockNote(graphics, alpha);
            return;
        }
        syncVisible();
        scrollTarget = clampScroll(scrollTarget);
        scroll += (scrollTarget - scroll) * Math.min(1.0f, pageDeltaTime * SCROLL_RATE);
        if (Math.abs(scrollTarget - scroll) < 0.05f) {
            scroll = scrollTarget;
        }
        followFocus();

        long epoch = GuiCacheCore.get().epoch();
        if (progressText == null || progressEpoch != epoch
                || progressCount != visible.size()) {
            progressEpoch = epoch;
            progressCount = visible.size();
            progressText = Component.translatable("gui.smartanimals.mechanics_progress",
                    visible.size(), mechanics.length).getString();
        }
        graphics.text(this.font, progressText,
                contentLeft(), contentTop() + (HEADER_HEIGHT - this.font.lineHeight) / 2,
                ((int) (alpha * 190.0f) << 24) | 0xA8B2C4);

        long tipEpoch = GuiCacheCore.get().epoch();
        if (tipEpoch != tipsEpoch || lockTips.length != mechanics.length) {
            tipsEpoch = tipEpoch;
            lockTips = new Tooltip[mechanics.length];
        }

        int left = contentLeft();
        int width = rowWidth();
        int top = rowsTop();
        int bottom = viewportBottom();

        if (visible.isEmpty()) {
            renderEmpty(graphics, alpha, left, top, width, bottom);
            return;
        }

        graphics.enableScissor(left, top, contentRight(), bottom);
        for (int slot = 0; slot < visible.size(); slot++) {
            int index = visible.get(slot);
            int y = top + Math.round(slot * ROW_PITCH - scroll);
            if (y + BUTTON_HEIGHT < top || y > bottom) {
                ClientWidgetCompat.setVisible(switches[index], false);
                continue;
            }
            renderRow(graphics, alpha, index, mechanics[index], switches[index], left, y, width);
        }
        graphics.disableScissor();

        renderScrollbar(graphics, alpha, top, bottom);
    }

    private void syncVisible() {

        long revision = MechanicsClient.revision();
        if (revision == visibleRevision) {
            return;
        }
        visibleRevision = revision;
        visible.clear();
        for (int i = 0; i < mechanics.length; i++) {
            if (MechanicsClient.isDiscovered(mechanics[i].id())) {
                visible.add(i);
            } else {
                ClientWidgetCompat.setVisible(switches[i], false);
                switches[i].active = false;
            }
        }
    }

    private void renderLockNote(GuiGraphicsExtractor graphics, float alpha) {
        int left = contentLeft();
        int top = rowsTop();
        int width = contentWidth();
        int bottom = viewportBottom();
        int height = Math.min(96, bottom - top);
        int boxTop = top + Math.max(0, (bottom - top - height) / 3);
        fillRounded(graphics, left, boxTop, width, height, PANEL_RADIUS,
                ((int) (alpha * 245.0f) << 24) | 0x101A2A);
        fillRoundedOutline(graphics, left, boxTop, width, height, PANEL_RADIUS, 1,
                ((int) (alpha * 150.0f) << 24) | 0x3E506C);
        GuiIcons.draw(graphics, GuiIcons.LOCK, left + 12, boxTop + 14,
                ((int) (alpha * 220.0f) << 24) | 0xC9A227);
        int textLeft = left + 32;
        int room = width - 44;
        boolean ownerLocked = !MechanicsClient.canEdit();
        graphics.text(this.font,
                fitText(GuiTextCache.localized(ownerLocked
                        ? "gui.smartanimals.mechanics_not_owner"
                        : "gui.smartanimals.difficulty_normal_note"), room),
                textLeft, boxTop + 14, ((int) (alpha * 255.0f) << 24) | 0xE9ECF2);
        graphics.text(this.font,
                fitText(GuiTextCache.localized(ownerLocked
                        ? "gui.smartanimals.mechanics_not_owner_hint"
                        : "gui.smartanimals.difficulty_normal_unlock_hint"), room),
                textLeft, boxTop + 14 + this.font.lineHeight + 5,
                ((int) (alpha * 170.0f) << 24) | 0x9AA3B4);
    }

    private void renderEmpty(GuiGraphicsExtractor graphics, float alpha,
                             int left, int top, int width, int bottom) {
        int boxHeight = Math.min(72, bottom - top);
        int boxTop = top + Math.max(0, (bottom - top - boxHeight) / 3);
        renderSectionBox(graphics, left, boxTop, width, boxHeight,
                GuiTextCache.localized("gui.smartanimals.mechanics_empty"), alpha);
        graphics.text(this.font,
                fitText(GuiTextCache.localized("gui.smartanimals.mechanics_empty_hint"),
                        width - 12),
                left + 6, boxTop + 4 + this.font.lineHeight + 6,
                ((int) (alpha * 168.0f) << 24) | 0x9AA3B4);
    }

    private void renderRow(GuiGraphicsExtractor graphics, float alpha, int mi, Mechanic mechanic,
                           ToggleSwitchWidget widget, int left, int y, int width) {
        boolean paid = mechanic.kind() != Mechanic.Kind.LETHAL
                || MechanicsClient.isDeathUnlocked(mechanic.id());

        boolean switchable = mechanic.switchable() && paid;

        float hover = switchable && widget.isHovered() ? 1.0f : 0.0f;
        float focus = switchable && widget.isFocused() ? 1.0f : 0.0f;
        float highlight = clamp01(Math.max(hover, focus));
        SmoothShapes.dropShadow(graphics, left, y, width, BUTTON_HEIGHT, BUTTON_RADIUS,
                3 + Math.round(2.0f * highlight), 0x060A14,
                (int) (alpha * (switchable ? 92.0f + 40.0f * highlight : 60.0f)));
        int plate = switchable
                ? blendRgb(0x111722, 0x1E2A3A, highlight)
                : blendRgb(0x0E141F, 0x161F2E, highlight * 0.5f);
        fillRounded(graphics, left, y, width, BUTTON_HEIGHT, BUTTON_RADIUS,
                ((int) (alpha * 236.0f) << 24) | plate);
        int edge = switchable
                ? blendRgb(0x3A4658, 0x6E93BC, highlight)
                : blendRgb(0x2A3240, 0x3A4658, highlight * 0.5f);
        fillRoundedOutline(graphics, left, y, width, BUTTON_HEIGHT, BUTTON_RADIUS, 1,
                ((int) (alpha * (switchable ? 208.0f : 140.0f)) << 24) | edge);

        int textLeft = left + 10;
        int rightEdge = left + width - 8;
        String label = GuiTextCache.localized(mechanic.titleKey());

        if (switchable) {
            widget.active = true;
            ClientWidgetCompat.setVisible(widget, true);
            widget.setX(rightEdge - ToggleSwitchWidget.WIDTH);
            widget.setY(y + (BUTTON_HEIGHT - ToggleSwitchWidget.HEIGHT) / 2);
            widget.setPageAlpha(alpha);
            rightEdge -= ToggleSwitchWidget.WIDTH + 6;
        } else {
            widget.active = false;
            ClientWidgetCompat.setVisible(widget, false);
            rightEdge -= GuiIcons.SIZE;
            GuiIcons.draw(graphics, GuiIcons.LOCK, rightEdge,
                    y + (BUTTON_HEIGHT - GuiIcons.SIZE) / 2,
                    ((int) (alpha * 205.0f) << 24) | 0x9AA3B4);
            rightEdge -= 6;
            String hintKey = !mechanic.switchable()
                    ? "gui.smartanimals.mechanics_piglin_hint"
                    : "gui.smartanimals.mechanics_lethal_hint";
            Tooltip tip = lockTips[mi];
            if (tip == null) {
                tip = Tooltip.create(Component.translatable(
                        hintKey, Component.translatable(mechanic.hintKey())));
                lockTips[mi] = tip;
            }
            widget.setTooltip(tip);
        }

        graphics.text(this.font,
                fitText(label, Math.max(0, rightEdge - textLeft)),
                textLeft, y + (BUTTON_HEIGHT - this.font.lineHeight) / 2,
                ((int) (alpha * (switchable ? 255.0f : 210.0f)) << 24) | (switchable ? 0xE9ECF2 : 0x9AA3B4));
    }

    private void followFocus() {
        for (int slot = 0; slot < visible.size(); slot++) {
            int index = visible.get(slot);
            if (!switches[index].isFocused()) {
                continue;
            }
            float rowTop = slot * ROW_PITCH;
            if (rowTop < scrollTarget) {
                scrollTarget = clampScroll(rowTop);
            } else if (rowTop + BUTTON_HEIGHT > scrollTarget + (viewportBottom() - rowsTop())) {
                scrollTarget = clampScroll(rowTop + BUTTON_HEIGHT - (viewportBottom() - rowsTop()));
            }
            return;
        }
    }

    private void renderScrollbar(GuiGraphicsExtractor graphics, float alpha, int top, int bottom) {
        float max = maxScroll();
        if (max <= 0.0f) {
            return;
        }
        int trackX = contentRight() - SCROLLBAR_WIDTH;
        int trackHeight = bottom - top;
        fillRounded(graphics, trackX, top, SCROLLBAR_WIDTH, trackHeight, 1,
                ((int) (alpha * 46.0f) << 24) | 0x8FA3C0);
        int knobHeight = Math.max(12, Math.round(trackHeight * (trackHeight / (float) (visible.size() * ROW_PITCH))));
        int knobY = top + Math.round((trackHeight - knobHeight) * (scroll / max));
        fillRounded(graphics, trackX, knobY, SCROLLBAR_WIDTH, knobHeight, 1,
                ((int) (alpha * 150.0f) << 24) | 0xAFC4E0);
    }
}