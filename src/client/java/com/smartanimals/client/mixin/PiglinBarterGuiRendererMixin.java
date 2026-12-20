package com.smartanimals.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.smartanimals.client.render.PiglinBarterGuiRendererAccess;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiRenderer.class)
public class PiglinBarterGuiRendererMixin implements PiglinBarterGuiRendererAccess {
    @Unique
    private RenderTarget smartAnimals$captureTarget;

    @Override
    @Unique
    public Object smartAnimals$getCaptureTarget() {
        return smartAnimals$captureTarget;
    }

    @Override
    @Unique
    public void smartAnimals$setCaptureTarget(Object target) {
        this.smartAnimals$captureTarget = (RenderTarget) target;
    }

    @Redirect(
            method = "draw()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;mainRenderTarget()"
                            + "Lcom/mojang/blaze3d/pipeline/RenderTarget;"
            )
    )
    private RenderTarget smartAnimals$redirectGuiCaptureTarget(GameRenderer gameRenderer) {
        RenderTarget captureTarget = (RenderTarget) smartAnimals$getCaptureTarget();
        return captureTarget != null ? captureTarget : gameRenderer.mainRenderTarget();
    }
}
