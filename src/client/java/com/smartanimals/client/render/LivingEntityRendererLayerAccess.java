package com.smartanimals.client.render;

import net.minecraft.client.renderer.entity.layers.RenderLayer;

public interface LivingEntityRendererLayerAccess {

    boolean smartAnimals$addLayer(RenderLayer<?, ?> layer);
}
