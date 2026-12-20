package com.smartanimals.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenExtractCompat {
    private ScreenExtractCompat() {
    }

    public static void extractWithTooltipAndSubtitles(
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {
        screen.extractRenderStateWithTooltipAndSubtitles(graphics, -1, -1, 0.0F);
    }
}
