package com.smartanimals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class MessagesPageScreen extends BaseConfigPageScreen {

    private SmoothSliderWidget opacitySlider;
    private ToggleSwitchWidget messagesToggle;
    private ToggleSwitchWidget tipsToggle;
    private ToggleSwitchWidget hudToggle;

    private static final int MIN_OPACITY = 20;

    private static int opacityFromPosition(int position) {
        return MIN_OPACITY + Math.round((100 - MIN_OPACITY) * position / 100.0f);
    }

    private int rowLeft;

    private String opacityLabelFull;
    private String opacityLabelCompact;
    private int opacityLabelValue = -1;
    private long opacityLabelEpoch = -1L;

    private String previewFitted;
    private int previewRgb1 = -1;
    private int previewRgb2 = -1;
    private Component previewColored;

    public MessagesPageScreen(SmartAnimalsConfigScreen parent) {
        super(parent, Component.translatable("gui.smartanimals.page_messages"));
    }

    @Override
    protected int drawerIndex() {
        return 0;
    }

    @Override
    protected void createPageButtons() {
        int bw = Math.min(300, contentWidth());
        int x = centerX(bw);
        int y = contentTop();
        int gap = GAP;
        this.rowLeft = x;

        messagesToggle = addSwitch(x + bw - ToggleSwitchWidget.WIDTH, switchTop(y),
                Component.translatable("gui.smartanimals.messages_label"),
                () -> parent.messagesEnabled,
                () -> {
                    parent.messagesEnabled = !parent.messagesEnabled;
                    parent.markDirty();
                });
        messagesToggle.setTooltip(Tooltip.create(
                Component.translatable("gui.smartanimals.messages_tooltip")));
        y += BUTTON_HEIGHT + gap;

        tipsToggle = addSwitch(x + bw - ToggleSwitchWidget.WIDTH, switchTop(y),
                Component.translatable("gui.smartanimals.tips_label"),
                () -> parent.tipsEnabled,
                () -> {
                    parent.tipsEnabled = !parent.tipsEnabled;
                    parent.markDirty();
                });
        tipsToggle.setTooltip(Tooltip.create(
                Component.translatable("gui.smartanimals.tips_tooltip")));
        y += BUTTON_HEIGHT + gap;

        hudToggle = addSwitch(x + bw - ToggleSwitchWidget.WIDTH, switchTop(y),
                Component.translatable("gui.smartanimals.hud_label"),
                () -> clientConfig.isHudEnabled(),
                () -> {
                    clientConfig.setHudEnabled(!clientConfig.isHudEnabled());
                    clientConfig.save();
                });
        hudToggle.setTooltip(Tooltip.create(
                Component.translatable("gui.smartanimals.hud_tooltip")));
        y += BUTTON_HEIGHT + gap;

        double normalized = (parent.currentMessageOpacity - MIN_OPACITY) / (100.0 - MIN_OPACITY);
        opacitySlider = new SmoothSliderWidget(
                x, y, bw, BUTTON_HEIGHT - 4,
                Math.max(0.0, Math.min(1.0, normalized)),
                value -> {
                    parent.currentMessageOpacity = opacityFromPosition((int) Math.round(value * 100));
                    parent.applyOpacity();
                    parent.markDirty();
                },
                this::opacitySliderLabel);

        opacitySlider.setBubbleFormatter(
                (percent, room) -> Component.literal(opacityFromPosition(percent) + "%"));
        addPageWidget(opacitySlider);

        applyButton = addFooterButton(contentRight(), MEDIUM_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.smartanimals.apply"),
                button -> {
                    parent.applySettings();
                    parent.markDirty();
                    markApplied();
                });
    }

    private Component opacitySliderLabel(int percent, int room) {
        int opacity = opacityFromPosition(percent);
        long epoch = GuiCacheCore.get().epoch();
        if (opacity != opacityLabelValue || epoch != opacityLabelEpoch) {
            opacityLabelValue = opacity;
            opacityLabelEpoch = epoch;
            opacityLabelFull = Component.translatable(
                    "gui.smartanimals.message_opacity", opacity).getString();
            opacityLabelCompact = Component.translatable(
                    "gui.smartanimals.message_opacity_compact", opacity).getString();
        }
        Font font = Minecraft.getInstance().font;
        return Component.literal(GuiTextCache.width(font, opacityLabelFull) <= room
                ? opacityLabelFull : opacityLabelCompact);
    }

    private int controlsBottom() {
        return contentTop() + 4 * (BUTTON_HEIGHT + GAP) + (BUTTON_HEIGHT - 4);
    }

    @Override
    protected void renderPageContent(
            GuiGraphicsExtractor graphics,
            float alpha,
            float animationProgress,
            int mouseX, int mouseY,
            float partialTick
    ) {
        int alpha255 = (int) (alpha * 255);

        messagesToggle.setPageAlpha(alpha);
        tipsToggle.setPageAlpha(alpha);
        hudToggle.setPageAlpha(alpha);
        opacitySlider.setPageAlpha(alpha);
        int labelColor = (alpha255 << 24) | 0xE4E8EF;
        int firstRow = contentTop() + (BUTTON_HEIGHT - this.font.lineHeight) / 2;
        int rowPitch = BUTTON_HEIGHT + GAP;
        graphics.text(this.font, messagesToggle.getMessage(),
                rowLeft, firstRow, labelColor, false);
        graphics.text(this.font, tipsToggle.getMessage(),
                rowLeft, firstRow + rowPitch, labelColor, false);
        graphics.text(this.font, hudToggle.getMessage(),
                rowLeft, firstRow + 2 * rowPitch, labelColor, false);

        int boxW = Math.min(250, contentWidth());
        int boxX = centerX(boxW);
        int boxY = controlsBottom() + SECTION_GAP;
        int room = contentBottom() - boxY;
        if (room < 18) {
            return;
        }

        int currentColor = parent.getEffectiveColor();

        float opacityF = parent.currentMessageOpacity / 100.0f;

        String sample = GuiTextCache.localized("gui.smartanimals.message_preview_sample");

        if (room >= 46) {
            int boxH = Math.min(72, room);
            renderSectionBox(graphics, boxX, boxY, boxW, boxH,
                    GuiTextCache.localized("gui.smartanimals.message_preview"), alpha);

            int innerX = boxX + 8;
            int innerY = boxY + 16;
            int innerW = boxW - 16;
            int innerH = Math.max(18, Math.min(28, boxH - 24));

            int bgAlpha = (int) (alpha * 88) << 24;
            fillRounded(graphics, innerX, innerY, innerW, innerH, PANEL_RADIUS, bgAlpha | 0x0A111D);

            int borderColor = ((int) (alpha * 132) << 24) | 0x9DB2CC;
            fillRoundedOutline(graphics, innerX, innerY, innerW, innerH, PANEL_RADIUS, 1,
                    borderColor);

            String fitted = fitText(sample, innerW - 8);
            int textWidth = GuiTextCache.width(this.font, fitted);
            drawPreviewSample(graphics, fitted,
                    innerX + (innerW - textWidth) / 2,
                    innerY + (innerH - this.font.lineHeight) / 2,
                    alpha * opacityF, currentColor);
        } else {
            int stripH = Math.min(24, room);
            fillRounded(graphics, boxX, boxY, boxW, stripH, PANEL_RADIUS,
                    ((int) (alpha * 88) << 24) | 0x0A111D);
            fillRoundedOutline(graphics, boxX, boxY, boxW, stripH, PANEL_RADIUS, 1,
                    ((int) (alpha * 132) << 24) | 0x9DB2CC);
            String fitted = fitText(sample, boxW - 16);
            drawPreviewSample(graphics, fitted,
                    boxX + (boxW - GuiTextCache.width(this.font, fitted)) / 2,
                    boxY + (stripH - this.font.lineHeight) / 2,
                    alpha * opacityF, currentColor);
        }
    }

    private void drawPreviewSample(GuiGraphicsExtractor graphics, String fitted,
                                   int drawX, int drawY, float alphaF, int currentColor) {
        int alphaBase = ((int) (alphaF * 255) & 0xFF) << 24;
        int rgb1 = parent.splitRgb1();
        int rgb2 = parent.splitRgb2();
        if (rgb1 < 0 || rgb2 < 0) {
            graphics.text(this.font, fitted, drawX, drawY,
                    alphaBase | (currentColor & 0x00FFFFFF), true);
            return;
        }
        int mid = fitted.length() / 2;
        if (previewColored == null || !fitted.equals(previewFitted)
                || rgb1 != previewRgb1 || rgb2 != previewRgb2) {
            previewFitted = fitted;
            previewRgb1 = rgb1;
            previewRgb2 = rgb2;
            previewColored = Component.literal(fitted.substring(0, mid))
                    .withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(rgb1))
                    .append(Component.literal(fitted.substring(mid))
                            .withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(rgb2)));
        }
        graphics.text(this.font, previewColored, drawX, drawY, alphaBase | 0x00FFFFFF, true);
    }
}
