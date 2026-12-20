package com.smartanimals.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class HistoryHubButton extends AbstractWidget {

    private final Runnable action;
    private float hover;
    private long lastMs;

    public HistoryHubButton(int x, int y, int size, Runnable action, Component message) {
        super(x, y, size, size, message);
        this.action = action;
    }

    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.extractWidgetRenderState(g);
    }

    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        float dt = this.lastMs == 0L ? 1.0F : Math.min(3.0F, (now - this.lastMs) / 16.6667F);
        this.lastMs = now;
        boolean on = this.isHovered() && this.active;
        this.hover += ((on ? 1.0F : 0.0F) - this.hover) * Math.min(1.0F, 0.3F * dt);
        float h = clamp01(this.hover);

        int plateA = (int) (214.0F + 40.0F * h);
        int topRgb = mix(0x2E6BD8, 0x3E80EC, h);
        int botRgb = mix(0x14418F, 0x1C55B4, h);
        SmoothShapes.roundedRectShaded(g, this.getX(), this.getY(), this.width, this.height, 6,
                row -> {
                    float t = this.height > 1 ? row / (float) (this.height - 1) : 0.0F;
                    return (plateA << 24) | mix(topRgb, botRgb, t);
                });
        int edgeA = (int) (110.0F + 100.0F * h);
        int edgeRgb = mix(0x9CC8FF, 0xD8ECFF, h);
        SmoothShapes.roundedOutline(g, this.getX(), this.getY(), this.width, this.height, 6,
                true, true, 1, (edgeA << 24) | edgeRgb);

        int cx = this.getX() + this.width / 2;
        int cy = this.getY() + this.height / 2;
        TextureAtlasSprite book = bookSprite(g);
        if (book != null) {
            ClientWidgetCompat.blitSprite(g, book, cx - 8, cy - 8, 16, 16);
        }
    }

    private static TextureAtlasSprite bookSprite(GuiGraphicsExtractor g) {
        try {
            Identifier tex = Identifier.parse("minecraft:item/book");
            TextureAtlasSprite sp = g.getSprite(new SpriteId(TextureAtlas.LOCATION_ITEMS, tex));
            if (sp == null || sp.contents() == null || !tex.equals(sp.contents().name())) {
                return null;
            }
            return sp;
        } catch (Exception e) {
            return null;
        }
    }

    private static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int gg = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return (r << 16) | (gg << 8) | bl;
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : Math.min(1.0F, v);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {

        com.smartanimals.client.compat.ClientCompat.playHubBreakSound();
        this.action.run();
    }

    @Override
    public void playDownSound(net.minecraft.client.sounds.SoundManager soundManager) {

    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
