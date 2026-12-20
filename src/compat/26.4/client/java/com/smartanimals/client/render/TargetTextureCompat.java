package com.smartanimals.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;

public final class TargetTextureCompat {
    private TargetTextureCompat() {
    }

    public static void register(Minecraft minecraft, Identifier id, RenderTarget target) {
        GpuSampler sampler =
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        TextureHandle handle = new TextureHandle() {
            @Override
            public com.mojang.renderpearl.api.textures.GpuTextureView textureView() {
                return target.getColorTextureView();
            }

            @Override
            public GpuSampler sampler() {
                return sampler;
            }
        };
        minecraft.getTextureManager().registerProvider(
                id,
                new ExternalTextureProvider(handle, (ignoredId, ignoredPath) -> { })
        );
    }

    public static void release(Minecraft minecraft, Identifier id) {
        minecraft.getTextureManager().release(id);
    }
}
