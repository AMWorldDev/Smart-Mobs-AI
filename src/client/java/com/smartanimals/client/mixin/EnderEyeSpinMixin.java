package com.smartanimals.client.mixin;

import com.smartanimals.ai.EndermanPearlTeleportManager;

import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class EnderEyeSpinMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void smartAnimals$increaseTeleportEyeSpin(
            ItemEntity item,
            ItemEntityRenderState state,
            float partialTick,
            CallbackInfo ci
    ) {
        if (EndermanPearlTeleportManager.isMarkedEye(item)) {
            state.ageInTicks *= 4.0F;
        }
    }
}
