package com.smartanimals.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.GpuFormat;
import com.smartanimals.ai.PiglinBarterMenu;
import com.smartanimals.ai.PiglinBarterDisplayScreen;
import com.smartanimals.ai.PiglinBarterScreen;
import com.smartanimals.client.ScreenExtractCompat;
import com.smartanimals.network.PiglinBarterGuiSyncS2C;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PiglinBarterGuiDisplay {
    public static final int WIDTH = 220;
    public static final int HEIGHT = 253;

    private static final Map<UUID, Display> DISPLAYS = new HashMap<>();

    private PiglinBarterGuiDisplay() {
    }

    public static Identifier update(UUID piglinId, PiglinBarterGuiSyncS2C.Snapshot snapshot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        if (minecraft.gui.screen() instanceof PiglinBarterScreen) {
            Display display = DISPLAYS.get(piglinId);
            return display == null ? null : display.textureId;
        }

        Display display = DISPLAYS.computeIfAbsent(piglinId, ignored -> new Display(minecraft, piglinId));
        display.update(snapshot);
        return display.textureId;
    }

    public static void remove(UUID piglinId) {
        Display display = DISPLAYS.remove(piglinId);
        if (display != null) {
            display.close();
        }
    }

    public static void clear() {
        for (Display display : DISPLAYS.values()) {
            display.close();
        }
        DISPLAYS.clear();
    }

    private static final class Display {
        private final Minecraft minecraft;
        private final Identifier textureId;
        private final TextureTarget target;
        private final GuiRenderState renderState = new GuiRenderState();
        private final GuiRenderer renderer;
        private final PiglinBarterGuiRendererAccess rendererAccess;
        private final PiglinBarterMenu menu;
        private final PiglinBarterDisplayScreen screen;

        private Display(Minecraft minecraft, UUID piglinId) {
            this.minecraft = minecraft;
            this.textureId = Identifier.fromNamespaceAndPath(
                    "smartanimals",
                    "piglin_barter_display/" + piglinId
            );
            this.target = new TextureTarget(
                    "Piglin barter display " + piglinId,
                    WIDTH,
                    HEIGHT,
                    GpuFormat.RGBA8_UNORM,
                    GpuFormat.D32_FLOAT
            );
            TargetTextureCompat.register(minecraft, textureId, target);
            this.renderer = new GuiRenderer(
                    renderState,
                    minecraft.gameRenderer.featureRenderDispatcher(),
                    List.of()
            );
            this.rendererAccess = (PiglinBarterGuiRendererAccess)(Object)this.renderer;
            this.rendererAccess.smartAnimals$setCaptureTarget(target);
            this.menu = new PiglinBarterMenu(0, minecraft.player.getInventory());
            this.screen = new PiglinBarterDisplayScreen(
                    menu,
                    minecraft.player.getInventory(),
                    net.minecraft.network.chat.Component.translatable("screen.smartanimals.piglin_barter"),
                    true
            );
            screen.init(WIDTH, HEIGHT);
        }

        private void update(PiglinBarterGuiSyncS2C.Snapshot snapshot) {
            menu.applyDisplaySnapshot(snapshot);
            WindowRenderState windowState = minecraft.gameRenderer.gameRenderState().windowRenderState;
            int previousWidth = windowState.width;
            int previousHeight = windowState.height;
            int previousGuiScale = windowState.guiScale;
            float previousLineWidth = windowState.appropriateLineWidth;

            windowState.width = WIDTH;
            windowState.height = HEIGHT;
            windowState.guiScale = 1;
            windowState.appropriateLineWidth = 1.0F;
            RenderSystem.backupProjectionMatrix();
            try {
                RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                        target.getColorTexture(),
                        new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F),
                        target.getDepthTexture(),
                        1.0D
                );
                renderState.reset();
                GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(
                        minecraft,
                        renderState,
                        WIDTH,
                        HEIGHT
                );
                ScreenExtractCompat.extractWithTooltipAndSubtitles(screen, graphics);
                renderer.render();
                renderer.endFrame();
            } finally {
                RenderSystem.restoreProjectionMatrix();
                windowState.width = previousWidth;
                windowState.height = previousHeight;
                windowState.guiScale = previousGuiScale;
                windowState.appropriateLineWidth = previousLineWidth;
            }
        }

        private void close() {
            TargetTextureCompat.release(minecraft, textureId);
            rendererAccess.smartAnimals$setCaptureTarget(null);
            renderer.close();
            target.destroyBuffers();
        }
    }
}
