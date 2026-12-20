package com.smartanimals.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.DynamicTexture;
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
        widget.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    public static void setVisible(AbstractWidget widget, boolean visible) {
        widget.visible = visible;
    }

    public static boolean isVisible(AbstractWidget widget) {
        return widget.visible;
    }

    public static void blitSprite(
            GuiGraphicsExtractor graphics,
            TextureAtlasSprite sprite,
            int x,
            int y,
            int width,
            int height
    ) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
    }

    public static void registerGeneratedTexture(
            Minecraft minecraft,
            Identifier id,
            NativeImage image
    ) {
        minecraft.getTextureManager().register(id, new DynamicTexture(id::toString, image));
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
