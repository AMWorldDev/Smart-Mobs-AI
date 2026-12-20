package com.smartanimals.client.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import com.smartanimals.client.render.LivingEntityRendererLayerAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererLayerAccessMixin extends LivingEntityRendererLayerAccess {

    @Override
    @Invoker("addLayer")
    boolean smartAnimals$addLayer(RenderLayer<?, ?> layer);
}
