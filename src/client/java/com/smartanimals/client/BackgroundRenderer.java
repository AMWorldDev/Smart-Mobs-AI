package com.smartanimals.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class BackgroundRenderer {

    public static final String[] BACKGROUND_NAMES = {"dusk", "forest", "meadow"};
    private static final int[][] PALETTES = {
            {0x101521, 0x26374A, 0x503B55},
            {0x0B1817, 0x183A34, 0x36554A},
            {0x20170F, 0x49331E, 0x74512D}
    };
    private static final int[] ACCENTS = {0xD6B66C, 0x83C7A5, 0xE2B36A};

    private static final String KEY_PREFIX = "background.smartanimals.";
    private static final String[] BACKGROUND_KEYS = {"dusk", "forest", "meadow"};

    private int width;
    private int height;
    private float backgroundTime;

    public static String getBackgroundName(int index) {
        return BACKGROUND_NAMES[clampIndex(index)];
    }

    public static String getBackgroundKey(int index) {
        return KEY_PREFIX + BACKGROUND_KEYS[clampIndex(index)];
    }

    private static int clampIndex(int index) {
        return Math.max(0, Math.min(BACKGROUND_NAMES.length - 1, index));
    }

    public void setSize(int width, int height) {
        this.width = Math.max(width, 1);
        this.height = Math.max(height, 1);
    }

    public void setTime(float backgroundTime) {
        this.backgroundTime = backgroundTime;
    }

    public void render(GuiGraphicsExtractor graphics, float alpha, int backgroundIndex) {
        if (alpha <= 0.0F) {
            return;
        }

        int index = clampIndex(backgroundIndex);
        int[] palette = PALETTES[index];
        int bands = Math.max(1, Math.min(48, height));

        SmoothShapes.beginSpans(graphics);
        for (int band = 0; band < bands; band++) {
            float t = bands == 1 ? 0.0F : (float) band / (bands - 1);
            int color = blend(palette[0], palette[1], Math.min(1.0F, t * 1.65F));
            if (t > 0.52F) {
                color = blend(color, palette[2], (t - 0.52F) / 0.48F);
            }
            int top = band * height / bands;
            int bottom = (band + 1) * height / bands;
            SmoothShapes.deviceFill(graphics, 0, top, width, Math.max(top + 1, bottom),
                    withAlpha(alpha, color));
        }
        SmoothShapes.endSpans(graphics);

        float drift = (float) Math.sin(backgroundTime * 0.18F + index * 1.7F);
        float centerX = width * (0.67F + drift * 0.045F);
        float centerY = height * 0.37F;
        float radiusX = Math.max(12.0F, width * 0.46F);
        float radiusY = Math.max(10.0F, height * 0.44F);
        int glowBands = Math.max(8, Math.min(36, height / 5));
        SmoothShapes.beginSpans(graphics);
        for (int band = 0; band < glowBands; band++) {
            float vertical = (band / (float) (glowBands - 1)) * 2.0F - 1.0F;
            float edge = Math.max(0.0F, 1.0F - vertical * vertical);
            float halfWidth = radiusX * (float) Math.sqrt(edge);
            int y = (int) (centerY + vertical * radiusY);
            int bandHeight = Math.max(1, (int) (radiusY * 2.0F / glowBands) + 1);
            int left = Math.max(0, (int) (centerX - halfWidth));
            int right = Math.min(width, (int) (centerX + halfWidth));
            int glowAlpha = (int) (alpha * 11.0F * edge * edge);
            if (glowAlpha > 0 && right > left) {
                SmoothShapes.deviceFill(graphics, left, y, right, Math.min(height, y + bandHeight),
                        (glowAlpha << 24) | ACCENTS[index]);
            }
        }
        SmoothShapes.endSpans(graphics);

        SmoothShapes.beginSpans(graphics);
        for (int particle = 0; particle < 9; particle++) {
            float seed = particle * 2.3999632F + index * 1.31F;
            float driftX = (float) Math.sin(backgroundTime * 0.12F + seed) * width * 0.025F;
            float driftY = (float) Math.cos(backgroundTime * 0.10F + seed) * height * 0.018F;
            int x = (int) (width * (0.12F + (particle * 0.097F) % 0.76F) + driftX);
            int y = (int) (height * (0.18F + (particle * 0.173F) % 0.68F) + driftY);
            int alphaPulse = (int) (alpha * (5.0F + 3.0F
                    * (float) Math.sin(backgroundTime * 0.35F + seed)));
            if (x >= 0 && x < width && y >= 0 && y < height && alphaPulse > 0) {
                SmoothShapes.deviceFill(graphics, x, y, x + 1, y + 1,
                        (alphaPulse << 24) | 0xD9D4C7);
            }
        }
        SmoothShapes.endSpans(graphics);
    }

    private static int withAlpha(float alpha, int color) {
        return ((int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255) << 24)
                | (color & 0xFFFFFF);
    }

    private static int blend(int first, int second, float amount) {
        float t = Math.max(0.0F, Math.min(1.0F, amount));
        int red = (int) (((first >> 16) & 0xFF) + (((second >> 16) & 0xFF) - ((first >> 16) & 0xFF)) * t);
        int green = (int) (((first >> 8) & 0xFF) + (((second >> 8) & 0xFF) - ((first >> 8) & 0xFF)) * t);
        int blue = (int) ((first & 0xFF) + ((second & 0xFF) - (first & 0xFF)) * t);
        return (red << 16) | (green << 8) | blue;
    }
}
