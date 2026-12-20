package com.smartanimals.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

public final class TargetTextureCompat {
    private TargetTextureCompat() {
    }

    public static void register(Minecraft minecraft, Identifier id, RenderTarget target) {
        minecraft.getTextureManager().register(id, new TargetTexture(target));
    }

    public static void release(Minecraft minecraft, Identifier id) {
        minecraft.getTextureManager().release(id);
    }

    private static final class TargetTexture extends AbstractTexture {
        private final RenderTarget target;
        private final GpuSampler sampler =
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

        private TargetTexture(RenderTarget target) {
            this.target = target;
        }

        @Override
        public GpuTexture getTexture() {
            return this.target.getColorTexture();
        }

        @Override
        public GpuTextureView getTextureView() {
            return this.target.getColorTextureView();
        }

        @Override
        public GpuSampler getSampler() {
            return this.sampler;
        }

        @Override
        public void close() {
        }
    }
}
