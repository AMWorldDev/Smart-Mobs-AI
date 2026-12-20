package com.smartanimals.client.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import com.smartanimals.client.render.ItemModelResolverAccess;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererItemModelResolverMixin implements ItemModelResolverAccess {

    @Shadow
    @Final
    protected ItemModelResolver itemModelResolver;

    @Override
    public ItemModelResolver smartAnimals$itemModelResolver() {
        return this.itemModelResolver;
    }
}
