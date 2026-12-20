package com.smartanimals.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

public final class ClientWidgetCompat {
    private ClientWidgetCompat() {
    }

    public static void extractRenderState(
            AbstractWidget widget,
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        widget.extractRenderState(graphics);
    }

    public static void setVisible(AbstractWidget widget, boolean visible) {
        widget.setVisible(visible);
    }

    public static boolean isVisible(AbstractWidget widget) {
        return widget.isVisible();
    }

    public static void blitSprite(
            GuiGraphicsExtractor graphics,
            TextureAtlasSprite sprite,
            int x,
            int y,
            int width,
            int height
    ) {
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
    }

    public static void registerGeneratedTexture(
            Minecraft minecraft,
            Identifier id,
            NativeImage image
    ) {
        GpuSampler sampler =
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        TextureResources resources;
        try {
            resources = TextureResources.from2dImage(id::toString, image, sampler);
        } finally {
            image.close();
        }
        minecraft.getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
    }

    public static int mouseX() {
        Minecraft minecraft = Minecraft.getInstance();
        return (int) minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
    }

    public static int mouseY() {
        Minecraft minecraft = Minecraft.getInstance();
        return (int) minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
    }
}
