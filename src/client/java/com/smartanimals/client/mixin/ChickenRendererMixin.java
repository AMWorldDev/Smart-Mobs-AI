package com.smartanimals.client.mixin;

import com.smartanimals.client.render.ChickenPerchClient;
import com.smartanimals.client.render.ChickenPerchRenderState;

import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.world.entity.animal.chicken.Chicken;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChickenRenderer.class)
public class ChickenRendererMixin {

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/animal/chicken/Chicken;"
                    + "Lnet/minecraft/client/renderer/entity/state/ChickenRenderState;F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractPerch(
            Chicken chicken,
            ChickenRenderState state,
            float partialTick,
            CallbackInfo ci) {

        ChickenPerchRenderState perch = (ChickenPerchRenderState) state;

        if (ChickenPerchClient.isPerching(chicken)) {
            perch.sa$setPerching(true);
            perch.sa$setPerchAge(ChickenPerchClient.perchAge(chicken, partialTick));
        } else {
            perch.sa$setPerching(false);
            perch.sa$setPerchAge(0.0F);
        }
    }
}
