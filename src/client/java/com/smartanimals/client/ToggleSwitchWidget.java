package com.smartanimals.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class ToggleSwitchWidget extends AbstractWidget {

    public static final int WIDTH = 26;

    public static final int HEIGHT = 14;

    private static final int RADIUS = 5;

    private static final float KNOB_OMEGA = 26.0f;
    private static final float KNOB_DAMPING = 0.65f;

    private static final float KNOB_TRAVEL = WIDTH - (HEIGHT - 4) - 4;

    private final Supplier<Boolean> getter;
    private final Runnable onToggle;

    private final UiSpring presence;
    private boolean target;
    private float hover;
    private float pageAlpha = 1.0f;
    private long lastNanos = System.nanoTime();

    public ToggleSwitchWidget(int x, int y, Component name, Supplier<Boolean> getter, Runnable onToggle) {
        super(x, y, WIDTH, HEIGHT, name);
        this.getter = getter;
        this.onToggle = onToggle;
        this.target = getter.get();
        this.presence = new UiSpring(this.target ? 1.0f : 0.0f);
    }

    public void setPageAlpha(float alpha) {
        this.pageAlpha = BaseConfigPageScreen.clamp01(alpha);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean isDouble) {
        this.onToggle.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.createNarrationMessage());
        output.add(NarratedElementType.HINT, Component.translatable(this.getter.get()
                ? "gui.smartanimals.switch_on"
                : "gui.smartanimals.switch_off"));
    }

    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick
    ) {
        this.extractWidgetRenderState(graphics);
    }

    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - this.lastNanos) / 1_000_000_000.0f);
        this.lastNanos = now;
        boolean next = this.getter.get();
        if (next != this.target) {
            this.target = next;

            dt = 0.0f;
        }

        this.presence.step(this.target ? 1.0f : 0.0f, dt, KNOB_OMEGA, KNOB_DAMPING);

        this.hover += (((this.isHovered() || this.isFocused()) ? 1.0f : 0.0f) - this.hover)
                * Math.min(1.0f, dt * 12.0f);

        drawTrack(graphics);
        drawKnob(graphics);
    }

    private void drawTrack(GuiGraphicsExtractor graphics) {
        int x = this.getX();
        int y = this.getY();
        int a = (int) (this.pageAlpha * 255.0f);
        float t = BaseConfigPageScreen.clamp01(this.presence.value);

        int edgeAlpha = (int) (a * (0.55f + 0.45f * this.hover));
        BaseConfigPageScreen.fillRounded(graphics, x, y,
                WIDTH, HEIGHT, RADIUS,
                (edgeAlpha << 24) | BaseConfigPageScreen.blendRgb(0xE05252, 0x6FD28F, t));

        BaseConfigPageScreen.fillRounded(graphics, x + 1, y + 1,
                WIDTH - 2, HEIGHT - 2, RADIUS - 1,
                (a << 24) | BaseConfigPageScreen.blendRgb(0x4A1E1E, 0x2A8F52, t));
    }

    private void drawKnob(GuiGraphicsExtractor graphics) {
        int a = (int) (this.pageAlpha * 255.0f);
        float knob = (HEIGHT - 4) / 2.0f;

        double cx = this.getX() + 2.0 + knob + KNOB_TRAVEL * this.presence.value;
        double cy = this.getY() + HEIGHT / 2.0;
        int kx = (int) Math.round(cx - knob);
        int ky = (int) Math.round(cy - knob);
        int kw = (int) Math.round(knob * 2.0);

        SmoothShapes.circle(graphics, cx, cy + knob * 0.22, knob * 0.95,
                ((int) (a * 0.30f) << 24) | 0x0A0E16);
        SmoothShapes.circle(graphics, cx, cy, knob,
                (a << 24) | BaseConfigPageScreen.blendRgb(0x9AA0B4, 0xF2FFF6,
                        BaseConfigPageScreen.clamp01(this.presence.value)));

        SmoothShapes.circleClipped(graphics, cx, cy - knob * 0.28, knob * 0.72,
                ((int) (a * 0.12f) << 24) | 0xFFFFFF,
                this.getX(), this.getY(), WIDTH, HEIGHT, RADIUS);
    }
}
