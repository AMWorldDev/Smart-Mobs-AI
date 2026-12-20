package com.smartanimals.client;

import com.smartanimals.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;
import java.util.function.IntUnaryOperator;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class SmoothSliderWidget extends AbstractWidget {

    private static final int LABEL_GAP = 10;

    private static final int MIN_TRACK = 56;

    private static final int TRACK_HEIGHT = 8;

    private static final int TRACK_RADIUS = TRACK_HEIGHT / 2;

    private static final int KNOB_WIDTH = 9;
    private static final int KNOB_HEIGHT = 14;

    private static final double STEP = 0.01;
    private static final double STEP_COARSE = 0.05;

    private static final double FINE_DRAG_SCALE = 0.2;

    public interface ValueLabel {
        Component format(int percent, int room);
    }

    private static final float FILL_OMEGA = 42.0f;
    private static final float FILL_DAMPING_LOOSE = 0.52f;
    private static final float FILL_DAMPING_HELD = 1.0f;

    private static final float GRIP_OMEGA = 46.0f;
    private static final float GRIP_DAMPING = 0.62f;

    private static final float RING_OMEGA = 30.0f;
    private static final float RING_DAMPING = 0.78f;

    private final DoubleConsumer onChange;
    private final ValueLabel valueLabel;

    private double value;
    private final UiSpring shown;
    private final UiSpring grip;

    private float hover;
    private boolean dragging;

    private double dragAnchorX;
    private double dragAnchorValue;

    private Component bubbleLabel;
    private int bubblePercent = -1;
    private String bubbleText;
    private int bubbleWidth = -1;
    private long bubbleEpoch = -1L;

    private boolean settling;

    private int labelRoom;
    private int labelReserve = -1;
    private int reserveWidth = -1;

    private String labelText;
    private long labelEpoch = -1L;

    private int labelPercent = -1;
    private int labelRoomMemo = -1;
    private long labelMemoEpoch = -1L;

    private SmoothSliderWidget partner;

    private final UiSpring ring;

    private float pageAlpha = 1.0f;
    private long lastNanos = System.nanoTime();

    private IntUnaryOperator trackGradient;

    private ValueLabel bubbleFormatter;

    public SmoothSliderWidget(int x, int y, int width, int height,
                              double initial,
                              DoubleConsumer onChange, ValueLabel valueLabel) {

        super(x, y, width, height, Component.empty());
        this.onChange = onChange;
        this.valueLabel = valueLabel;
        this.value = clamp(initial);
        this.shown = new UiSpring((float) this.value);
        this.grip = new UiSpring(0.0f);
        this.ring = new UiSpring(0.0f);
        refreshLabel();
    }

    public void setPageAlpha(float alpha) {
        this.pageAlpha = BaseConfigPageScreen.clamp01(alpha);
    }

    public void setValueQuietly(double newValue) {
        this.value = clamp(newValue);
        refreshLabel();
    }

    public double value() {
        return this.value;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean isDouble) {
        this.dragging = true;
        this.dragAnchorX = event.x();
        this.dragAnchorValue = this.value;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(ModSounds.UI_CLICK, 0.5f, 1.0f);
        }
        applyFromMouse(event.x());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (!this.dragging) {
            return false;
        }

        if ((event.modifiers() & 0x0001) != 0) {
            double span = Math.max(1.0, trackWidth() - KNOB_WIDTH);
            writeValue(this.dragAnchorValue
                    + (event.x() - this.dragAnchorX) / span * FINE_DRAG_SCALE);
        } else {
            applyFromMouse(event.x());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public void playDownSound(SoundManager sounds) {
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        double step = (event.modifiers() & 0x0001) != 0 ? STEP_COARSE : STEP;

        switch (key) {
            case 263 -> writeValue(this.value - step);
            case 262 -> writeValue(this.value + step);
            case 264 -> writeValue(this.value - step);
            case 265 -> writeValue(this.value + step);
            case 268 -> writeValue(0.0);
            case 269 -> writeValue(1.0);
            default -> {
                return false;
            }
        }

        this.setFocused(true);
        return true;
    }

    private int trackX() {
        return this.getX() + labelRoom;
    }

    private int trackWidth() {
        return Math.max(1, this.getWidth() - labelRoom);
    }

    private void applyFromMouse(double mouseX) {
        int left = trackX() + KNOB_WIDTH / 2;
        double span = Math.max(1.0, trackWidth() - KNOB_WIDTH);
        writeValue((mouseX - left) / span);
    }

    private void writeValue(double newValue) {
        double clamped = clamp(newValue);
        if (clamped == this.value) {
            return;
        }
        this.value = clamped;
        refreshLabel();
        this.onChange.accept(this.value);
    }

    private static double clamp(double newValue) {
        return Math.max(0.0, Math.min(1.0, newValue));
    }

    private void refreshLabel() {
        int room = Math.max(0, this.getWidth() - (MIN_TRACK + LABEL_GAP));
        Font font = Minecraft.getInstance().font;
        if (this.labelReserve < 0 || this.reserveWidth != this.getWidth()) {

            this.reserveWidth = this.getWidth();
            this.labelReserve = font.width(trim(
                    this.valueLabel.format(100, room).getString(), room, font)) + LABEL_GAP;
        }
        int percent = (int) Math.round(this.value * 100.0);
        long epoch = GuiCacheCore.get().epoch();
        this.labelRoom = this.labelReserve;
        if (this.labelText != null && percent == this.labelPercent
                && room == this.labelRoomMemo && epoch == this.labelMemoEpoch) {
            return;
        }
        this.labelPercent = percent;
        this.labelRoomMemo = room;
        this.labelMemoEpoch = epoch;
        Component label = this.valueLabel.format(percent, room);

        String resolved = label.getString();
        String text = trim(resolved, room, font);
        Component shownLabel = text.equals(resolved)
                ? label
                : Component.literal(text);
        this.setMessage(shownLabel);
        this.labelText = text;
        this.labelEpoch = epoch;
    }

    public void setPartner(SmoothSliderWidget other) {
        this.partner = other;
    }

    public SmoothSliderWidget setTrackGradient(IntUnaryOperator gradient) {
        this.trackGradient = gradient;
        return this;
    }

    public SmoothSliderWidget setBubbleFormatter(ValueLabel formatter) {
        this.bubbleFormatter = formatter;
        return this;
    }

    public boolean isEngaged() {
        return this.dragging || this.isFocused();
    }

    public boolean isDragging() {
        return this.dragging;
    }

    private static String trim(String text, int maxWidth, Font font) {
        return GuiTextCache.fit(font, text, maxWidth);
    }

    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick
    ) {
        this.extractWidgetRenderState(graphics);
    }

    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - this.lastNanos) / 1_000_000_000.0f);
        this.lastNanos = now;

        this.shown.step((float) this.value, dt, FILL_OMEGA,
                this.dragging ? FILL_DAMPING_HELD : FILL_DAMPING_LOOSE);

        float hoverTarget = (this.isHovered() || this.isFocused()) ? 1.0f : 0.0f;
        this.hover += (hoverTarget - this.hover) * Math.min(1.0f, dt * 12.0f);

        this.grip.step(this.dragging ? 1.0f : this.hover * 0.45f, dt,
                GRIP_OMEGA, GRIP_DAMPING);

        float self = Math.max(this.dragging ? 1.0f : this.hover * 0.55f,
                this.isFocused() ? 0.90f : 0.0f);
        float twin = this.partner == null ? 0.0f : this.partner.grip.value * 0.82f;
        this.ring.step(Math.max(self, twin), dt, RING_OMEGA, RING_DAMPING);

        this.settling = Math.abs(this.shown.value - (float) this.value) > 0.004f;

        int x = this.getX();
        int y = this.getY();
        int a = (int) (this.pageAlpha * 255.0f);

        drawTrack(graphics, y, a);
        drawKnob(graphics, y, a);
        drawBubble(graphics, y, a);
        drawLabel(graphics, x, y, a);
    }

    private void drawTrack(GuiGraphicsExtractor graphics, int y, int a) {
        int barX = trackX();
        int barW = trackWidth();
        int barY = y + (this.getHeight() - TRACK_HEIGHT) / 2;
        float lit = BaseConfigPageScreen.clamp01(this.shown.value);

        int edge = BaseConfigPageScreen.blendRgb(0x3A3944, 0x6A8DAA,
                Math.max(this.hover, this.grip.value));
        BaseConfigPageScreen.fillRounded(graphics, barX, barY, barW, TRACK_HEIGHT, TRACK_RADIUS,
                ((int) (a * 0.72f) << 24) | edge);

        int faceX = barX + 1;
        int faceW = Math.max(1, barW - 2);
        int faceY = barY + 1;
        int faceH = TRACK_HEIGHT - 2;
        int faceR = Math.min(TRACK_RADIUS - 1, faceH / 2);
        BaseConfigPageScreen.fillRounded(graphics, faceX, faceY, faceW, faceH, faceR, (a << 24) | 0x242E3C);

        if (this.trackGradient != null) {

            SmoothShapes.gradientStrip(graphics, faceX, faceY, faceW, faceH, faceR,
                    true, true,
                    col -> (a << 24) | (this.trackGradient.applyAsInt(
                            Math.min(255, col * 255 / Math.max(1, faceW - 1))) & 0xFFFFFF));
        } else {
            int filled = (int) (lit * (faceW - 1)) + 1;
            if (filled > 0) {
                final int fBarX = barX;
                final int fBarW = barW;
                final float glow = this.hover * 0.30f;
                SmoothShapes.gradientStrip(graphics, faceX, faceY, filled, faceH, faceR,
                        true, true,
                        col -> {
                            float along = (float) (faceX + col - fBarX) / Math.max(1, fBarW - 1);
                            int rgb = BaseConfigPageScreen.blendRgb(0x24506F, 0x86B4FF, along);
                            return (a << 24) | BaseConfigPageScreen.blendRgb(rgb, 0xDCEAFF, glow);
                        });
            }
        }

        if (this.ring.value > 0.02f) {
            SmoothShapes.focusRing(graphics, barX, barY, barW, TRACK_HEIGHT,
                    TRACK_RADIUS, this.ring.value, this.pageAlpha, 1);
        }
    }

    private void drawKnob(GuiGraphicsExtractor graphics, int y, int a) {
        int barX = trackX();
        int barW = trackWidth();

        int grow = Math.round(this.grip.value);
        int knobW = KNOB_WIDTH + grow * 2;
        int knobH = KNOB_HEIGHT + grow * 2;

        int knobR = knobW / 2;
        int travel = Math.max(1, barW - KNOB_WIDTH);
        int knobX = Math.max(barX, Math.min(barX + Math.round(this.shown.value * travel) - grow,
                barX + barW - knobW));
        int knobY = y + (this.getHeight() - knobH) / 2;

        SmoothShapes.dropShadow(graphics, knobX, knobY, knobW, knobH,
                2, 2, 0x000000, (int) (a * 0.38f));

        BaseConfigPageScreen.fillRounded(graphics, knobX, knobY, knobW, knobH, knobR,
                (a << 24) | BaseConfigPageScreen.blendRgb(0xC9CEDB, 0xFFF6DC, this.grip.value));

        SmoothShapes.roundedRectClipped(graphics,
                knobX + 1, knobY + 1,
                Math.max(1, knobW - 2), Math.max(2, knobH / 2), Math.max(1, knobR - 1),
                knobX, knobY, knobW, knobH, knobR,
                ((int) (a * 0.13f) << 24) | 0xFFFFFF);
    }

    private void drawBubble(GuiGraphicsExtractor graphics, int y, int a) {
        if (!this.dragging && this.hover < 0.6f && !this.settling) {
            return;
        }
        int percent = (int) Math.round(this.value * 100.0);
        if (this.bubbleFormatter != null) {
            if (this.bubbleLabel == null || this.bubblePercent != percent) {
                this.bubblePercent = percent;
                this.bubbleLabel = this.bubbleFormatter.format(percent, 999);
                this.bubbleText = this.bubbleLabel.getString();
            }
        } else if (this.bubbleLabel == null || this.bubblePercent != percent) {
            this.bubblePercent = percent;
            this.bubbleLabel = Component.literal(percent + "%");
            this.bubbleText = this.bubbleLabel.getString();
        }
        Font font = Minecraft.getInstance().font;
        long epoch = GuiCacheCore.get().epoch();
        if (this.bubbleEpoch != epoch) {

            this.bubbleEpoch = epoch;
            this.bubbleWidth = -1;
            this.bubbleText = this.bubbleLabel.getString();
        }
        if (this.bubbleWidth < 0) {
            this.bubbleWidth = GuiTextCache.width(font, this.bubbleText);
        }
        int bw = this.bubbleWidth + 8;
        int bh = font.lineHeight + 3;

        int grow = Math.round(this.grip.value);
        int knobW = KNOB_WIDTH + grow * 2;
        int knobH = KNOB_HEIGHT + grow * 2;
        int travel = Math.max(1, trackWidth() - KNOB_WIDTH);
        int barX = trackX();
        int barW = trackWidth();
        int knobX = Math.max(barX, Math.min(barX + Math.round(this.shown.value * travel) - grow,
                barX + barW - knobW));
        int knobY = y + (this.getHeight() - knobH) / 2;

        int bx = (int) Math.round(knobX + knobW / 2.0 - bw / 2.0);
        bx = Math.max(this.getX() + 1,
                Math.min(bx, this.getX() + this.getWidth() - bw - 1));
        int by = knobY - bh - 3;
        if (by < this.getY() + 1) {
            by = knobY + knobH + 3;
        }

        int plateA = (int) (a * (0.35f + 0.65f
                * BaseConfigPageScreen.clamp01(this.grip.value)));
        BaseConfigPageScreen.fillRounded(graphics, bx, by, bw, bh, 3,
                (plateA << 24) | 0x10151F);
        BaseConfigPageScreen.fillRoundedOutline(graphics, bx, by, bw, bh, 3, 1,
                ((int) (a * 0.35f) << 24) | 0x3E5878);
        graphics.text(font, this.bubbleText, bx + (bw - this.bubbleWidth) / 2, by + 2,
                (a << 24) | 0xDCE6F5);
    }

    private void drawLabel(GuiGraphicsExtractor graphics, int x, int y, int a) {
        if (labelRoom <= 0) {
            return;
        }

        if (GuiCacheCore.get().epoch() != this.labelEpoch) {
            refreshLabel();
        }
        Font font = Minecraft.getInstance().font;
        int textY = y + (this.getHeight() - font.lineHeight) / 2;
        int color = (a << 24) | BaseConfigPageScreen.blendRgb(0xE4E8EF, 0xC8DCFF,
                BaseConfigPageScreen.clamp01(this.grip.value));
        graphics.text(font, this.labelText, x + 1, textY, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.createNarrationMessage());
        output.add(NarratedElementType.HINT,
                Component.literal(Math.round(this.value * 100.0f) + "%"));
    }
}
