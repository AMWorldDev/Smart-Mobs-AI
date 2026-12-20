package com.smartanimals.client.mixin;

import com.smartanimals.client.render.SlimeStickyLayers;

import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.monster.slime.SlimeModel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SlimeModel.class)
public abstract class SlimeStickyLayerMixin {

    @Inject(method = "createInnerBodyLayer", at = @At("RETURN"), cancellable = true)
    private static void smartAnimals$innerLayer(CallbackInfoReturnable<LayerDefinition> cir) {
        cir.setReturnValue(SlimeStickyLayers.inner());
    }

    @Inject(method = "createOuterBodyLayer", at = @At("RETURN"), cancellable = true)
    private static void smartAnimals$outerLayer(CallbackInfoReturnable<LayerDefinition> cir) {
        cir.setReturnValue(SlimeStickyLayers.outer());
    }
}
