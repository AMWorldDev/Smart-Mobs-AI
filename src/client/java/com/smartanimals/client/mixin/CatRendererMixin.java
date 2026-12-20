package com.smartanimals.client.mixin;

import com.smartanimals.client.render.CatSleepClient;
import com.smartanimals.client.render.CatSleepRenderState;

import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.world.entity.animal.feline.Cat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CatRenderer.class)
public class CatRendererMixin {

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/animal/feline/Cat;"
                    + "Lnet/minecraft/client/renderer/entity/state/CatRenderState;F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractSleepScene(
            Cat cat,
            CatRenderState state,
            float partialTick,
            CallbackInfo ci) {

        CatSleepRenderState sleep = (CatSleepRenderState) state;
        float[] ageOut = new float[1];
        sleep.sa$setSleepPhase(CatSleepClient.updatePhase(cat, partialTick, ageOut));
        sleep.sa$setSleepAge(ageOut[0]);
        sleep.sa$setManualSleep(com.smartanimals.network.CatSleepClient.isManualSleep(cat.getId()));
    }
}
