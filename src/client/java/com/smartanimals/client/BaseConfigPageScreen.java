package com.smartanimals.client;

import com.smartanimals.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public abstract class BaseConfigPageScreen extends ClientScreenCompat {

    protected final SmartAnimalsConfigScreen parent;

    protected final SmartAnimalsClientConfig clientConfig;

    protected boolean showBackButton = true;

    private final Map<AbstractWidget, WidgetMotion> motion = new IdentityHashMap<>();

    private static final class WidgetMotion {
        final UiSpring hover = new UiSpring(0.0f);
        final UiSpring press = new UiSpring(0.0f);
        final UiSpring focus = new UiSpring(0.0f);
    }

    private static final class ButtonLabel {
        Component message;
        String text;

        int room = -1;
        long epoch = -1L;
        Component fitted;
    }

    private final Map<Button, ButtonLabel> buttonLabels = new IdentityHashMap<>();
    private long buttonLabelsEpoch = -1L;

    private WidgetMotion motionOf(AbstractWidget widget) {
        return motion.computeIfAbsent(widget, key -> new WidgetMotion());
    }

    private final QuickCardDrawer drawer = new QuickCardDrawer();

    private Button drawerButton;

    private static final long APPLY_SWEEP_MS = 620L;

    private static final float PAGE_EASE_RATE = 2.4f;
    protected static final float PAGE_RISE_PX = 9.0f;

    protected static final float ITEM_RISE_PX = 3.0f;

    protected static final int STAGGER_MAX_STEPS = 5;
    protected static final float STAGGER_STEP = 0.05f;
    protected static final float STAGGER_WINDOW = 0.42f;

    protected static final float HOVER_LIFT_PX = 2.0f;
    protected static final float PRESS_DIP_PX = 3.0f;

    private static final float HOVER_OMEGA = 32.0f;
    private static final float HOVER_DAMPING = 0.42f;

    private static final float PRESS_OMEGA = 48.0f;
    private static final float PRESS_DAMPING = 0.38f;

    protected static final float FOCUS_OMEGA = 26.0f;
    protected static final float FOCUS_DAMPING = 0.55f;

    protected float animationProgress = 0f;
    protected float pageDeltaTime = 0.016f;
    private long lastNanos;

    private int sectionCursor;

    protected static final int PANEL_INSET = 16;
    protected static final int TITLE_Y = 22;
    protected static final int CONTENT_TOP = 44;
    protected static final int FOOTER_TOP = 32;
    protected static final int SECTION_GAP = 12;
    protected static final int CONTROL_GAP = 6;
    protected static final int CARD_GAP = 10;
    protected static final int FOOTER_GAP = 8;

    protected static final int GAP = CONTROL_GAP;

    protected static final int PANEL_RADIUS = 7;

    protected static final int BUTTON_RADIUS = 3;

    protected static final int BUTTON_HEIGHT = 22;

    private static final int DRAWER_TRIGGER_W = BUTTON_HEIGHT;

    protected static final int SMALL_BUTTON_WIDTH = 96;
    protected static final int MEDIUM_BUTTON_WIDTH = 120;

    protected final List<AbstractWidget> pageWidgets = new ArrayList<>();

    protected Button applyButton;
    private long appliedAtMillis;

    protected SmartAnimalsConfigScreen getEffectiveParent() {
        if (parent != null) return parent;
        return (SmartAnimalsConfigScreen) this;
    }

    protected BaseConfigPageScreen(SmartAnimalsConfigScreen parent, Component title) {
        super(title);
        this.parent = parent;
        this.clientConfig = SmartAnimalsClientConfig.getInstance();
        this.lastNanos = System.nanoTime();
    }

    protected final int contentTop() { return CONTENT_TOP; }
    protected final int contentBottom() { return height - FOOTER_TOP - FOOTER_GAP; }
    protected final int footerTop() { return height - FOOTER_TOP; }
    protected final int contentLeft() { return PANEL_INSET; }
    protected final int contentRight() { return width - PANEL_INSET; }
    protected final int contentWidth() { return width - 2 * PANEL_INSET; }

    protected final int centerX(int bw) { return contentLeft() + (contentWidth() - bw) / 2; }

    protected final Button addFooterButton(int rightEdgeX, int bw, int bh,
                                           Component message, Button.OnPress onPress) {
        return addPageButton(rightEdgeX - bw, footerTop(), bw, bh, message, onPress);
    }

    protected static final int BACK_X = PANEL_INSET;
    protected static final int BACK_Y = 12;

    @Override
    protected void init() {
        super.init();
        this.pageWidgets.clear();
        this.motion.clear();

        this.buttonLabels.clear();

        if (showBackButton) {
            addPageButton(BACK_X, BACK_Y, SMALL_BUTTON_WIDTH, BUTTON_HEIGHT,
                    Component.translatable("gui.smartanimals.back"),
                    button -> onBackPressed());
        }

        createPageButtons();

        QuickCardDrawer.Plan plan = drawerPlan();
        this.drawer.setStops(plan.stops());
        this.drawer.setHighlight(plan.here());
        if (!plan.stops().isEmpty()) {
            this.drawerButton = addPageButton(width - PANEL_INSET - DRAWER_TRIGGER_W, BACK_Y,
                    DRAWER_TRIGGER_W, BUTTON_HEIGHT, Component.empty(),
                    button -> this.drawer.toggle());
        }
    }

    protected QuickCardDrawer.Plan drawerPlan() {
        return getEffectiveParent().drawerPlanFor(this);
    }

    protected int drawerIndex() {
        return -1;
    }

    void restartEntrance() {
        this.animationProgress = 0.0f;
    }

    protected abstract void createPageButtons();

    protected abstract void renderPageContent(
            GuiGraphicsExtractor graphics,
            float alpha,
            float animationProgress,
            int mouseX, int mouseY,
            float partialTick
    );

    protected void onBackPressed() {
        playClickSound();
        this.minecraft.setScreenAndShow(parent);
    }

    @Override
    public void onClose() {
        if (parent != null) {
            playClickSound();
            this.minecraft.setScreenAndShow(parent);
        } else {
            super.onClose();
        }
    }

    public void extractRenderState(GuiGraphicsExtractor graphics) {
        this.extractRenderState(
                graphics,
                ClientWidgetCompat.mouseX(),
                ClientWidgetCompat.mouseY(),
                0.0f
        );
    }

    public void extractRenderState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        long now = System.nanoTime();
        float deltaTime = Math.min(0.05f, Math.max(0.0f, (now - lastNanos) / 1_000_000_000.0f));
        lastNanos = now;

        animationProgress = Math.min(animationProgress + deltaTime * PAGE_EASE_RATE, 1f);
        this.pageDeltaTime = deltaTime;

        float alpha = animationProgress >= 1.0f ? 1.0f : easeOutCubic(animationProgress);

        renderBlackFrame(graphics);

        this.sectionCursor = 0;

        int headerRight = width - PANEL_INSET
                - (this.drawerButton == null ? 0 : DRAWER_TRIGGER_W + 8);
        int titleLeft = contentLeft() + (showBackButton ? SMALL_BUTTON_WIDTH + 8 : 0);
        int titleCenter = (titleLeft + headerRight) / 2;

        float titleIn = clamp01(animationProgress * 2.6f);
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0f, PAGE_RISE_PX * (1.0f - easeOutBack(titleIn)));
        String fittedTitle = fitText(resolvedTitle(), Math.max(0, headerRight - titleLeft));
        graphics.text(this.font, fittedTitle,
                titleCenter - GuiTextCache.width(this.font, fittedTitle) / 2, TITLE_Y,
                (int) (titleIn * 255) << 24 | 0xE8ECF4, false);
        graphics.pose().popMatrix();

        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0f, PAGE_RISE_PX * (1.0f - easeOutBack(alpha)));
        renderPageContent(graphics, alpha, animationProgress, mouseX, mouseY, partialTick);

        beginWidgetClip(graphics);
        renderWidgets(graphics, mouseX, mouseY, partialTick, deltaTime, alpha);
        endWidgetClip(graphics);

        this.drawer.render(graphics, this.font, mouseX, mouseY,
                width - PANEL_INSET, BACK_Y + BUTTON_HEIGHT + 6, alpha);
        graphics.pose().popMatrix();
    }

    private void renderWidgets(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                               float partialTick, float deltaTime, float alpha) {
        for (int i = 0; i < pageWidgets.size(); i++) {
            AbstractWidget widget = pageWidgets.get(i);
            WidgetMotion widgetMotion = motionOf(widget);
            float hover = widgetMotion.hover
                    .step(widget.isHovered() ? 1.0f : 0.0f, deltaTime, HOVER_OMEGA, HOVER_DAMPING);
            float press = widgetMotion.press
                    .step(0.0f, deltaTime, PRESS_OMEGA, PRESS_DAMPING);
            float focus = widgetMotion.focus.step(widget.isFocused() ? 1.0f : 0.0f,
                    deltaTime, FOCUS_OMEGA, FOCUS_DAMPING);

            if (widget instanceof Button && ownsFullPlate(widget)) {
                continue;
            }

            boolean unclip = clipEngaged && !widgetClipped(widget);
            if (unclip) {
                graphics.disableScissor();
            }

            boolean ringed = focus > 0.02f && !ownsFocusRing(widget)
                    && !(widget instanceof SmoothSliderWidget);
            float lift = widgetLift(widget, hover, press, focus);
            float itemProgress = clamp01(
                    (animationProgress - Math.min(i, STAGGER_MAX_STEPS) * STAGGER_STEP)
                            / STAGGER_WINDOW);
            float itemOffset = ITEM_RISE_PX * (1.0f - easeOutBack(itemProgress));

            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0f, itemOffset);

            if (!(widget instanceof Button)) {
                ClientWidgetCompat.extractRenderState(
                        widget, graphics, mouseX, mouseY, partialTick);
                if (ringed) {
                    renderFocusRing(graphics, widget.getX(), widget.getY(),
                            widget.getWidth(), widget.getHeight(), BUTTON_RADIUS, focus, alpha, 1);
                }
            }
            float highlight = clamp01(Math.max(hover, Math.max(press, focus)));
            if (widget instanceof Button button && !ownsFullPlate(button)) {
                int left = widget.getX();
                int top = widget.getY();
                int right = left + widget.getWidth();
                int bottom = top + widget.getHeight();
                int base = blendRgb(0x111722, 0x1E2A3A, highlight);
                int bw = right - left;
                int bh = bottom - top;

                float risen = Math.max(0.0f, lift);
                graphics.pose().translate(0.0f, -lift);
                SmoothShapes.dropShadow(graphics, left, top, bw, bh,
                        BUTTON_RADIUS, 3 + Math.round(2.0f * clamp01(risen)), 0x060A14,
                        (int) (alpha * (92.0f + 40.0f * clamp01(risen))));
                fillRounded(graphics, left, top, bw, bh, BUTTON_RADIUS,
                        ((int) (alpha * 236.0f) << 24) | base);
                int border = blendRgb(0x3A4658, 0x6E93BC, highlight);
                fillRoundedOutline(graphics, left, top, bw, bh, BUTTON_RADIUS, 1,
                        ((int) (alpha * 208.0f) << 24) | border);
                if (ringed) {
                    renderFocusRing(graphics, left, top, bw, bh, BUTTON_RADIUS, focus, alpha, 1);
                }
                int textColor = widget.isActive()
                        ? ((int) (alpha * 255.0f) << 24) | 0xE9ECF2
                        : ((int) (alpha * 150.0f) << 24) | 0x8C8FA0;
                graphics.centeredText(this.font,
                        fittedLabel(button, bw - 8),
                        left + widget.getWidth() / 2,
                        top + (widget.getHeight() - this.font.lineHeight) / 2,
                        textColor);
                renderWidgetOverlay(graphics, button, left, top, right, bottom,
                        alpha, highlight);
            }
            if (unclip) {
                graphics.enableScissor(clipLeft, clipTop, clipRight, clipBottom);
            }
            graphics.pose().popMatrix();
        }
    }

    protected void beginWidgetClip(GuiGraphicsExtractor graphics) {
    }

    protected void endWidgetClip(GuiGraphicsExtractor graphics) {
    }

    private int clipLeft, clipTop, clipRight, clipBottom;
    private boolean clipEngaged;

    protected final void engageWidgetClip(GuiGraphicsExtractor graphics,
                                          int left, int top, int right, int bottom) {
        clipLeft = left;
        clipTop = top;
        clipRight = right;
        clipBottom = bottom;
        clipEngaged = true;
        graphics.enableScissor(left, top, right, bottom);
    }

    protected final void releaseWidgetClip(GuiGraphicsExtractor graphics) {
        clipEngaged = false;
        graphics.disableScissor();
    }

    protected boolean widgetClipped(AbstractWidget widget) {
        return true;
    }

    protected void renderFocusRing(GuiGraphicsExtractor graphics, int left, int top,
                                   int width, int height, int radius,
                                   float focus, float alpha, int thickness) {
        SmoothShapes.focusRing(graphics, left, top, width, height, radius,
                focus, alpha, thickness);
    }

    protected boolean ownsFocusRing(AbstractWidget widget) {
        return false;
    }

    protected boolean ownsFullPlate(AbstractWidget widget) {
        return false;
    }

    protected float widgetLift(AbstractWidget widget, float hover, float press, float focus) {
        return HOVER_LIFT_PX * Math.max(hover, focus) - PRESS_DIP_PX * press;
    }

    protected float widgetPress(AbstractWidget widget) {
        WidgetMotion widgetMotion = motion.get(widget);
        return widgetMotion == null ? 0.0f : widgetMotion.press.value;
    }

    protected void renderWidgetOverlay(
            GuiGraphicsExtractor graphics,
            Button button,
            int left, int top, int right, int bottom,
            float alpha, float highlight
    ) {
        if (button == this.drawerButton) {
            renderDrawerGlyph(graphics, left, top, right, bottom, alpha, highlight);
            return;
        }
        if (button != applyButton || appliedAtMillis == 0L) {
            return;
        }
        float progress = clamp01((System.currentTimeMillis() - appliedAtMillis) / (float) APPLY_SWEEP_MS);
        if (progress >= 1.0f) {
            appliedAtMillis = 0L;
            return;
        }

        float settle = easeOutCubic(progress);
        int gap = 1 + Math.round((1.0f - settle) * 4.0f);
        int ringAlpha = (int) (alpha * 210.0f * (1.0f - progress));
        fillRoundedOutline(graphics, left - gap, top - gap,
                right - left + gap * 2, bottom - top + gap * 2,
                BUTTON_RADIUS + gap, 1, (ringAlpha << 24) | 0x8ED6A5);
    }

    private void renderDrawerGlyph(GuiGraphicsExtractor graphics, int left, int top,
                                   int right, int bottom, float alpha, float highlight) {
        int rgb = blendRgb(0x9AA6B8, 0xE8F0FB, highlight);
        GuiIcons.drawCentered(graphics, GuiIcons.STACK, left, top,
                right - left, bottom - top, ((int) (alpha * 255.0f) << 24) | rgb);
        if (this.drawer.isOpen()) {
            int dot = blendRgb(0x6A9FD8, 0x9CC8FF, highlight);
            fillRounded(graphics, right - 6, top + 3, 3, 3, 1,
                    ((int) (alpha * 232.0f) << 24) | dot);
        }
    }

    protected void markApplied() {
        appliedAtMillis = System.currentTimeMillis();
    }

    protected static void fillRounded(
            GuiGraphicsExtractor graphics,
            int x, int y, int w, int h, int radius, int color
    ) {
        SmoothShapes.roundedRect(graphics, x, y, w, h, radius, color);
    }

    protected static void fillRoundedOutline(
            GuiGraphicsExtractor graphics,
            int x, int y, int w, int h, int radius, int thickness, int color
    ) {
        SmoothShapes.roundedOutline(graphics, x, y, w, h, radius, true, true, thickness, color);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isMouseOver) {

        if (this.drawer.mouseClicked(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, isMouseOver);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.drawer.mouseDragged(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.drawer.mouseReleased(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseReleased(event);
    }

    protected Button addPageButton(
            int x, int y, int width, int height,
            Component message,
            Button.OnPress onPress
    ) {
        Button btn = Button.builder(message, button -> {
            playClickSound();

            motionOf(button).press.snap(1.0f);
            onPress.onPress(button);
        })
        .pos(x, y)
        .size(width, height)
        .build();

        pageWidgets.add(btn);
        this.addRenderableWidget(btn);
        return btn;
    }

    protected <T extends AbstractWidget> T addPageWidget(T widget) {
        pageWidgets.add(widget);
        this.addRenderableWidget(widget);
        return widget;
    }

    protected void playClickSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(ModSounds.UI_CLICK, 0.5f, 1.0f);
        }
    }

    private static final int KEY_TAB = 258;
    private static final int KEY_RIGHT = 262;
    private static final int KEY_LEFT = 263;
    private static final int KEY_DOWN = 264;
    private static final int KEY_UP = 265;

    private static final float CROSS_PENALTY = 2.5f;

    @Override
    public boolean keyPressed(KeyEvent event) {

        if (this.drawer.keyPressed(event)) {
            return true;
        }
        if (event.key() == KEY_TAB) {
            return cyclePageFocus((event.modifiers() & 0x0001) == 0);
        }
        if (super.keyPressed(event)) {
            return true;
        }
        return switch (event.key()) {
            case KEY_LEFT -> moveFocus(-1, 0);
            case KEY_RIGHT -> moveFocus(1, 0);
            case KEY_UP -> moveFocus(0, -1);
            case KEY_DOWN -> moveFocus(0, 1);
            default -> false;
        };
    }

    private List<AbstractWidget> focusStops() {
        List<AbstractWidget> stops = new ArrayList<>(pageWidgets.size());
        for (AbstractWidget widget : pageWidgets) {
            if (widget.isActive() && ClientWidgetCompat.isVisible(widget)) {
                stops.add(widget);
            }
        }
        return stops;
    }

    private boolean cyclePageFocus(boolean forward) {
        List<AbstractWidget> stops = focusStops();
        if (stops.isEmpty()) {
            return false;
        }
        int index = stops.indexOf(this.getFocused());
        int next = index < 0
                ? (forward ? 0 : stops.size() - 1)
                : Math.floorMod(index + (forward ? 1 : -1), stops.size());
        return focusOn(stops.get(next));
    }

    private boolean moveFocus(int alongX, int alongY) {
        List<AbstractWidget> stops = focusStops();
        if (stops.isEmpty()) {
            return false;
        }
        AbstractWidget current = null;
        if (this.getFocused() instanceof AbstractWidget widget && stops.contains(widget)) {
            current = widget;
        }
        if (current == null) {
            return focusOn(stops.get(0));
        }
        int fromX = current.getX() + current.getWidth() / 2;
        int fromY = current.getY() + current.getHeight() / 2;
        AbstractWidget best = null;
        float bestScore = Float.MAX_VALUE;
        for (AbstractWidget stop : stops) {
            if (stop == current) {
                continue;
            }
            float vx = stop.getX() + stop.getWidth() / 2.0f - fromX;
            float vy = stop.getY() + stop.getHeight() / 2.0f - fromY;
            float along = alongX != 0 ? vx * alongX : vy * alongY;
            if (along <= 0.0f) {
                continue;
            }
            float cross = alongX != 0 ? Math.abs(vy) : Math.abs(vx);
            float score = along + cross * CROSS_PENALTY;
            if (score < bestScore) {
                bestScore = score;
                best = stop;
            }
        }
        return best != null && focusOn(best);
    }

    private boolean focusOn(AbstractWidget widget) {
        this.setFocused(widget);
        return true;
    }

    protected void renderBlackFrame(GuiGraphicsExtractor graphics) {

        SmoothShapes.roundedOutline(graphics, 0, 0, width, height, FRAME_RADIUS,
                true, true, 2, 0xA60B1018);
    }

    private static final int FRAME_RADIUS = 7;

    protected void renderSectionBox(
            GuiGraphicsExtractor graphics,
            int x, int y, int w, int h,
            String title,
            float alpha
    ) {

        int slot = this.sectionCursor++;
        float reveal = clamp01(
                (animationProgress - Math.min(slot, STAGGER_MAX_STEPS) * STAGGER_STEP)
                        / STAGGER_WINDOW);
        float in = easeOutBack(reveal);
        float fade = clamp01(reveal * 1.35f);
        if (fade <= 0.004f) {
            return;
        }

        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0f, ITEM_RISE_PX * (1.0f - in));

        int alpha255 = (int) (alpha * 255 * fade);
        int borderColor = ((int) (alpha * 104 * fade) << 24) | 0x3E506C;
        int titleColor = (alpha255 << 24) | 0xD8DCE5;

        fillRounded(graphics, x, y, w, h, PANEL_RADIUS,
                ((int) (alpha * 245 * fade) << 24) | 0x101A2A);
        fillRoundedOutline(graphics, x, y, w, h, PANEL_RADIUS, 1, borderColor);

        graphics.text(this.font, fitText(title, w - 12),
                x + 6, y + 4, titleColor, false);
        graphics.pose().popMatrix();
    }

    private Component fittedLabel(Button button, int room) {
        long epoch = GuiCacheCore.get().epoch();
        ButtonLabel label = buttonLabel(button);
        if (label.fitted == null || label.room != room || label.epoch != epoch) {
            label.fitted = GuiTextCache.fittedComponent(this.font, label.text, room);
            label.room = room;
            label.epoch = epoch;
        }
        return label.fitted;
    }

    protected String buttonText(Button button) {
        return buttonLabel(button).text;
    }

    private ButtonLabel buttonLabel(Button button) {
        long epoch = GuiCacheCore.get().epoch();
        if (epoch != buttonLabelsEpoch) {
            buttonLabels.clear();
            buttonLabelsEpoch = epoch;
        }
        Component message = button.getMessage();
        ButtonLabel label = buttonLabels.get(button);
        if (label == null || label.message != message) {
            label = new ButtonLabel();
            label.message = message;
            label.text = message.getString();
            buttonLabels.put(button, label);
        }
        return label;
    }

    protected String fitText(String text, int maxWidth) {
        return GuiTextCache.fit(this.font, text, maxWidth);
    }

    private String resolvedTitle;
    private long resolvedTitleEpoch = -1L;

    private String resolvedTitle() {
        long epoch = GuiCacheCore.get().epoch();
        if (resolvedTitle == null || resolvedTitleEpoch != epoch) {
            resolvedTitle = this.title.getString();
            resolvedTitleEpoch = epoch;
        }
        return resolvedTitle;
    }

    protected static int blendRgb(int first, int second, float amount) {
        float t = clamp01(amount);
        int red = (int) (((first >> 16) & 0xFF) + (((second >> 16) & 0xFF) - ((first >> 16) & 0xFF)) * t);
        int green = (int) (((first >> 8) & 0xFF) + (((second >> 8) & 0xFF) - ((first >> 8) & 0xFF)) * t);
        int blue = (int) ((first & 0xFF) + ((second & 0xFF) - (first & 0xFF)) * t);
        return (red << 16) | (green << 8) | blue;
    }

    private float easeOutCubic(float t) {
        return 1 - (float) Math.pow(1 - t, 3);
    }

    protected static float easeOutBack(float t) {
        float c1 = 1.70158f;
        float u = clamp01(t) - 1.0f;
        return 1.0f + (c1 + 1.0f) * u * u * u + c1 * u * u;
    }

    protected static float clamp01(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    protected static boolean isInsideRounded(int mx, int my, int x, int y, int w, int h, int radius) {
        if (mx < x || mx >= x + w || my < y || my >= y + h) {
            return false;
        }
        if (radius <= 0) {
            return true;
        }

        if (mx < x + radius && my < y + radius) {
            int cx = x + radius;
            int cy = y + radius;
            int dx = mx - cx;
            int dy = my - cy;
            return dx * dx + dy * dy <= radius * radius;
        }

        if (mx >= x + w - radius && my < y + radius) {
            int cx = x + w - radius - 1;
            int cy = y + radius;
            int dx = mx - cx;
            int dy = my - cy;
            return dx * dx + dy * dy <= radius * radius;
        }

        if (mx < x + radius && my >= y + h - radius) {
            int cx = x + radius;
            int cy = y + h - radius - 1;
            int dx = mx - cx;
            int dy = my - cy;
            return dx * dx + dy * dy <= radius * radius;
        }

        if (mx >= x + w - radius && my >= y + h - radius) {
            int cx = x + w - radius - 1;
            int cy = y + h - radius - 1;
            int dx = mx - cx;
            int dy = my - cy;
            return dx * dx + dy * dy <= radius * radius;
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

   protected static int switchTop(int rowTop) {
      return rowTop + (BUTTON_HEIGHT - ToggleSwitchWidget.HEIGHT) / 2;
   }

   protected ToggleSwitchWidget addSwitch(int x, int y, Component name, Supplier<Boolean> getter, Runnable onToggle) {
      ToggleSwitchWidget widget = new ToggleSwitchWidget(x, y, name, getter, () -> {
         playClickSound();
         onToggle.run();
      });
      return addPageWidget(widget);
   }
}
