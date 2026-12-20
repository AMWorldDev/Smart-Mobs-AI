package com.smartanimals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smartanimals.client.render.FadedWindChargeRenderState;
import com.smartanimals.config.BreezeConfig;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.WindChargeRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WindChargeRenderer.class)
public class WindChargeFadeMixin {

    @Inject(
            method = "createRenderState",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$useFadeableState(CallbackInfoReturnable<EntityRenderState> cir) {
        cir.setReturnValue(new FadedWindChargeRenderState());
    }

    @Redirect(
            method = "submit",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel("
                            + "Lnet/minecraft/client/model/Model;"
                            + "Ljava/lang/Object;"
                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/rendertype/RenderType;"
                            + "III)V"
            )
    )
    private void smartAnimals$fadeDecoyCharge(
            SubmitNodeCollector collector,
            Model<?> model,
            Object state,
            PoseStack poseStack,
            RenderType renderType,
            int lightCoords,
            int overlayCoords,
            int outlineColor) {

        if (state instanceof FadedWindChargeRenderState faded
                && faded.smartAnimals$decoyCharge) {
            smartAnimals$submit(collector, model, state, poseStack, renderType,
                    lightCoords, overlayCoords, smartAnimals$decoyColor(), outlineColor);
            return;
        }

        smartAnimals$submit(collector, model, state, poseStack, renderType,
                lightCoords, overlayCoords, 0xFFFFFFFF, outlineColor);
    }

    private static int smartAnimals$decoyColor() {
        int alpha = (int) (BreezeConfig.BREEZE_DECOY_ALPHA * 255.0F + 0.5F);
        if (alpha < 0) {
            alpha = 0;
        } else if (alpha > 255) {
            alpha = 255;
        }
        return (alpha << 24) | 0x00FFFFFF;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void smartAnimals$submit(
            SubmitNodeCollector collector,
            Model model,
            Object state,
            PoseStack poseStack,
            RenderType renderType,
            int lightCoords,
            int overlayCoords,
            int color,
            int outlineColor) {

        collector.submitModel(model, state, poseStack, renderType,
                lightCoords, overlayCoords, color, null, outlineColor);
    }
}
