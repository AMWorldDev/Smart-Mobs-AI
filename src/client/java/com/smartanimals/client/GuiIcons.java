package com.smartanimals.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

import java.util.HashMap;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class GuiIcons {

    public static final int SIZE = 12;

    public static final int GLOBE = 0;
    public static final int CRATE = 1;
    public static final int BUBBLE = 2;
    public static final int GEAR = 3;
    public static final int SEARCH = 4;
    public static final int CLOSE = 5;
    public static final int BACK = 6;
    public static final int SPARKLE = 7;
    public static final int FORWARD = 8;
    public static final int TRASH = 9;

    public static final int STACK = 10;

    public static final int SOUND = 11;

    public static final int DROPLET = 12;

    public static final int CHECK = 13;

    public static final int LOCK = 14;

    public static final int SWORD = 15;

    public static final int SHIELD = 16;

    public static final int HEART = 17;

    public static final int GEM = 18;

    public static final int ZAP = 19;

    public static final int PAW = 20;

    public static final int ALERT = 21;

    public static final int WIND = 22;

    public static final int COPIES = 23;

    public static final int STAR = 24;
    public static final int BOOK = 25;

    private static final int LAST_GLYPH = BOOK;

    private static final float[] STAR_POINTS = starPoints(5, 5.15F, 2.15F);
    private static final float[] BOOK_LEFT = new float[]{
            1.2F, 2.5F, 5.7F, 3.2F, 5.7F, 10.0F, 1.2F, 9.2F};
    private static final float[] BOOK_RIGHT = new float[]{
            6.3F, 3.2F, 10.8F, 2.5F, 10.8F, 9.2F, 6.3F, 10.0F};

    private static float[] starPoints(int count, float outer, float inner) {
        float[] points = new float[count * 4];
        for (int i = 0; i < count * 2; i++) {
            double angle = i * Math.PI / count - Math.PI / 2.0;
            float radius = (i & 1) == 0 ? outer : inner;
            points[i * 2] = 6.0F + (float) Math.cos(angle) * radius;
            points[i * 2 + 1] = 6.0F + (float) Math.sin(angle) * radius;
        }
        return points;
    }

    private static final HashMap<Long, byte[]> GRIDS = new HashMap<>();
    private static final int MAX_GRIDS = 64;

    private static final int[] LAST_SIDE = new int[LAST_GLYPH + 1];
    private static final byte[][] LAST_GRID = new byte[LAST_GLYPH + 1][];

    private GuiIcons() {
    }

    public static void draw(GuiGraphicsExtractor g, int id, int x, int y, int argb) {
        drawSized(g, id, x, y, SIZE, argb);
    }

    public static void drawSized(GuiGraphicsExtractor g, int id, int x, int y, int guiSize, int argb) {
        int baseA = (argb >>> 24) & 0xFF;
        if (baseA == 0 || id < 0 || id > LAST_GLYPH) {
            return;
        }
        float s = SmoothShapes.scale(g);
        int side = Math.max(1, Math.round(guiSize * s));
        byte[] grid = gridFor(id, side);
        int xi = Math.round(x * s);
        int yi = Math.round(y * s);
        int rgb = argb & 0x00FFFFFF;

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        SmoothShapes.beginSpans(g);
        for (int row = 0; row < side; row++) {
            int offset = row * side;
            int rowRgb = rowColor(rgb, row, side);
            int runStart = -1;
            int runAlpha = -1;
            for (int col = 0; col <= side; col++) {
                int value = col < side ? (grid[offset + col] & 0xFF) : -1;
                if (value == runAlpha) {
                    continue;
                }
                if (runAlpha > 0 && runStart >= 0) {
                    SmoothShapes.deviceFill(g, xi + runStart, yi + row, xi + col, yi + row + 1,
                            ((runAlpha * baseA / 255) << 24) | rowRgb);
                }
                runStart = col;
                runAlpha = value;
            }
        }
        pose.popMatrix();
        SmoothShapes.endSpans(g);
    }

    private static final float LIT_TOP = 0.24F;
    private static final float SHADED_BOTTOM = 0.16F;

    private static int rowColor(int rgb, int row, int side) {
        float d = 1.0F - (2.0F * (row + 0.5F)) / (float) side;
        return d >= 0.0F ? blend(rgb, 0xFFFFFF, LIT_TOP * d)
                : blend(rgb, 0x080C14, SHADED_BOTTOM * -d);
    }

    private static int blend(int a, int b, float t) {
        if (t <= 0.0F) {
            return a;
        }
        if (t >= 1.0F) {
            return b;
        }
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static void drawCentered(GuiGraphicsExtractor g, int id, int bx, int by,
                                    int bw, int bh, int argb) {
        draw(g, id, bx + (bw - SIZE) / 2, by + (bh - SIZE) / 2, argb);
    }

    private static byte[] gridFor(int id, int side) {
        byte[] memo = LAST_GRID[id];
        if (memo != null && LAST_SIDE[id] == side) {
            return memo;
        }
        long key = ((long) id << 32) | (long) side;
        byte[] grid = GRIDS.get(key);
        if (grid == null) {
            float s = (float) side / (float) SIZE;
            grid = new byte[side * side];
            for (int py = 0; py < side; py++) {
                float y = (py + 0.5F) / s;
                for (int px = 0; px < side; px++) {
                    float x = (px + 0.5F) / s;
                    float cover = 0.5F - shape(id, x, y) * s;
                    grid[py * side + px] = (byte) (cover <= 0.0F ? 0
                            : (cover >= 1.0F ? 255 : (int) (cover * 255.0F + 0.5F)));
                }
            }
            if (GRIDS.size() > MAX_GRIDS) {
                GRIDS.clear();
            }
            GRIDS.put(key, grid);
        }
        LAST_SIDE[id] = side;
        LAST_GRID[id] = grid;
        return grid;
    }

    private static final float OUTLINE = 1.25F;

    private static float shape(int id, float x, float y) {
        switch (id) {
            case GLOBE: {
                float silhouette = ring(x, y, 6.0F, 6.0F, 5.0F, OUTLINE + 0.05F);
                float sphere = disc(x, y, 6.0F, 6.0F, 5.0F);
                float equator = inside(capsule(x, y, 1.2F, 6.0F, 10.8F, 6.0F, OUTLINE - 0.45F), sphere);
                float meridian = inside(ellipseRing(x, y, 6.0F, 6.0F, 2.2F, 5.0F, OUTLINE - 0.55F), sphere);
                return Math.min(silhouette, Math.min(equator, meridian));
            }
            case CRATE: {
                float body = roundedOutline(x, y, 1.2F, 3.1F, 10.8F, 10.5F, 1.5F, OUTLINE);
                float lid = capsule(x, y, 1.4F, 2.2F, 10.6F, 2.2F, OUTLINE);
                float label = roundedOutline(x, y, 4.3F, 5.1F, 7.7F, 7.3F, 0.8F, OUTLINE - 0.2F);
                return Math.min(body, Math.min(lid, label));
            }
            case BUBBLE: {
                float shell = roundedOutline(x, y, 1.2F, 2.0F, 10.8F, 8.4F, 2.5F, OUTLINE);
                float tail = polygon(x, y, new float[]{2.8F, 8.0F, 2.6F, 10.5F, 5.5F, 8.2F}, 0.5F);
                float dotA = disc(x, y, 3.8F, 5.1F, 0.55F);
                float dotB = disc(x, y, 6.0F, 5.1F, 0.55F);
                float dotC = disc(x, y, 8.2F, 5.1F, 0.55F);
                return Math.min(Math.min(shell, tail), Math.min(dotA, Math.min(dotB, dotC)));
            }
            case GEAR: {

                float best = Math.min(ring(x, y, 6.0F, 6.0F, 2.5F, OUTLINE + 0.15F),
                        ring(x, y, 6.0F, 6.0F, 3.9F, OUTLINE + 0.1F));
                for (int t = 0; t < 8; t++) {
                    double angle = t * Math.PI / 4.0;
                    float tx = (float) (Math.cos(angle) * 4.4F);
                    float ty = (float) (Math.sin(angle) * 4.4F);
                    best = Math.min(best, tooth(x, y, 6.0F + tx, 6.0F + ty, (float) angle));
                }
                return best;
            }
            case SEARCH: {
                float glass = ring(x, y, 4.9F, 4.9F, 3.2F, OUTLINE);
                float handle = capsule(x, y, 7.2F, 7.2F, 10.3F, 10.3F, OUTLINE + 0.35F);
                return Math.min(glass, handle);
            }
            case CLOSE: {

                return Math.min(capsule(x, y, 2.4F, 2.4F, 9.6F, 9.6F, OUTLINE + 0.1F),
                        capsule(x, y, 9.6F, 2.4F, 2.4F, 9.6F, OUTLINE + 0.1F));
            }
            case BACK:
                return chevron(x, y, -1.0F);
            case FORWARD:
                return chevron(x, y, 1.0F);
            case SPARKLE: {
                float[] star = new float[16];
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4.0 - Math.PI / 2.0;
                    float radius = (i & 1) == 0 ? 5.2F : 1.5F;
                    star[i * 2] = 6.0F + (float) Math.cos(angle) * radius;
                    star[i * 2 + 1] = 6.0F + (float) Math.sin(angle) * radius;
                }
                return polygon(x, y, star, 0.55F);
            }
            case TRASH: {
                float lid = capsule(x, y, 1.9F, 2.9F, 10.1F, 2.9F, OUTLINE);
                float handle = capsule(x, y, 4.6F, 1.4F, 7.4F, 1.4F, OUTLINE - 0.2F);
                float bin = roundedOutline(x, y, 2.7F, 4.1F, 9.3F, 10.7F, 1.2F, OUTLINE);
                float ribA = capsule(x, y, 4.7F, 5.7F, 4.7F, 9.3F, OUTLINE - 0.4F);
                float ribB = capsule(x, y, 7.3F, 5.7F, 7.3F, 9.3F, OUTLINE - 0.4F);
                return Math.min(Math.min(lid, handle), Math.min(bin, Math.min(ribA, ribB)));
            }
            case STACK: {

                float front = roundedOutline(x, y, 1.3F, 3.2F, 8.8F, 11.0F, 1.3F, OUTLINE);
                float backTop = capsule(x, y, 3.5F, 1.5F, 10.4F, 1.5F, OUTLINE);
                float backEdge = capsule(x, y, 10.4F, 1.5F, 10.4F, 8.3F, OUTLINE);
                return Math.min(front, Math.min(backTop, backEdge));
            }
            case SOUND: {
                float cone = polygon(x, y, new float[]{
                        1.6F, 4.7F, 4.2F, 4.7F, 7.0F, 2.2F,
                        7.0F, 9.8F, 4.2F, 7.3F, 1.6F, 7.3F}, 0.45F);

                float near = Math.max(ring(x, y, 7.4F, 6.0F, 2.4F, OUTLINE - 0.15F), 6.2F - x);
                float far = Math.max(ring(x, y, 7.4F, 6.0F, 4.5F, OUTLINE - 0.15F), 6.6F - x);
                return Math.min(cone, Math.min(near, far));
            }
            case DROPLET: {

                float bowl = disc(x, y, 6.0F, 7.0F, 3.6F);
                float crown = polygon(x, y, new float[]{6.0F, 1.4F, 2.7F, 6.8F, 9.3F, 6.8F}, 0.6F);
                float drop = Math.min(bowl, crown);
                return Math.max(drop, -disc(x, y, 4.5F, 8.1F, 1.0F));
            }
            case CHECK: {

                return Math.min(capsule(x, y, 3.0F, 7.0F, 5.0F, 10.0F, OUTLINE + 0.4F),
                        capsule(x, y, 5.0F, 10.0F, 9.5F, 4.0F, OUTLINE + 0.4F));
            }
            case LOCK: {

                float shackle = Math.max(ring(x, y, 6.0F, 5.3F, 2.45F, OUTLINE), y - 5.3F);
                float body = roundedBox(x, y, 2.7F, 5.2F, 9.3F, 10.7F, 1.1F);
                float keyhole = Math.max(body, -disc(x, y, 6.0F, 7.8F, 0.9F));
                return Math.min(shackle, keyhole);
            }
            case SWORD: {

                float blade = capsule(x, y, 4.6F, 7.4F, 10.2F, 1.8F, OUTLINE + 0.4F);
                float guard = capsule(x, y, 2.8F, 6.0F, 5.6F, 8.8F, OUTLINE + 0.1F);
                float grip = capsule(x, y, 3.6F, 8.4F, 2.4F, 9.6F, OUTLINE + 0.1F);
                float pommel = disc(x, y, 2.1F, 9.9F, 0.85F);
                return Math.min(Math.min(blade, guard), Math.min(grip, pommel));
            }
            case SHIELD:
                return polygon(x, y, new float[]{
                        2.4F, 2.0F, 9.6F, 2.0F, 9.6F, 5.4F, 6.0F, 10.6F, 2.4F, 5.4F}, 1.2F);
            case HEART: {
                float lobeL = disc(x, y, 4.1F, 4.4F, 2.6F);
                float lobeR = disc(x, y, 7.9F, 4.4F, 2.6F);
                float point = polygon(x, y, new float[]{2.2F, 5.2F, 9.8F, 5.2F, 6.0F, 10.6F}, 0.8F);
                return Math.min(lobeL, Math.min(lobeR, point));
            }
            case GEM:

                return polygon(x, y, new float[]{
                        4.2F, 2.2F, 7.8F, 2.2F, 9.8F, 4.6F, 6.0F, 10.4F, 2.2F, 4.6F}, 0.7F);
            case ZAP:
                return polygon(x, y, new float[]{
                        7.4F, 1.4F, 3.0F, 7.0F, 5.3F, 7.0F, 4.2F, 10.6F, 9.0F, 4.6F, 6.5F, 4.6F}, 0.6F);
            case PAW: {

                float pad = disc(x, y, 6.0F, 7.6F, 2.7F);
                float toeA = disc(x, y, 3.2F, 5.2F, 1.2F);
                float toeB = disc(x, y, 6.0F, 4.0F, 1.2F);
                float toeC = disc(x, y, 8.8F, 5.2F, 1.2F);
                return Math.min(pad, Math.min(toeA, Math.min(toeB, toeC)));
            }
            case ALERT: {

                float bar = polygon(x, y, new float[]{4.9F, 1.8F, 7.1F, 1.8F, 6.6F, 7.0F, 5.4F, 7.0F}, 0.6F);
                float dot = disc(x, y, 6.0F, 9.3F, 1.3F);
                return Math.min(bar, dot);
            }
            case WIND: {

                float top = capsule(x, y, 2.4F, 4.2F, 8.0F, 4.2F, 1.5F);
                float mid = capsule(x, y, 2.0F, 6.6F, 9.6F, 6.6F, 1.5F);
                float low = capsule(x, y, 3.4F, 8.9F, 7.4F, 8.9F, 1.5F);
                float curl = capsule(x, y, 8.0F, 4.2F, 9.2F, 3.0F, 1.3F);
                return Math.min(Math.min(top, mid), Math.min(low, curl));
            }
            case COPIES: {

                float front = roundedBox(x, y, 1.6F, 3.4F, 8.6F, 10.6F, 1.4F);
                float back = roundedBox(x, y, 3.4F, 1.4F, 10.4F, 8.6F, 1.4F);
                float backRim = Math.max(back, -roundedBox(x, y, 1.0F, 2.8F, 9.2F, 11.2F, 1.6F));
                return Math.min(front, backRim);
            }
            case STAR:
                return polygon(x, y, STAR_POINTS, 0.45F);
            case BOOK: {
                float left = polygon(x, y, BOOK_LEFT, 0.4F);
                float right = polygon(x, y, BOOK_RIGHT, 0.4F);
                float gutter = capsule(x, y, 6.0F, 3.3F, 6.0F, 9.9F, 0.55F);
                return Math.max(Math.min(left, right), -gutter);
            }
            default:
                return 9999.0F;
        }
    }

    private static float chevron(float x, float y, float direction) {
        float tipX = 6.0F + 3.5F * direction;
        float tailX = 6.0F - 3.1F * direction;
        float w = OUTLINE + 0.1F;
        return Math.min(capsule(x, y, tailX, 2.4F, tipX - 0.4F * direction, 6.0F, w),
                capsule(x, y, tailX, 9.6F, tipX - 0.4F * direction, 6.0F, w));
    }

    private static float disc(float x, float y, float cx, float cy, float r) {
        return (float) Math.hypot(x - cx, y - cy) - r;
    }

    private static float ring(float x, float y, float cx, float cy, float r, float thickness) {
        return Math.abs(disc(x, y, cx, cy, r)) - thickness / 2.0F;
    }

    private static float inside(float distance, float discDistance) {
        return Math.max(distance, discDistance);
    }

    private static float capsule(float x, float y, float ax, float ay,
                                 float bx, float by, float thickness) {
        return segmentDistance(x, y, ax, ay, bx, by) - thickness / 2.0F;
    }

    private static float roundedOutline(float x, float y, float x0, float y0,
                                        float x1, float y1, float radius, float thickness) {
        return Math.abs(roundedBox(x, y, x0, y0, x1, y1, radius)) - thickness / 2.0F;
    }

    private static float roundedBox(float x, float y, float x0, float y0,
                                    float x1, float y1, float radius) {
        float hx = Math.max(0.0F, (x1 - x0) / 2.0F - radius);
        float hy = Math.max(0.0F, (y1 - y0) / 2.0F - radius);
        float dx = Math.abs(x - (x0 + x1) / 2.0F) - hx;
        float dy = Math.abs(y - (y0 + y1) / 2.0F) - hy;
        return (float) Math.hypot(Math.max(dx, 0.0F), Math.max(dy, 0.0F))
                + Math.min(Math.max(dx, dy), 0.0F) - radius;
    }

    private static float tooth(float x, float y, float cx, float cy, float angle) {
        float dx = x - cx;
        float dy = y - cy;
        float cos = (float) Math.cos(-angle);
        float sin = (float) Math.sin(-angle);
        return roundedBox(dx * cos - dy * sin, dx * sin + dy * cos, -1.05F, -0.8F, 1.05F, 0.8F, 0.4F);
    }

    private static float ellipseRing(float x, float y, float cx, float cy,
                                     float rx, float ry, float thickness) {
        return Math.abs(((float) Math.hypot((x - cx) / rx, (y - cy) / ry) - 1.0F) * Math.min(rx, ry))
                - thickness / 2.0F;
    }

    private static float polygon(float x, float y, float[] points, float radius) {
        int n = points.length / 2;
        boolean inside = false;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float ax = points[i * 2];
            float ay = points[i * 2 + 1];
            int next = (i + 1) % n;
            float bx = points[next * 2];
            float by = points[next * 2 + 1];
            if ((ay > y) != (by > y) && ax + (y - ay) / (by - ay) * (bx - ax) > x) {
                inside = !inside;
            }
            nearest = Math.min(nearest, segmentDistance(x, y, ax, ay, bx, by));
        }
        return (inside ? -nearest : nearest) - radius;
    }

    private static float segmentDistance(float x, float y, float ax, float ay,
                                         float bx, float by) {
        float vx = bx - ax;
        float vy = by - ay;
        float wx = x - ax;
        float wy = y - ay;
        float lengthSquared = vx * vx + vy * vy;
        float t = lengthSquared <= 0.0001F ? 0.0F : clamp01((wx * vx + wy * vy) / lengthSquared);
        return (float) Math.hypot(wx - vx * t, wy - vy * t);
    }

    private static float clamp01(float value) {
        return value < 0.0F ? 0.0F : (value > 1.0F ? 1.0F : value);
    }
}
