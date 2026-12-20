package com.smartanimals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smartanimals.client.render.CatSleepRenderState;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class CatSleepZMixin {

    @Unique
    private static final float Z_INTERVAL = 0.85F;
    @Unique
    private static final float Z_CYCLE = Z_INTERVAL * 3.0F;
    @Unique
    private static final float Z_LIFETIME = 1.15F;

    @Inject(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                    + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$submitSleepZ(
            LivingEntityRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState,
            CallbackInfo ci) {

        if (!(state instanceof CatRenderState)
                || !(state instanceof CatSleepRenderState sleep)
                || sleep.sa$sleepPhase() != CatSleepRenderState.SA_PHASE_SLEEPING
                || !sleep.sa$isManualSleep()
                || cameraState.orientation == null) {
            return;
        }

        float cycleAge = sleep.sa$sleepAge() % Z_CYCLE;
        for (int i = 0; i < 3; i++) {
            float age = (cycleAge + i * Z_INTERVAL) % Z_CYCLE;
            if (age >= Z_LIFETIME) {
                continue;
            }

            float progress = age / Z_LIFETIME;
            float x = (i - 1) * 0.11F + progress * 0.18F;
            float y = state.boundingBoxHeight * 0.78F + progress * 0.55F;
            float scale = 1.35F - progress * 0.2F;
            int color = blendColor(0xB9F5FF, 0xE7D7FF, progress);
            FormattedCharSequence text = Component.literal(i == 0 ? "Z" : "z")
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(color)))
                    .getVisualOrderText();

            poseStack.pushPose();
            poseStack.translate(x, y, 0.0F);
            poseStack.rotate(cameraState.orientation);
            poseStack.scale(-0.025F * scale, -0.025F * scale, 0.025F * scale);
            float textX = -net.minecraft.client.Minecraft.getInstance().font.width(text) / 2.0F;
            collector.submitText(
                    poseStack,
                    textX,
                    0.0F,
                    text,
                    false,
                    Font.DisplayMode.NORMAL,
                    state.lightCoords,
                    0,
                    0,
                    0
            );
            poseStack.popPose();
        }
    }

    @Unique
    private static int blendColor(int start, int end, float progress) {
        int red = blendChannel(start >> 16 & 0xFF, end >> 16 & 0xFF, progress);
        int green = blendChannel(start >> 8 & 0xFF, end >> 8 & 0xFF, progress);
        int blue = blendChannel(start & 0xFF, end & 0xFF, progress);
        return red << 16 | green << 8 | blue;
    }

    @Unique
    private static int blendChannel(int start, int end, float progress) {
        return Math.round(start + (end - start) * progress);
    }
}
