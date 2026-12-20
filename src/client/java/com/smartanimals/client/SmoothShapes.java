package com.smartanimals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

public final class SmoothShapes {

    private static final Map<Long, Plan> PLANS =
            new LinkedHashMap<>(512, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, Plan> eldest) {
                    return size() > MAX_PLANS;
                }
            };
    private static final int MAX_PLANS = 384;
    private static final Map<Long, ShadowPlan> SHADOW_PLANS =
            new LinkedHashMap<>(64, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, ShadowPlan> eldest) {
                    return size() > 64;
                }
            };
    private static final Map<Long, Double> CORNER_AREAS = new LinkedHashMap<>(1024, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Double> eldest) {
            return size() > 8192;
        }
    };

    private SmoothShapes() {
    }

    private static float cachedScale = 1.0F;
    private static int cachedScaleGuiWidth = -1;
    private static int cachedScaleWindowWidth = -1;

    public static float scale(GuiGraphicsExtractor g) {
        int guiWidth = g.guiWidth();
        if (guiWidth <= 0) {
            return 1.0F;
        }
        int windowWidth = Minecraft.getInstance().getWindow().getWidth();
        if (guiWidth == cachedScaleGuiWidth && windowWidth == cachedScaleWindowWidth) {
            return cachedScale;
        }
        float s = (float) windowWidth / (float) guiWidth;
        cachedScale = Float.isFinite(s) && s > 0.0F ? s : 1.0F;
        cachedScaleGuiWidth = guiWidth;
        cachedScaleWindowWidth = windowWidth;
        return cachedScale;
    }

    private static final int SPANS_PER_STRATUM = 64;
    private static int spanBudget = SPANS_PER_STRATUM;

    public static void deviceFill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1,
                                  int color) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        if (spanBatch != null) {
            spanBatch.add(x0, y0, x1, y1, color);
            return;
        }
        submitSpan(g, x0, y0, x1, y1, color);
    }

    private static SpanBatchCompat spanBatch;

    private static GuiGraphicsExtractor spanFrame;
    private static final List<SpanBatchCompat> spanFree = new ArrayList<>();
    private static final List<SpanBatchCompat> spanLive = new ArrayList<>();

    public static void beginSpans(GuiGraphicsExtractor g) {
        if (g != spanFrame) {
            spanFrame = g;
            spanFree.addAll(spanLive);
            spanLive.clear();
        }
        SpanBatchCompat batch = spanFree.isEmpty()
                ? new SpanBatchCompat()
                : spanFree.remove(spanFree.size() - 1);
        batch.begin(g.pose(), g.scissorStack.peek());
        spanLive.add(batch);
        spanBatch = batch;
    }

    public static void endSpans(GuiGraphicsExtractor g) {
        SpanBatchCompat batch = spanBatch;
        spanBatch = null;
        if (batch != null && !batch.isEmpty()) {
            if (--spanBudget <= 0) {
                g.guiRenderState.nextStratum();
                spanBudget = SPANS_PER_STRATUM;
            }
            batch.submit(g);
        }
    }

    private static void submitSpan(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1,
                                   int color) {
        if (--spanBudget <= 0) {
            g.guiRenderState.nextStratum();
            spanBudget = SPANS_PER_STRATUM;
        }
        SpanBatchCompat.submitSpan(g, x0, y0, x1, y1, color);
    }

    public static void roundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                   int radius, int color) {
        roundedRect(g, x, y, w, h, radius, true, true, color);
    }

    public static void roundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                   int radius, boolean roundTop, boolean roundBottom,
                                   int color) {
        if (w <= 0 || h <= 0 || alphaOf(color) == 0) {
            return;
        }
        float s = scale(g);
        int xi = Math.round(x * s);
        int yi = Math.round(y * s);
        int wid = Math.max(1, Math.round(w * s));
        int hei = Math.max(1, Math.round(h * s));
        int r = Math.max(0, Math.round(radius * s));
        int rt = roundTop ? Math.min(r, Math.min(wid, hei) / 2) : 0;
        int rb = roundBottom ? Math.min(r, Math.min(wid, hei) / 2) : 0;
        if (rt == 0 && rb == 0) {
            Matrix3x2fStack square = g.pose();
            square.pushMatrix();
            square.scale(1.0F / s, 1.0F / s);
            beginSpans(g);
            deviceFill(g, xi, yi, xi + wid, yi + hei, color);
            square.popMatrix();
            endSpans(g);
            return;
        }

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        Plan plan = planFor(wid, hei, rt, rb);
        int base = alphaOf(color);
        int rgb = color & 0xFFFFFF;
        for (int i = 0; i < plan.count; i++) {
            int row = plan.rows[i];
            int alpha = plan.coverage[i] >= 255
                    ? base
                    : (base * plan.coverage[i] + 127) / 255;
            if (alpha > 0) {
                deviceFill(g, xi + plan.left[i], yi + row, xi + plan.right[i],
                        yi + plan.rowsEnd[i], (alpha << 24) | rgb);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    private static Plan planFor(int wid, int hei, int rt, int rb) {
        long key = ((long) wid << 48) ^ ((long) hei << 32) ^ ((long) rt << 16) ^ (long) rb;
        Plan cached = PLANS.get(key);
        if (cached != null) {
            return cached;
        }
        Plan built = buildPlan(wid, hei, rt, rb);
        PLANS.put(key, built);
        return built;
    }

    private static Plan buildPlan(int wid, int hei, int rt, int rb) {
        int budget = 1 + 12 * (rt + rb);
        int[] rows = new int[budget];
        int[] rowsEnd = new int[budget];
        int[] left = new int[budget];
        int[] right = new int[budget];
        int[] coverage = new int[budget];
        int count = 0;

        if (hei - rt - rb > 0) {
            count = emit(rows, rowsEnd, left, right, coverage, count,
                    rt, hei - rb, 0, wid, 255);
        }
        count = appendBand(rows, rowsEnd, left, right, coverage, count, wid, hei, rt, true);
        count = appendBand(rows, rowsEnd, left, right, coverage, count, wid, hei, rb, false);

        return new Plan(copy(rows, count), copy(rowsEnd, count), copy(left, count),
                copy(right, count), copy(coverage, count), count);
    }

    private static int appendBand(int[] rows, int[] rowsEnd, int[] left, int[] right,
                                  int[] coverage, int count, int wid, int hei,
                                  int band, boolean atTop) {
        for (int i = 0; i < band; i++) {
            int y = atTop ? i : hei - 1 - i;
            int first = (int) Math.floor(arcInset(i + 1.0, band));
            int full = Math.min(wid / 2, (int) Math.ceil(arcInset(i, band)));
            for (int x = first; x < full; x++) {
                int cov = cov255(cornerArea(x, i, band));
                count = emit(rows, rowsEnd, left, right, coverage, count,
                        y, y + 1, x, x + 1, cov);
                count = emit(rows, rowsEnd, left, right, coverage, count,
                        y, y + 1, wid - x - 1, wid - x, cov);
            }
            count = emit(rows, rowsEnd, left, right, coverage, count,
                    y, y + 1, full, wid - full, 255);
        }
        return count;
    }

    private static int emit(int[] rows, int[] rowsEnd, int[] left, int[] right,
                            int[] coverage, int count, int fromRow, int toRow,
                            int l, int r, int cov) {
        if (cov <= 0 || r <= l || toRow <= fromRow) {
            return count;
        }
        rows[count] = fromRow;
        rowsEnd[count] = toRow;
        left[count] = l;
        right[count] = r;
        coverage[count] = cov;
        return count + 1;
    }

    private static double cornerArea(int x, int y, int radius) {
        if (x < 0 || y < 0) return 0.0;
        if (x >= radius || y >= radius) return 1.0;
        double a = radius - x - 1.0;
        double b = a + 1.0;
        double c = radius - y - 1.0;
        double d = c + 1.0;
        double rr = (double) radius * radius;
        if (b * b + d * d <= rr) return 1.0;
        if (a * a + c * c >= rr) return 0.0;
        long key = ((long) radius << 42) | ((long) y << 21) | x;
        Double cached = CORNER_AREAS.get(key);
        if (cached != null) return cached;
        double fullEnd = Math.sqrt(Math.max(0.0, rr - d * d));
        double partialEnd = Math.sqrt(Math.max(0.0, rr - c * c));
        double lo = Math.max(a, fullEnd);
        double hi = Math.min(b, partialEnd);
        double area = Math.max(0.0, Math.min(b, fullEnd) - a);
        if (hi > lo) {
            area += circleIntegral(hi, radius) - circleIntegral(lo, radius) - c * (hi - lo);
        }
        area = Math.max(0.0, Math.min(1.0, area));
        CORNER_AREAS.put(key, area);
        return area;
    }

    private static double circleIntegral(double x, int radius) {
        double rr = (double) radius * radius;
        return 0.5 * (x * Math.sqrt(Math.max(0.0, rr - x * x))
                + rr * Math.asin(Math.min(1.0, x / radius)));
    }

    private static int cov255(double cover) {
        if (cover <= 0.0) {
            return 0;
        }
        if (cover >= 0.999) {
            return 255;
        }
        return (int) Math.round(255.0 * cover);
    }

    private static int[] copy(int[] source, int count) {
        int[] out = new int[count];
        System.arraycopy(source, 0, out, 0, count);
        return out;
    }

    private record Plan(int[] rows, int[] rowsEnd, int[] left, int[] right,
                        int[] coverage, int count) {
    }

    public static void roundedRectShaded(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                        int radius, IntUnaryOperator colorAtGuiRow) {
        if (w <= 0 || h <= 0) {
            return;
        }
        float s = scale(g);
        int xi = Math.round(x * s);
        int yi = Math.round(y * s);
        int wid = Math.max(1, Math.round(w * s));
        int hei = Math.max(1, Math.round(h * s));
        int r = Math.max(0, Math.round(radius * s));
        int band = Math.min(r, hei / 2);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int row = 0; row < hei; row++) {
            double inset = 0.0;
            if (row < band) {
                inset = arcInset(row + 0.5, band);
            } else if (row >= hei - band) {
                inset = arcInset(hei - 1 - row + 0.5, band);
            }
            int color = colorAtGuiRow.applyAsInt((int) (row / s));
            fillSpan(g, xi + inset, xi + wid - inset, yi + row, color);
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void roundedRectClipped(GuiGraphicsExtractor g,
                                           int x, int y, int w, int h, int radius,
                                           int clipX, int clipY, int clipW, int clipH,
                                           int clipR, int color) {
        if (w <= 0 || h <= 0 || alphaOf(color) == 0) {
            return;
        }
        float s = scale(g);
        int xi = Math.round(x * s);
        int yi = Math.round(y * s);
        int wid = Math.max(1, Math.round(w * s));
        int hei = Math.max(1, Math.round(h * s));
        int r = Math.max(0, Math.round(radius * s));
        int cx = Math.round(clipX * s);
        int cy = Math.round(clipY * s);
        int cwid = Math.max(1, Math.round(clipW * s));
        int chei = Math.max(1, Math.round(clipH * s));
        int cr = Math.max(0, Math.round(clipR * s));

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int row = 0; row < hei; row++) {
            int y0 = yi + row;

            double clipInset = 0.0;
            int cband = Math.min(cr, chei / 2);
            if (row < cband) {
                clipInset = arcInset(row + 0.5, cband);
            } else if (row >= chei - cband) {
                clipInset = arcInset(chei - 1 - row + 0.5, cband);
            }
            double clipLeft = cx + clipInset;
            double clipRight = cx + cwid - clipInset;

            double shineInset = 0.0;
            int sband = Math.min(r, hei / 2);
            if (row < sband) {
                shineInset = arcInset(row + 0.5, sband);
            }

            double left = Math.max(xi + shineInset, clipLeft);
            double right = Math.min(xi + wid - shineInset, clipRight);
            if (right > left) {
                fillSpan(g, left, right, y0, color);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void circleClipped(GuiGraphicsExtractor g,
                                     double ccx, double ccy, double radius, int color,
                                     int clipX, int clipY, int clipW, int clipH, int clipR) {
        if (radius <= 0.0 || alphaOf(color) == 0) {
            return;
        }
        float s = scale(g);
        double r = radius * s;
        double X = ccx * s;
        double Y = ccy * s;
        int cx = Math.round(clipX * s);
        int cy = Math.round(clipY * s);
        int cwid = Math.max(1, Math.round(clipW * s));
        int chei = Math.max(1, Math.round(clipH * s));
        int cr = Math.max(0, Math.round(clipR * s));
        int rows = (int) Math.ceil(2.0 * r);

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        int top = (int) Math.floor(Y - r);
        for (int row = 0; row < rows; row++) {
            int y0 = top + row;
            double dy = row + 0.5 - (Y - top);
            double half = Math.sqrt(Math.max(0.0, r * r - dy * dy));

            int crow = y0 - cy;
            double clipInset = 0.0;
            int cband = Math.min(cr, chei / 2);
            if (crow < cband) {
                clipInset = arcInset(crow + 0.5, cband);
            } else if (crow >= chei - cband) {
                clipInset = arcInset(chei - 1 - crow + 0.5, cband);
            }
            double left = Math.max(X - half, cx + clipInset);
            double right = Math.min(X + half, cx + cwid - clipInset);
            if (right > left) {
                fillSpan(g, left, right, y0, color);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void dropShadow(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                  int radius, int spread, int rgb, int peakAlpha) {
        dropShadow(g, x, y, w, h, radius, spread, Math.max(1, spread / 2), rgb, peakAlpha);
    }

    public static void dropShadow(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                  int radius, int spread, int drop, int rgb, int peakAlpha) {
        if (w <= 0 || h <= 0 || spread <= 0 || peakAlpha <= 0) {
            return;
        }
        float s = scale(g);
        int left = Math.round(x * s);
        int top = Math.round(y * s);
        int width = Math.max(1, Math.round(w * s));
        int height = Math.max(1, Math.round(h * s));
        int shift = Math.round(drop * s);
        int reach = Math.max(2, Math.round(spread * s));
        int inset = Math.max(0, Math.min(Math.round(radius * s),
                Math.min(width / 2, height / 2)));
        ShadowPlan plan = shadowPlan(width, height, inset, reach, shift);
        int base = Math.min(255, peakAlpha);
        int shade = rgb & 0xFFFFFF;

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int i = 0; i < plan.count; i++) {
            int p = i * 5;
            int alpha = (plan.data[p + 4] * base + 127) / 255;
            if (alpha > 0) {
                deviceFill(g, left + plan.data[p], top + plan.data[p + 1],
                        left + plan.data[p + 2], top + plan.data[p + 3],
                        (alpha << 24) | shade);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    private static ShadowPlan shadowPlan(int width, int height, int inset, int reach, int shift) {
        long key = ((long) width << 44) | ((long) height << 24)
                | ((long) inset << 16) | ((long) reach << 8) | shift;
        ShadowPlan cached = SHADOW_PLANS.get(key);
        if (cached != null) {
            return cached;
        }

        ShadowBuilder out = new ShadowBuilder();
        int px0 = shift;
        int py0 = shift;
        int px1 = px0 + width;
        int py1 = py0 + height;
        int coreL = px0 + inset;
        int coreR = px1 - inset;
        int coreT = py0 + inset;
        int coreB = py1 - inset;
        int straightT = Math.max(coreT, inset);
        int straightB = Math.max(straightT, Math.min(coreB, height - inset));
        int bands = 2;
        while (bands < reach
                && (int) (255.0F * falloff((bands + 0.5F) / reach) + 0.5F) > 0) {
            bands++;
        }

        for (int i = 0; i < bands; i++) {
            int alpha = (int) (255.0F * falloff((i + 0.5F) / reach) + 0.5F);
            if (alpha <= 0) {
                break;
            }
            if (i >= shift) {
                out.fillSpanY(px0 - 1 - i, straightT, straightB, alpha);
            }
            out.fillSpanY(px1 + i, straightT, straightB, alpha);
        }

        for (int col = width; col < px1; col++) {
            out.fillSpanY(col, straightT, straightB, 255);
        }

        castSide(out, coreL, coreR, coreB, reach, inset,
                straightB, py1 + bands, true, width, height);
        castSide(out, coreL, coreR, coreT, reach, inset,
                py0 - bands, straightT, false, width, height);
        ShadowPlan built = out.build();
        SHADOW_PLANS.put(key, built);
        return built;
    }

    private static void castSide(ShadowBuilder out, int coreL, int coreR, int coreRow,
                                 int reach, int inset, int firstRow, int endRow,
                                 boolean downward, int width, int height) {
        for (int y = firstRow; y < endRow; y++) {
            float qy = Math.max(0.0F, downward ? y + 0.5F - coreRow : coreRow - y - 0.5F);
            boolean rowInside = y >= 0 && y < height;
            double rowClipL = 0.0;
            double rowClipR = width;
            if (rowInside && inset > 0) {
                double d = Math.min(y + 0.5, height - y - 0.5);
                if (d < inset) {
                    double cut = arcInset(d, inset);
                    rowClipL += cut;
                    rowClipR -= cut;
                }
            }
            int alpha = (int) (255.0F * falloff((qy - inset) / reach) + 0.5F);
            if (!rowInside) {
                out.add(coreL, y, coreR, y + 1, alpha);
            } else {
                shadowSpan(out, coreL, Math.min(coreR, rowClipL), y, alpha);
                shadowSpan(out, Math.max(coreL, rowClipR), coreR, y, alpha);
            }
            castRamp(out, coreL, y, qy, reach, inset, true, rowInside, rowClipL, rowClipR);
            castRamp(out, coreR, y, qy, reach, inset, false, rowInside, rowClipL, rowClipR);
        }
    }

    private static void castRamp(ShadowBuilder out, int edge, int row, float qy,
                                 int reach, int inset, boolean leftward,
                                 boolean rowInside, double clipL, double clipR) {
        int runFirst = 0;
        int runAlpha = -1;
        for (int i = 0; i < reach + inset; i++) {
            float d = (float) Math.hypot(i + 0.5F, qy) - inset;
            int alpha = (int) (255.0F * falloff(d / reach) + 0.5F);
            if (alpha <= 0) {
                if (runAlpha > 0) {
                    emitRamp(out, edge, runFirst, i, row, runAlpha, leftward,
                            rowInside, clipL, clipR);
                }
                return;
            }
            if (alpha == runAlpha) {
                continue;
            }
            if (runAlpha > 0) {
                emitRamp(out, edge, runFirst, i, row, runAlpha, leftward,
                        rowInside, clipL, clipR);
            }
            runFirst = i;
            runAlpha = alpha;
        }
        if (runAlpha > 0) {
            emitRamp(out, edge, runFirst, reach + inset, row, runAlpha, leftward,
                    rowInside, clipL, clipR);
        }
    }

    private static void emitRamp(ShadowBuilder out, int edge, int from, int to, int row,
                                 int alpha, boolean leftward, boolean rowInside,
                                 double clipL, double clipR) {
        double start = leftward ? edge - to : edge + from;
        double end = leftward ? edge - from : edge + to;
        if (rowInside) {
            if (leftward) {
                end = Math.min(end, clipL);
            } else {
                start = Math.max(start, clipR);
            }
        }
        shadowSpan(out, start, end, row, alpha);
    }

    private static void shadowSpan(ShadowBuilder out, double left, double right,
                                   int row, int alpha) {
        if (right <= left || alpha <= 0) return;
        int first = (int) Math.floor(left);
        int last = (int) Math.ceil(right) - 1;
        if (first == last) {
            out.add(first, row, first + 1, row + 1,
                    (int) Math.round(alpha * (right - left)));
            return;
        }
        out.add(first, row, first + 1, row + 1,
                (int) Math.round(alpha * (first + 1 - left)));
        if (last > first + 1) {
            out.add(first + 1, row, last, row + 1, alpha);
        }
        out.add(last, row, last + 1, row + 1,
                (int) Math.round(alpha * (right - last)));
    }

    private record ShadowPlan(int[] data, int count) {
    }

    private static final class ShadowBuilder {
        private int[] data = new int[256];
        private int count;

        void add(int x0, int y0, int x1, int y1, int alpha) {
            if (alpha <= 0 || x1 <= x0 || y1 <= y0) {
                return;
            }
            if ((count + 1) * 5 > data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            int p = count * 5;
            data[p] = x0;
            data[p + 1] = y0;
            data[p + 2] = x1;
            data[p + 3] = y1;
            data[p + 4] = alpha;
            count++;
        }

        void fillSpanY(double column, double fromY, double toY, int alpha) {
            if (alpha <= 0 || toY <= fromY) {
                return;
            }
            int first = (int) Math.floor(fromY);
            int last = (int) Math.ceil(toY);
            int runStart = first;
            int runAlpha = -1;
            for (int row = first; row < last; row++) {
                int a = coverage(alpha, Math.min(toY, row + 1) - Math.max(fromY, row));
                if (a != runAlpha) {
                    if (runAlpha > 0 && row > runStart) {
                        add((int) Math.round(column), runStart,
                                (int) Math.round(column) + 1, row, runAlpha);
                    }
                    runStart = row;
                    runAlpha = a;
                }
            }
            if (runAlpha > 0 && last > runStart) {
                add((int) Math.round(column), runStart,
                        (int) Math.round(column) + 1, last, runAlpha);
            }
        }

        ShadowPlan build() {
            return new ShadowPlan(Arrays.copyOf(data, count * 5), count);
        }
    }

    private static float falloff(float t) {
        if (t <= 0.0F) {
            return 1.0F;
        }
        if (t >= 1.0F) {
            return 0.0F;
        }
        float k = 1.0F - t;
        return k * k;
    }

    public static void roundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                      int radius, boolean roundTop, boolean roundBottom,
                                      int thickness, int color) {
        if (w <= 0 || h <= 0 || alphaOf(color) == 0) {
            return;
        }
        float s = scale(g);
        int xi = Math.round(x * s);
        int yi = Math.round(y * s);
        int wid = Math.max(1, Math.round(w * s));
        int hei = Math.max(1, Math.round(h * s));
        int t = Math.max(1, Math.round(thickness * s));
        int r = Math.max(0, Math.round(radius * s));
        int rt = roundTop ? Math.min(r, Math.min(wid, hei) / 2) : 0;
        int rb = roundBottom ? Math.min(r, Math.min(wid, hei) / 2) : 0;

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        if (rt == 0) {
            deviceFill(g, xi, yi, xi + wid, yi + t, color);
        }
        if (rb == 0) {
            deviceFill(g, xi, yi + hei - t, xi + wid, yi + hei, color);
        }
        int railTop = yi + (rt > 0 ? rt : t);
        int railBottom = yi + hei - (rb > 0 ? rb : t);
        if (railBottom > railTop) {
            deviceFill(g, xi, railTop, xi + t, railBottom, color);
            deviceFill(g, xi + wid - t, railTop, xi + wid, railBottom, color);
        }
        for (int row = 0; row < rt; row++) {
            frameRow(g, xi, wid, yi + row, row + 0.5, rt, t, color);
        }
        for (int row = 0; row < rb; row++) {
            frameRow(g, xi, wid, yi + hei - 1 - row, row + 0.5, rb, t, color);
        }
        pose.popMatrix();
        endSpans(g);
    }

    private static void frameRow(GuiGraphicsExtractor g, int xi, int wid, int row,
                                 double fromEdge, int radius, int thickness, int color) {
        int y = (int) Math.floor(fromEdge);
        int innerRadius = radius - thickness;
        boolean solid = innerRadius <= 0 || y < thickness;
        int first = (int) Math.floor(arcInset(y + 1.0, radius));
        int end = Math.min(wid / 2, solid
                ? (int) Math.ceil(arcInset(y, radius))
                : thickness + (int) Math.ceil(arcInset(y - thickness, innerRadius)));
        int base = alphaOf(color);
        int rgb = color & 0xFFFFFF;
        int runStart = first;
        int runAlpha = -1;
        for (int x = first; x < end; x++) {
            double area = cornerArea(x, y, radius);
            if (!solid) area -= cornerArea(x - thickness, y - thickness, innerRadius);
            int alpha = (int) Math.round(base * Math.max(0.0, area));
            if (alpha != runAlpha) {
                emitRow(g, xi + runStart, xi + x, row, runAlpha, rgb);
                emitRow(g, xi + wid - x, xi + wid - runStart, row, runAlpha, rgb);
                runStart = x;
                runAlpha = alpha;
            }
        }
        emitRow(g, xi + runStart, xi + end, row, runAlpha, rgb);
        emitRow(g, xi + wid - end, xi + wid - runStart, row, runAlpha, rgb);
        if (solid) emitRow(g, xi + end, xi + wid - end, row, base, rgb);
    }

    public static void circle(GuiGraphicsExtractor g, double cx, double cy,
                              double radius, int color) {
        if (radius <= 0.0 || alphaOf(color) == 0) {
            return;
        }
        float s = scale(g);
        double r = radius * s;
        double X = cx * s;
        double Y = cy * s;
        int rows = (int) Math.ceil(2.0 * r);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int row = 0; row < rows; row++) {
            double dy = row + 0.5 - r;
            double half = Math.sqrt(Math.max(0.0, r * r - dy * dy));
            fillSpan(g, X - half, X + half, (int) Math.floor(Y - r) + row, color);
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void ring(GuiGraphicsExtractor g, double cx, double cy, double radius,
                            double thickness, int color) {
        if (radius <= 0.0 || thickness <= 0.0 || alphaOf(color) == 0) {
            return;
        }
        float s = scale(g);
        double outer = radius * s + thickness * s / 2.0;
        double inner = Math.max(0.0, radius * s - thickness * s / 2.0);
        double X = cx * s;
        double Y = cy * s;
        int rows = (int) Math.ceil(2.0 * outer);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int row = 0; row < rows; row++) {
            double dy = row + 0.5 - outer;
            double halfOut = Math.sqrt(Math.max(0.0, outer * outer - dy * dy));
            int y = (int) Math.floor(Y - outer) + row;
            if (inner > 0.0 && Math.abs(dy) < inner) {
                double halfIn = Math.sqrt(inner * inner - dy * dy);
                fillSpan(g, X - halfOut, X - halfIn, y, color);
                fillSpan(g, X + halfIn, X + halfOut, y, color);
            } else {
                fillSpan(g, X - halfOut, X + halfOut, y, color);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void line(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1,
                            double thickness, int color) {
        if (alphaOf(color) == 0 || thickness <= 0.0) {
            return;
        }
        float s = scale(g);
        double ax = x0 * s, ay = y0 * s, bx = x1 * s, by = y1 * s;
        double half = Math.max(0.4, thickness * s * 0.5);
        double dx = bx - ax, dy = by - ay;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        if (Math.abs(dx) >= Math.abs(dy)) {
            if (Math.abs(dx) < 1.0) {
                fillSpanY(g, ax, ay - half, ay + half, color);
            } else {
                double k = dy / dx;
                int first = (int) Math.floor(Math.min(ax, bx));
                int last = (int) Math.ceil(Math.max(ax, bx));
                for (int col = first; col <= last; col++) {
                    double c = col + 0.5;
                    double cy = ay + k * (c - ax);
                    fillSpanY(g, c, cy - half, cy + half, color);
                }
            }
        } else {
            if (Math.abs(dy) < 1.0) {
                fillSpan(g, ax - half, ax + half, (int) Math.floor(ay), color);
            } else {
                double k = dx / dy;
                int first = (int) Math.floor(Math.min(ay, by));
                int last = (int) Math.ceil(Math.max(ay, by));
                for (int row = first; row <= last; row++) {
                    double c = row + 0.5;
                    double cx = ax + k * (c - ay);
                    fillSpan(g, cx - half, cx + half, row, color);
                }
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void gradientStrip(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                    int radius, boolean roundLeft, boolean roundRight,
                                    IntUnaryOperator colorAtGuiColumn) {
        if (w <= 0 || h <= 0) {
            return;
        }
        float s = scale(g);
        int xi = Math.round(x * s);
        int yi = Math.round(y * s);
        int wid = Math.max(1, Math.round(w * s));
        int hei = Math.max(1, Math.round(h * s));
        int rGui = Math.min(Math.max(0, radius), h / 2);
        int lr = roundLeft ? Math.min(rGui, w) : 0;
        int rr = roundRight ? Math.min(rGui, Math.max(0, w - lr)) : 0;

        int bandL = lr > 0 ? Math.max(1, Math.round(lr * s)) : 0;
        int bandR = rr > 0 ? Math.max(1, Math.round(rr * s)) : 0;

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);

        for (int col = 0; col < bandL; col++) {
            double inset = arcInset(col + 0.5, bandL);
            int color = colorAtGuiColumn.applyAsInt((int) (col / s));
            fillSpanY(g, xi + col, yi + inset, yi + hei - inset, color);
        }

        for (int col = 0; col < bandR; col++) {
            double inset = arcInset(col + 0.5, bandR);
            int color = colorAtGuiColumn.applyAsInt(w - 1 - (int) (col / s));
            fillSpanY(g, xi + wid - 1 - col, yi + inset, yi + hei - inset, color);
        }

        int bodyFrom = bandL;
        int bodyTo = wid - bandR;
        int col = bodyFrom;
        while (col < bodyTo) {
            int guiCol = (int) (col / s);
            int color = colorAtGuiColumn.applyAsInt(guiCol);
            int nextGui = (int) Math.ceil((guiCol + 1) * s);
            int runEnd = nextGui > col ? Math.min(bodyTo, nextGui) : col + 1;
            if (alphaOf(color) != 0) {
                deviceFill(g, xi + col, yi, xi + runEnd, yi + hei, color);
            }
            col = runEnd;
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void fadedBar(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                int rgb, int peakAlpha) {
        if (w <= 0 || h <= 0 || peakAlpha <= 0) {
            return;
        }
        float s = scale(g);
        int dx = Math.round(x * s);
        int dy = Math.round(y * s);
        int dw = Math.max(1, Math.round(w * s));
        int dh = Math.max(1, Math.round(h * s));
        int steps = stepCount(dw);
        int base = Math.min(255, peakAlpha);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int i = 0; i < steps; i++) {
            int from = (int) ((long) dw * i / steps);
            int to = (int) ((long) dw * (i + 1) / steps);
            if (to <= from) {
                continue;
            }
            int alpha = (int) (base * envelope((i + 0.5F) / steps) + 0.5F);
            if (alpha > 0) {
                deviceFill(g, dx + from, dy, dx + to, dy + dh, (alpha << 24) | rgb);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void fadedRail(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                 int rgb, int peakAlpha) {
        if (w <= 0 || h <= 0 || peakAlpha <= 0) {
            return;
        }
        float s = scale(g);
        int dx = Math.round(x * s);
        int dy = Math.round(y * s);
        int dw = Math.max(1, Math.round(w * s));
        int dh = Math.max(1, Math.round(h * s));
        int steps = stepCount(dh);
        int base = Math.min(255, peakAlpha);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int i = 0; i < steps; i++) {
            int from = (int) ((long) dh * i / steps);
            int to = (int) ((long) dh * (i + 1) / steps);
            if (to <= from) {
                continue;
            }
            int alpha = (int) (base * envelope((i + 0.5F) / steps) + 0.5F);
            if (alpha > 0) {
                deviceFill(g, dx, dy + from, dx + dw, dy + to, (alpha << 24) | rgb);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    public static void fadedVeil(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                 int rgb, int peakAlpha, boolean heavyAtTop) {
        if (w <= 0 || h <= 0 || peakAlpha <= 0) {
            return;
        }
        float s = scale(g);
        int dx = Math.round(x * s);
        int dy = Math.round(y * s);
        int dw = Math.max(1, Math.round(w * s));
        int dh = Math.max(1, Math.round(h * s));

        int steps = Math.max(3, Math.min(20, dh));
        int base = Math.min(255, peakAlpha);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(1.0F / s, 1.0F / s);
        beginSpans(g);
        for (int i = 0; i < steps; i++) {
            int from = (int) ((long) dh * i / steps);
            int to = (int) ((long) dh * (i + 1) / steps);
            if (to <= from) {
                continue;
            }
            float t = (i + 0.5F) / steps;
            float k = heavyAtTop ? t : 1.0F - t;
            int alpha = (int) (base * (1.0F - k) * (1.0F - k) + 0.5F);
            if (alpha > 0) {
                deviceFill(g, dx, dy + from, dx + dw, dy + to, (alpha << 24) | rgb);
            }
        }
        pose.popMatrix();
        endSpans(g);
    }

    private static int stepCount(int deviceSpan) {
        return Math.max(3, Math.min(22, deviceSpan / 14));
    }

    private static float envelope(float t) {
        float e = (float) Math.sin(t * Math.PI);
        return e * e;
    }

    public static double arcInset(double fromEdgeCenter, double radius) {
        if (radius <= 0.0) {
            return 0.0;
        }
        double d = radius - fromEdgeCenter;
        double chord = Math.sqrt(Math.max(0.0, radius * radius - d * d));
        return Math.max(0.0, radius - chord);
    }

    private static void fillSpan(GuiGraphicsExtractor g, double left, double right,
                                 int row, int color) {
        int baseA = alphaOf(color);
        if (baseA == 0 || right <= left) {
            return;
        }
        int rgb = color & 0xFFFFFF;
        int first = (int) Math.floor(left);
        int last = (int) Math.ceil(right);
        int runStart = first;
        int runAlpha = -1;
        for (int col = first; col < last; col++) {
            int alpha = coverage(baseA, Math.min(right, col + 1) - Math.max(left, col));
            if (alpha != runAlpha) {
                emitRow(g, runStart, col, row, runAlpha, rgb);
                runStart = col;
                runAlpha = alpha;
            }
        }
        emitRow(g, runStart, last, row, runAlpha, rgb);
    }

    private static void fillSpanY(GuiGraphicsExtractor g, double column, double fromY,
                                  double toY, int color) {
        int baseA = alphaOf(color);
        if (baseA == 0 || toY <= fromY) {
            return;
        }
        int rgb = color & 0xFFFFFF;
        int first = (int) Math.floor(fromY);
        int last = (int) Math.ceil(toY);
        int runStart = first;
        int runAlpha = -1;
        for (int row = first; row < last; row++) {
            int alpha = coverage(baseA, Math.min(toY, row + 1) - Math.max(fromY, row));
            if (alpha != runAlpha) {
                if (runAlpha > 0 && row > runStart) {
                    deviceFill(g, (int) Math.round(column), runStart,
                            (int) Math.round(column) + 1, row, (runAlpha << 24) | rgb);
                }
                runStart = row;
                runAlpha = alpha;
            }
        }
        if (runAlpha > 0 && last > runStart) {
            deviceFill(g, (int) Math.round(column), runStart,
                    (int) Math.round(column) + 1, last, (runAlpha << 24) | rgb);
        }
    }

    private static void emitRow(GuiGraphicsExtractor g, int from, int to, int row,
                                int alpha, int rgb) {
        if (alpha > 0 && to > from) {
            deviceFill(g, from, row, to, row + 1, (alpha << 24) | rgb);
        }
    }

    private static int coverage(int baseAlpha, double cover) {
        if (cover <= 0.0) {
            return 0;
        }
        if (cover >= 0.999) {
            return baseAlpha;
        }
        return (int) Math.round(baseAlpha * cover);
    }

    public static void focusRing(GuiGraphicsExtractor g, int left, int top,
                                 int width, int height, int radius,
                                 float focus, float alpha, int thickness) {
        float clamped = Math.max(0.0F, Math.min(1.0F, focus));
        if (clamped <= 0.0F || alpha <= 0.0F) {
            return;
        }
        int weight = Math.max(1, thickness);
        int gap = 1 + Math.round((1.0F - clamped) * RING_TRAVEL_PX);
        float breath = 0.88F + 0.12F * (float) Math.sin(
                System.currentTimeMillis() * (Math.PI * 2.0 / RING_BREATH_MS));
        int ringAlpha = (int) (alpha * 214.0F * clamped * breath);
        if (ringAlpha <= 0) {
            return;
        }
        roundedOutline(g, left - gap, top - gap, width + gap * 2, height + gap * 2,
                radius + gap, true, true, weight, (ringAlpha << 24) | 0x9CC8FF);
    }

    private static final int RING_TRAVEL_PX = 3;
    private static final long RING_BREATH_MS = 1300L;

    private static int alphaOf(int color) {
        return (color >>> 24) & 0xFF;
    }
}
