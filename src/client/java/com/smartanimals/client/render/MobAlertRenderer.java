package com.smartanimals.client.render;

import com.smartanimals.client.SmoothShapes;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class MobAlertRenderer {

    private MobAlertRenderer() {
    }

    public static final long DISPLAY_MS = 1200L;
    public static final long FADE_IN_MS = 140L;    private static final long FADE_OUT_MS = 280L;

    private static final long HALO_MS = 340L;

    private static final long TAKEOFF_MS = 420L;
    private static final long DESCENT_MS = DISPLAY_MS - TAKEOFF_MS;

    static final double MAX_RANGE_SQR = 22.0D * 22.0D;

    static final int QUESTION_INK = 0x9AD1FF;
    static final int EXCLAIM_INK = 0xFFCE6A;
    private static final int RING = 0x1E222A;

    private static final Map<Integer, Alert> ALERTS = new ConcurrentHashMap<>();

    static Map<Integer, Alert> alerts() {
        return ALERTS;
    }

    static final class Alert {
        final int glyph;
        final long startMs;

        Alert(int glyph, long startMs) {
            this.glyph = glyph;
            this.startMs = startMs;
        }
    }

    static final String[] QUESTION = {
            ".###.",
            "#...#",
            "....#",
            "..##.",
            "..#..",
            ".....",
            "..#.."
    };

    static final String[] EXCLAIM = {
            "..#..",
            "..#..",
            "..#..",
            "..#..",
            "..#..",
            ".....",
            "..#.."
    };

    private static final int[][] QUESTION_PX = pixels(QUESTION);
    private static final int[][] EXCLAIM_PX = pixels(EXCLAIM);
    private static final int[][] QUESTION_RING = outline(QUESTION);
    private static final int[][] EXCLAIM_RING = outline(EXCLAIM);
    static final int QUESTION_H = QUESTION.length;
    static final int EXCLAIM_H = EXCLAIM.length;
    static final int GLYPH_W = Math.max(width(QUESTION), width(EXCLAIM));

    private static int width(String[] rows) {
        int w = 0;
        for (String r : rows) {
            w = Math.max(w, r.length());
        }
        return w;
    }

    private static int[][] pixels(String[] rows) {
        List<int[]> out = new ArrayList<>();
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < width(rows); x++) {
                if (at(rows, x, y) == '#') {
                    out.add(new int[]{x, y});
                }
            }
        }
        return out.toArray(new int[0][]);
    }

    private static int[][] outline(String[] rows) {
        int w = width(rows);
        int h = rows.length;
        List<int[]> out = new ArrayList<>();
        for (int y = -1; y <= h; y++) {
            for (int x = -1; x <= w; x++) {
                if (at(rows, x, y) == '#') {
                    continue;
                }
                boolean touchesInk = false;
                for (int dy = -1; dy <= 1 && !touchesInk; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if (at(rows, x + dx, y + dy) == '#') {
                            touchesInk = true;
                            break;
                        }
                    }
                }
                if (touchesInk) {
                    out.add(new int[]{x, y});
                }
            }
        }
        return out.toArray(new int[0][]);
    }

    private static char at(String[] rows, int x, int y) {
        if (y < 0 || y >= rows.length) {
            return '.';
        }
        String r = rows[y];
        if (x < 0 || x >= r.length()) {
            return '.';
        }
        return r.charAt(x);
    }

    public static void trigger(int entityId, int glyph) {
        ALERTS.put(entityId, new Alert(glyph, System.currentTimeMillis()));
    }

    public static void clear() {
        ALERTS.clear();
    }

    public static int glyphHeight(int glyph, int cell) {
        return (glyph == 1 ? EXCLAIM_H : QUESTION_H) * Math.max(1, Math.min(2, cell));
    }

    public static void drawNotice(GuiGraphicsExtractor gui, int glyph,
                                  int ox, int oy, int cell, long ageMs, float strength) {
        int clamped = Math.max(1, Math.min(2, cell));
        float presence = clamp01(strength);
        float alpha = markAlpha(ageMs) * presence;
        if (alpha <= 0.004F) {
            return;
        }

        int y = oy + flightOffset(ageMs, clamped);
        drawHalo(gui, ox, y, glyphRows(glyph), clamped, ageMs, alpha, glyphInk(glyph));
        drawGlyph(gui, glyphPixels(glyph), glyphRing(glyph), ox, y, alpha, clamped,
                glyphInk(glyph));
    }

    public static void drawStill(GuiGraphicsExtractor gui, int glyph,
                                 int ox, int oy, int cell, float strength) {
        int clamped = Math.max(1, Math.min(2, cell));
        float alpha = clamp01(strength);
        if (alpha <= 0.004F) {
            return;
        }
        drawGlyph(gui, glyphPixels(glyph), glyphRing(glyph), ox, oy, alpha, clamped,
                glyphInk(glyph));
    }

    private static int glyphRows(int glyph) {
        return glyph == 1 ? EXCLAIM_H : QUESTION_H;
    }

    private static int glyphInk(int glyph) {
        return glyph == 1 ? EXCLAIM_INK : QUESTION_INK;
    }

    private static int[][] glyphPixels(int glyph) {
        return glyph == 1 ? EXCLAIM_PX : QUESTION_PX;
    }

    private static int[][] glyphRing(int glyph) {
        return glyph == 1 ? EXCLAIM_RING : QUESTION_RING;
    }

    static int flightOffset(long ageMs, int cell) {
        int amplitude = 1 + cell;
        if (ageMs <= TAKEOFF_MS) {
            return -Math.round(amplitude * easeOutCubic(clamp01(ageMs / (float) TAKEOFF_MS)));
        }
        float t = clamp01((ageMs - TAKEOFF_MS) / (float) DESCENT_MS);
        return -Math.round(amplitude * (1.0F - easeInOutSine(t)));
    }

    private static void drawHalo(GuiGraphicsExtractor gui, int ox, int oy, int rows,
                                 int cell, long ageMs, float alpha, int inkRgb) {
        float t = clamp01(ageMs / (float) HALO_MS);
        if (t >= 1.0F) {
            return;
        }
        float fall = (1.0F - t) * (1.0F - t);
        int a = (int) (fall * alpha * 110.0F) & 0xFF;
        if (a <= 0) {
            return;
        }
        int grow = 1 + Math.round(t * 3.0F * cell);
        int x1 = ox - grow;
        int y1 = oy - grow;
        int x2 = ox + GLYPH_W * cell + grow;
        int y2 = oy + rows * cell + grow;
        int color = (a << 24) | (inkRgb & 0xFFFFFF);
        gui.fill(x1, y1, x2, y1 + 1, color);
        gui.fill(x1, y2 - 1, x2, y2, color);
        gui.fill(x1, y1, x1 + 1, y2, color);
        gui.fill(x2 - 1, y1, x2, y2, color);
    }

    static float markAlpha(long ageMs) {
        float in = smoothstep(clamp01(ageMs / (float) FADE_IN_MS));
        float out = smoothstep(clamp01((DISPLAY_MS - ageMs) / (float) FADE_OUT_MS));
        return Math.min(in, out);
    }

    private static float smoothstep(float v) {
        return v * v * (3.0F - 2.0F * v);
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }

    private static float easeOutCubic(float t) {
        float p = 1.0F - t;
        return 1.0F - p * p * p;
    }

    private static float easeInOutSine(float t) {
        return (float) ((1.0F - Math.cos(t * Math.PI)) * 0.5F);
    }

    private static void drawGlyph(GuiGraphicsExtractor gui, int[][] px, int[][] ring,
                                  int ox, int oy, float alpha, int cell, int inkRgb) {
        int a = (int) (alpha * 255.0F) & 0xFF;
        int shadow = (a << 24) | RING;
        int ink = (a << 24) | (inkRgb & 0xFFFFFF);

        SmoothShapes.beginSpans(gui);
        for (int[] p : ring) {
            int x = ox + p[0] * cell;
            int y = oy + p[1] * cell;
            SmoothShapes.deviceFill(gui, x, y, x + cell, y + cell, shadow);
        }
        for (int[] p : px) {
            int x = ox + p[0] * cell;
            int y = oy + p[1] * cell;
            SmoothShapes.deviceFill(gui, x, y, x + cell, y + cell, ink);
        }
        SmoothShapes.endSpans(gui);
    }
}
