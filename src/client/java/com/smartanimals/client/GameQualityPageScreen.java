package com.smartanimals.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class GameQualityPageScreen extends BaseConfigPageScreen {

    private ToggleSwitchWidget interestingGameToggle;

    private String rowLabel;
    private long rowLabelEpoch = -1L;

    public GameQualityPageScreen(SmartAnimalsConfigScreen parent) {
        super(parent, Component.translatable("gui.smartanimals.page_game_quality"));
    }

    @Override
    protected int drawerIndex() {
        return 4;
    }

    @Override
    protected void createPageButtons() {
        int bw = Math.min(300, contentWidth());
        int x = centerX(bw);
        int y = contentTop();

        interestingGameToggle = addSwitch(
                x + bw - ToggleSwitchWidget.WIDTH,
                switchTop(y),
                Component.translatable("gui.smartanimals.interesting_game"),
                () -> parent.interestingGame,
                () -> {
                    parent.interestingGame = !parent.interestingGame;
                    clientConfig.setInterestingGame(parent.interestingGame);
                    clientConfig.save();
                    parent.markDirty();
                });
        interestingGameToggle.setTooltip(Tooltip.create(
                Component.translatable("gui.smartanimals.interesting_game_description")));
    }

    @Override
    protected void renderPageContent(
            GuiGraphicsExtractor graphics,
            float alpha,
            float animationProgress,
            int mouseX, int mouseY,
            float partialTick
    ) {
        int bw = Math.min(300, contentWidth());
        int x = centerX(bw);
        int y = contentTop();
        int alpha255 = (int) (alpha * 255);
        int labelColor = (alpha255 << 24) | 0xD8DCE5;

        long epoch = GuiCacheCore.get().epoch();
        if (rowLabel == null || rowLabelEpoch != epoch) {
            rowLabel = interestingGameToggle.getMessage().getString();
            rowLabelEpoch = epoch;
        }
        graphics.text(
                this.font,
                fitText(rowLabel, bw - ToggleSwitchWidget.WIDTH - GAP),
                x,
                y + (BUTTON_HEIGHT - this.font.lineHeight) / 2,
                labelColor,
                false
        );
    }

    @Override
    protected boolean ownsFullPlate(AbstractWidget widget) {
        return widget == interestingGameToggle;
    }

    @Override
    protected boolean ownsFocusRing(AbstractWidget widget) {
        return ownsFullPlate(widget);
    }
}
