package com.smartanimals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SmartMobsHud {

    private static final class Entry {
        final Component message;
        final ItemStack icon;
        long startNano;
        long endNano;

        int layoutWidth = -1;

        int layoutRgb1 = -1;
        int layoutRgb2 = -1;
        int textWidth;
        List<FormattedCharSequence> lines = List.of();

        Entry(Component message, ItemStack icon) {
            this.message = message;
            this.icon = icon == null ? ItemStack.EMPTY : icon;
        }

        void activate(long now) {
            this.startNano = now;
            this.endNano = now + DISPLAY_TIME_NS;
        }
    }

    private static Entry currentEntry = null;

    private static int hudTransparency = 100;

    private static final long FADE_IN_NS = 220_000_000L;
    private static final long FADE_OUT_NS = 220_000_000L;
    private static final long DISPLAY_TIME_NS = 2500_000_000L;
    private static final float SCALE = 0.70F;
    private static final int RIGHT_MARGIN = 12;
    private static final int BOTTOM_MARGIN = 35;
    private static final int MAX_TEXT_WIDTH = 420;

    private SmartMobsHud() {
    }

    public static void setHudTransparency(int transparency) {
        hudTransparency = Math.max(0, Math.min(100, transparency));
    }

    public static int getHudTransparency() {
        return hudTransparency;
    }

    public static void show(
            Component component
    ) {
        show(component, ItemStack.EMPTY);
    }

    public static void show(
            Component component,
            ItemStack icon
    ) {
        Entry entry = new Entry(component, icon);
        entry.activate(System.nanoTime());
        currentEntry = entry;
    }

    public static void render(
            GuiGraphicsExtractor gui
    ) {

        if (currentEntry == null) {
            return;
        }

        long currentTime = System.nanoTime();

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.font == null) {
            return;
        }

        if (minecraft.gui.screen() != null) {
            return;
        }

        if (!SmartAnimalsClientConfig.getInstance().isHudEnabled()) {
            currentEntry = null;
            return;
        }

        Font renderFont = minecraft.font;

        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();

        int baseAlpha = MessageAppearance.getAlpha(hudTransparency);

        long remaining = currentEntry.endNano - currentTime;

        if (remaining <= 0L) {
            currentEntry = null;
            return;
        }

        float inT = clamp01((currentTime - currentEntry.startNano) / (float) FADE_IN_NS);
        float outT = clamp01(remaining / (float) FADE_OUT_NS);
        float inEase = easeOutCubic(inT);
        float outEase = easeOutCubic(outT);
        float alpha = Math.min(inEase, outEase);

        int doubleRgb1;
        int doubleRgb2;
        SmartAnimalsClientConfig cfg2 = SmartAnimalsClientConfig.getInstance();

        doubleRgb1 = cfg2.getSplitRgb1();
        doubleRgb2 = cfg2.getSplitRgb2();

        if (alpha > 0.001f) {
            renderEntry(gui, renderFont, currentEntry, baseAlpha, alpha,
                    (1.0F - inEase) * 7.0F, screenWidth, screenHeight, doubleRgb1, doubleRgb2);
        }
    }

    private static void renderEntry(GuiGraphicsExtractor gui, Font font, Entry entry,
                                    int baseAlpha, float alpha, float offsetY,
                                    int screenWidth, int screenHeight,
                                    int doubleRgb1, int doubleRgb2) {
        int maxTextWidth = Math.max(1, Math.min(MAX_TEXT_WIDTH,
                (int) ((screenWidth - RIGHT_MARGIN * 2) / SCALE) - 8));

        int rgb1 = doubleRgb2 >= 0 ? doubleRgb1 : -1;
        int rgb2 = doubleRgb2 >= 0 ? doubleRgb2 : -1;
        if (entry.layoutWidth != maxTextWidth
                || entry.layoutRgb1 != rgb1 || entry.layoutRgb2 != rgb2) {
            entry.layoutWidth = maxTextWidth;
            entry.layoutRgb1 = rgb1;
            entry.layoutRgb2 = rgb2;
            List<FormattedCharSequence> split;
            if (rgb2 >= 0) {

                String text = entry.message.getString();
                int mid = text.length() / 2;
                Component colored = Component.literal(text.substring(0, mid))
                        .withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(rgb1))
                        .append(Component.literal(text.substring(mid))
                                .withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(rgb2)));
                split = font.split(colored, maxTextWidth);
            } else {
                split = font.split(entry.message, maxTextWidth);
            }
            entry.lines = split.size() > 1 ? List.of(split.get(0)) : split;
            entry.textWidth = 0;
            for (FormattedCharSequence line : entry.lines) {
                entry.textWidth = Math.max(entry.textWidth, font.width(line));
            }
        }
        List<FormattedCharSequence> lines = entry.lines;

        int iconW = entry.icon.isEmpty() ? 0 : 18;
        int x = (int) ((screenWidth - RIGHT_MARGIN) / SCALE) - entry.textWidth - iconW;
        int textX = x + iconW;
        int y = (int) ((screenHeight - BOTTOM_MARGIN) / SCALE) + (int) offsetY;
        int textAlpha = (int) (baseAlpha * alpha) & 0xFF;

        gui.pose().pushMatrix();
        gui.pose().scale(SCALE, SCALE);

        if (!entry.icon.isEmpty()) {
            gui.item(entry.icon, x, y - 4);
        }
        for (FormattedCharSequence line : lines) {
            gui.text(font, line, textX, y, withAlpha(textAlpha, 0xFFFFFF), true);
        }
        gui.pose().popMatrix();
    }

    private static int withAlpha(int alpha, int color) {
        return (alpha & 0xFF) << 24 | (color & 0x00FFFFFF);
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }

    private static float easeOutCubic(float t) {
        t = clamp01(t);
        float f = 1.0F - t;
        return 1.0F - f * f * f;
    }
}
