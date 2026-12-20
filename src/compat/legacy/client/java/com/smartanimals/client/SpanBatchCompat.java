package com.smartanimals.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

import java.util.Arrays;

final class SpanBatchCompat implements GuiElementRenderState {
    private static final ScreenRectangle SPAN_BOUNDS =
            new ScreenRectangle(-1_000_000, -1_000_000, 2_000_000, 2_000_000);

    private final Matrix3x2f pose = new Matrix3x2f();
    private ScreenRectangle scissor;
    private int[] data = new int[64];
    private int count;

    void begin(Matrix3x2fStack stack, ScreenRectangle scissor) {
        this.pose.set(stack);
        this.scissor = scissor;
        this.count = 0;
    }

    void add(int x0, int y0, int x1, int y1, int color) {
        if (this.count * 5 + 5 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
        }
        int i = this.count * 5;
        this.data[i] = x0;
        this.data[i + 1] = y0;
        this.data[i + 2] = x1;
        this.data[i + 3] = y1;
        this.data[i + 4] = color;
        this.count++;
    }

    boolean isEmpty() {
        return this.count == 0;
    }

    void submit(GuiGraphicsExtractor graphics) {
        graphics.guiRenderState.addGuiElement(this);
    }

    static void submitSpan(
            GuiGraphicsExtractor graphics,
            int x0,
            int y0,
            int x1,
            int y1,
            int color
    ) {
        graphics.guiRenderState.addGuiElement(new ColoredRectangleRenderState(
                RenderPipelines.GUI,
                TextureSetup.noTexture(),
                new Matrix3x2f(graphics.pose()),
                x0,
                y0,
                x1,
                y1,
                color,
                color,
                graphics.scissorStack.peek(),
                SPAN_BOUNDS
        ));
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        for (int span = 0; span < this.count; span++) {
            int i = span * 5;
            int x0 = this.data[i];
            int y0 = this.data[i + 1];
            int x1 = this.data[i + 2];
            int y1 = this.data[i + 3];
            int color = this.data[i + 4];
            consumer.addVertexWith2DPose(this.pose, x0, y0).setColor(color);
            consumer.addVertexWith2DPose(this.pose, x0, y1).setColor(color);
            consumer.addVertexWith2DPose(this.pose, x1, y1).setColor(color);
            consumer.addVertexWith2DPose(this.pose, x1, y0).setColor(color);
        }
    }

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public ScreenRectangle scissorArea() {
        return this.scissor;
    }

    @Override
    public ScreenRectangle bounds() {
        return SPAN_BOUNDS;
    }
}
