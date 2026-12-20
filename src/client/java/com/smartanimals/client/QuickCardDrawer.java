package com.smartanimals.client;

import com.smartanimals.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.sdl.SDLMouse.SDL_BUTTON_LEFT;

public final class QuickCardDrawer {

    public record Stop(String label, int accent, boolean enabled, Runnable action) {
    }

    public record Plan(List<Stop> stops, int here) {
        public static final Plan EMPTY = new Plan(List.of(), -1);
    }

    public static final int CARD_WIDTH = 124;
    public static final int CARD_HEIGHT = 24;

    private static final int CARD_GAP = 5;
    private static final int CARD_RADIUS = 3;

    private static final int TRAVEL_PX = 190;

    private static final int STAGGER_MS = 48;

    private static final int CLOSE_STAGGER_MS = 26;

    private static final float SLIDE_OMEGA = 23.0f;
    private static final float SLIDE_DAMPING = 0.52f;

    private static final float HOVER_OMEGA = 33.0f;
    private static final float HOVER_DAMPING = 0.42f;
    private static final float PRESS_OMEGA = 48.0f;
    private static final float PRESS_DAMPING = 0.38f;
    private static final float FOCUS_OMEGA = 26.0f;
    private static final float FOCUS_DAMPING = 0.55f;

    private static final float HOLD_OMEGA = 30.0f;
    private static final float HOLD_DAMPING = 0.62f;

    private static final float LEAN_PX = 3.0f;
    private static final float DIP_PX = 2.0f;

    private static final int GRAB_SLOP_PX = 4;

    private static final int EDGE_MARGIN = 6;

    private static final int PLATE = 0x111722;
    private static final int PLATE_LIT = 0x1E2A3A;
    private static final int FRAME = 0x3A4658;
    private static final int FRAME_LIT = 0x6E93BC;
    private static final int TEXT = 0xE9ECF2;
    private static final int TEXT_DIM = 0xAEB5C2;
    private static final int TEXT_DEAD = 0x5F6878;
    private static final int SHADOW = 0x060A14;

    private static final int KEY_ESCAPE = 256;
    private static final int KEY_ENTER = 257;
    private static final int KEY_SPACE = 32;
    private static final int KEY_TAB = 258;
    private static final int KEY_LEFT = 263;
    private static final int KEY_RIGHT = 262;
    private static final int KEY_UP = 265;
    private static final int KEY_DOWN = 264;
    private static final int SHIFT_FLAG = 0x0001;

    private final List<Stop> stops = new ArrayList<>();
    private final List<UiSpring> slide = new ArrayList<>();
    private final List<UiSpring> lean = new ArrayList<>();
    private final List<UiSpring> press = new ArrayList<>();
    private final List<UiSpring> focus = new ArrayList<>();

    private final List<int[]> slots = new ArrayList<>();

    private final List<int[]> plates = new ArrayList<>();

    private int slotAnchorRight = Integer.MIN_VALUE;
    private int slotAnchorTop;
    private int slotPosX;
    private int slotPosY;
    private int slotScreenW;
    private int slotScreenH;
    private int slotStopCount = -1;
    private boolean slotPlaced;

    private final UiSpring hold = new UiSpring(0.0f);

    private boolean open;
    private boolean settled = true;
    private long phaseMs;
    private long lastNanos = System.nanoTime();
    private int cursor = -1;
    private int highlight = -1;
    private int anchorRight;
    private int anchorTop;

    private int posX;
    private int posY;
    private boolean placed;
    private int screenW = 427;
    private int screenH = 240;

    private int grab = -1;
    private double grabX;
    private double grabY;
    private int posAtGrabX;
    private int posAtGrabY;

    private boolean moved;

    private static boolean stackOpen;

    static void resetStackOpen() {
        stackOpen = false;
    }

    public QuickCardDrawer() {
        SmartAnimalsClientConfig config = SmartAnimalsClientConfig.getInstance();
        int x = config.getDrawerX();
        int y = config.getDrawerY();
        if (x >= 0 && y >= 0) {
            this.posX = x;
            this.posY = y;
            this.placed = true;
        }
        this.open = stackOpen;
        this.settled = false;
        this.phaseMs = System.currentTimeMillis();
    }

    public boolean isOpen() {
        return this.open;
    }

    public void toggle() {
        this.setOpen(!this.open);
    }

    public void close() {
        this.setOpen(false);
    }

    public void setOpen(boolean toOpen) {
        if (this.open == toOpen) {
            return;
        }
        this.open = toOpen;
        stackOpen = toOpen;
        this.settled = false;
        this.phaseMs = System.currentTimeMillis();
        if (!toOpen) {
            this.cursor = -1;
        }

        this.grab = -1;
        this.moved = false;
    }

    public void setHighlight(int index) {
        this.highlight = index;
    }

    public void setStops(List<Stop> newStops) {
        if (sameStops(newStops)) {
            return;
        }
        this.stops.clear();
        this.stops.addAll(newStops);
        fit(this.slide, newStops.size(), 1.0f);
        fit(this.lean, newStops.size(), 0.0f);
        fit(this.press, newStops.size(), 0.0f);
        fit(this.focus, newStops.size(), 0.0f);
        if (this.cursor >= this.stops.size()) {
            this.cursor = this.stops.size() - 1;
        }
        this.settled = false;
    }

    private boolean sameStops(List<Stop> other) {
        if (other.size() != this.stops.size()) {
            return false;
        }
        for (int i = 0; i < other.size(); i++) {
            Stop a = this.stops.get(i);
            Stop b = other.get(i);
            if (!a.label().equals(b.label())
                    || a.accent() != b.accent() || a.enabled() != b.enabled()
                    || a.action() != b.action()) {
                return false;
            }
        }
        return true;
    }

    private static void fit(List<UiSpring> springs, int size, float start) {
        while (springs.size() < size) {
            springs.add(new UiSpring(start));
        }
        while (springs.size() > size) {
            springs.remove(springs.size() - 1);
        }
    }

    public boolean keyPressed(KeyEvent event) {
        if (!this.open || this.stops.isEmpty()) {
            return false;
        }
        return switch (event.key()) {
            case KEY_ESCAPE -> {
                close();
                yield true;
            }
            case KEY_TAB -> moveCursor((event.modifiers() & SHIFT_FLAG) == 0 ? 1 : -1);
            case KEY_LEFT, KEY_UP -> moveCursor(-1);
            case KEY_RIGHT, KEY_DOWN -> moveCursor(1);
            case KEY_ENTER, KEY_SPACE -> activate(this.cursor < 0 ? firstLive() : this.cursor);
            default -> false;
        };
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.open) {
            return false;
        }
        if (button != SDL_BUTTON_LEFT) {
            close();
            return true;
        }
        layout();
        if (this.grab >= 0) {

            finishHold();
            if (!this.open) {
                return true;
            }
        }
        int index = hit(mouseX, mouseY);
        if (index < 0) {
            return false;
        }
        this.cursor = index;
        this.grab = index;
        this.grabX = mouseX;
        this.grabY = mouseY;
        this.posAtGrabX = this.slots.get(0)[0];
        this.posAtGrabY = this.slots.get(0)[1];
        this.moved = false;
        this.press.get(index).snap(1.0f);
        this.settled = false;
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button) {
        if (this.grab < 0 || button != SDL_BUTTON_LEFT) {
            return false;
        }
        int dx = (int) Math.round(mouseX - this.grabX);
        int dy = (int) Math.round(mouseY - this.grabY);
        if (Math.abs(dx) < GRAB_SLOP_PX && Math.abs(dy) < GRAB_SLOP_PX) {
            return true;
        }
        this.placed = true;
        this.posX = clampPosX(this.posAtGrabX + dx);
        this.posY = clampPosY(this.posAtGrabY + dy);

        this.moved = this.posX != this.posAtGrabX || this.posY != this.posAtGrabY;
        this.settled = false;
        return true;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.grab < 0 || button != SDL_BUTTON_LEFT) {
            return false;
        }
        finishHold();
        return true;
    }

    private void finishHold() {
        int index = this.grab;
        boolean wasMove = this.moved;
        this.grab = -1;
        this.moved = false;
        this.settled = false;
        if (!wasMove) {
            activate(index);
            return;
        }
        SmartAnimalsClientConfig config = SmartAnimalsClientConfig.getInstance();
        if (config.getDrawerX() != this.posX || config.getDrawerY() != this.posY) {
            config.setDrawerPos(this.posX, this.posY);
        }
    }

    private int hit(double mouseX, double mouseY) {
        for (int i = 0; i < this.plates.size(); i++) {
            int[] rect = this.plates.get(i);
            if (mouseX >= rect[0] && mouseX < rect[2] && mouseY >= rect[1] && mouseY < rect[3]) {
                return i;
            }
        }
        return -1;
    }

    private int firstLive() {
        for (int i = 0; i < this.stops.size(); i++) {
            if (this.stops.get(i).enabled()) {
                return i;
            }
        }
        return 0;
    }

    private boolean moveCursor(int delta) {
        int count = this.stops.size();
        int next = this.cursor < 0
                ? (delta < 0 ? count - 1 : 0)
                : Math.floorMod(this.cursor + delta, count);
        this.cursor = next;
        this.settled = false;
        return true;
    }

    private boolean activate(int index) {
        if (index < 0 || index >= this.stops.size()) {
            return false;
        }
        this.cursor = index;
        Stop stop = this.stops.get(index);
        if (!stop.enabled() || stop.action() == null) {

            return true;
        }
        playClick();
        stop.action().run();
        close();
        return true;
    }

    private static void playClick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(ModSounds.UI_CLICK, 0.5f, 1.0f);
        }
    }

    public void setAnchor(int right, int top) {
        this.anchorRight = right;
        this.anchorTop = top;
        if (this.placed) {
            this.posX = clampPosX(this.posX);
            this.posY = clampPosY(this.posY);
        }
    }

    private void layout() {
        if (this.anchorRight != this.slotAnchorRight || this.anchorTop != this.slotAnchorTop
                || this.posX != this.slotPosX || this.posY != this.slotPosY
                || this.screenW != this.slotScreenW || this.screenH != this.slotScreenH
                || this.stops.size() != this.slotStopCount || this.placed != this.slotPlaced) {
            this.slotAnchorRight = this.anchorRight;
            this.slotAnchorTop = this.anchorTop;
            this.slotPosX = this.posX;
            this.slotPosY = this.posY;
            this.slotScreenW = this.screenW;
            this.slotScreenH = this.screenH;
            this.slotStopCount = this.stops.size();
            this.slotPlaced = this.placed;
            this.slots.clear();
            int x0 = standingLeft();
            int y0 = standingTop();
            for (int i = 0; i < this.stops.size(); i++) {
                int top = y0 + i * (CARD_HEIGHT + CARD_GAP);
                this.slots.add(new int[]{x0, top, x0 + CARD_WIDTH, top + CARD_HEIGHT});
            }
        }
        if (this.plates.size() != this.slots.size()) {
            this.plates.clear();
            for (int i = 0; i < this.slots.size(); i++) {
                this.plates.add(new int[4]);
            }
        }
        for (int i = 0; i < this.slots.size(); i++) {
            rectOf(i, this.slots.get(i), this.plates.get(i));
        }
    }

    private int standingLeft() {
        return clampPosX(this.placed ? this.posX : this.anchorRight - CARD_WIDTH);
    }

    private int standingTop() {
        return clampPosY(this.placed ? this.posY : this.anchorTop);
    }

    private void rectOf(int index, int[] slot, int[] out) {
        float risen = LEAN_PX * Math.max(this.lean.get(index).value, this.focus.get(index).value)
                - DIP_PX * this.press.get(index).value;
        int x = Math.round(slot[0] + TRAVEL_PX * this.slide.get(index).value - risen);
        out[0] = x;
        out[1] = slot[1];
        out[2] = x + CARD_WIDTH;
        out[3] = slot[1] + CARD_HEIGHT;
    }

    private int clampPosX(int wanted) {
        int max = this.screenW - EDGE_MARGIN - CARD_WIDTH;
        return max < EDGE_MARGIN ? EDGE_MARGIN : Math.max(EDGE_MARGIN, Math.min(max, wanted));
    }

    private int clampPosY(int wanted) {
        int height = Math.max(1, this.stops.size()) * (CARD_HEIGHT + CARD_GAP) - CARD_GAP;
        int max = this.screenH - EDGE_MARGIN - height;
        return max < EDGE_MARGIN ? EDGE_MARGIN : Math.max(EDGE_MARGIN, Math.min(max, wanted));
    }

    public void render(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY,
                       int anchorRight, int anchorTop, float alpha) {
        this.screenW = Math.max(1, graphics.guiWidth());
        this.screenH = Math.max(1, graphics.guiHeight());
        setAnchor(anchorRight, anchorTop);

        long now = System.nanoTime();
        float deltaTime = Math.min(0.05f, Math.max(0.0f, (now - this.lastNanos) / 1_000_000_000.0f));
        this.lastNanos = now;

        int count = this.stops.size();
        if (count == 0) {
            return;
        }

        if (this.settled && !this.open) {
            return;
        }

        long since = System.currentTimeMillis() - this.phaseMs;
        layout();
        boolean stillTravelling = false;

        this.hold.step(this.grab >= 0 ? 1.0f : 0.0f, deltaTime, HOLD_OMEGA, HOLD_DAMPING);

        for (int i = 0; i < count; i++) {
            int order = this.open ? i : count - 1 - i;
            int gapMs = this.open ? STAGGER_MS : CLOSE_STAGGER_MS;
            boolean released = since >= (long) order * gapMs;
            UiSpring card = this.slide.get(i);

            float target = this.open
                    ? (released ? 0.0f : 1.0f)
                    : (released || card.value >= 0.995f ? 1.0f : 0.0f);
            card.step(target, deltaTime, SLIDE_OMEGA, SLIDE_DAMPING);
            float parked = card.value;
            if (parked < 0.995f) {
                stillTravelling = true;
            }
        }

        for (int i = 0; i < count; i++) {
            float parked = this.slide.get(i).value;
            if (parked > 0.995f) {

                this.lean.get(i).step(0.0f, deltaTime, HOVER_OMEGA, HOVER_DAMPING);
                this.focus.get(i).step(0.0f, deltaTime, FOCUS_OMEGA, FOCUS_DAMPING);
                continue;
            }
            int[] rect = this.plates.get(i);
            boolean hovered = mouseX >= rect[0] && mouseX < rect[2]
                    && mouseY >= rect[1] && mouseY < rect[3];
            boolean focused = this.cursor == i;
            Stop stop = this.stops.get(i);
            boolean usable = (hovered || this.grab == i) && stop.enabled();

            this.lean.get(i).step(usable ? 1.0f : 0.0f, deltaTime, HOVER_OMEGA, HOVER_DAMPING);
            this.press.get(i).step(0.0f, deltaTime, PRESS_OMEGA, PRESS_DAMPING);
            this.focus.get(i).step(focused ? 1.0f : 0.0f, deltaTime, FOCUS_OMEGA, FOCUS_DAMPING);

            drawCard(graphics, font, i, rect, alpha,
                    parked, this.lean.get(i).value,
                    this.press.get(i).value, this.focus.get(i).value);
        }

        if (!stillTravelling && !this.open) {
            this.settled = true;
        }
    }

    private void drawCard(GuiGraphicsExtractor graphics, Font font, int index, int[] rect,
                          float alpha, float parked, float lean, float press, float focus) {
        Stop stop = this.stops.get(index);
        int x = rect[0];
        int y = rect[1];
        float held = Math.max(0.0f, this.hold.value);
        float risen = Math.max(lean, focus) + held;
        int current = stop.accent() <= 0 ? FRAME_LIT : stop.accent();

        int blur = 3 + Math.round(2.0f * clamp01(risen));
        SmoothShapes.dropShadow(graphics, x, y, CARD_WIDTH, CARD_HEIGHT,
                CARD_RADIUS, blur, SHADOW,
                (int) (alpha * (76.0f + 52.0f * clamp01(risen))));

        float highlight = clamp01(Math.max(lean, Math.max(press, Math.max(focus, held))));
        int plate = blend(PLATE, PLATE_LIT, highlight);
        int border = blend(FRAME, index == this.highlight ? current : FRAME_LIT,
                index == this.highlight ? 0.75f : highlight);
        float appear = alpha * clamp01(1.0f - parked);

        fillRounded(graphics, x, y, CARD_WIDTH, CARD_HEIGHT, CARD_RADIUS,
                ((int) (appear * 236.0f) << 24) | plate);
        fillRoundedOutline(graphics, x, y, CARD_WIDTH, CARD_HEIGHT, CARD_RADIUS, 1,
                ((int) (appear * 178.0f) << 24) | border);

        if (focus > 0.02f) {
            SmoothShapes.focusRing(graphics, x, y, CARD_WIDTH, CARD_HEIGHT,
                    CARD_RADIUS, focus, alpha, 1);
        }

        int room = CARD_WIDTH - 14;
        String label = GuiTextCache.fit(font, stop.label(), Math.max(8, room));
        int textColour = ((int) (appear * 255.0f) << 24)
                | (stop.enabled() ? blend(TEXT_DIM, TEXT, highlight) : TEXT_DEAD);
        graphics.text(font, label, x + (CARD_WIDTH - GuiTextCache.width(font, label)) / 2,
                y + (CARD_HEIGHT - font.lineHeight) / 2, textColour);
    }

    private static void fillRounded(GuiGraphicsExtractor graphics, int x, int y,
                                    int width, int height, int radius, int color) {
        SmoothShapes.roundedRect(graphics, x, y, width, height, radius, color);
    }

    private static void fillRoundedOutline(GuiGraphicsExtractor graphics, int x, int y,
                                           int width, int height, int radius,
                                           int thickness, int color) {
        SmoothShapes.roundedOutline(graphics, x, y, width, height, radius,
                true, true, thickness, color);
    }

    private static int blend(int first, int second, float amount) {
        float t = clamp01(amount);
        int red = (int) (((first >> 16) & 0xFF) + (((second >> 16) & 0xFF) - ((first >> 16) & 0xFF)) * t);
        int green = (int) (((first >> 8) & 0xFF) + (((second >> 8) & 0xFF) - ((first >> 8) & 0xFF)) * t);
        int blue = (int) ((first & 0xFF) + ((second & 0xFF) - (first & 0xFF)) * t);
        return (red << 16) | (green << 8) | blue;
    }

    private static float clamp01(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
