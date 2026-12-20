package com.smartanimals.client.mixin;

import com.smartanimals.client.render.BreezeRenderStateAccess;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.BreezeRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.smartanimals.config.BreezeConfig;
import com.smartanimals.entity.BreezeState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.breeze.Breeze;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityDecoyAlphaMixin {
    @Unique
    private static final String EXTRACT =
            "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V";

    @Unique
    private static final String MODEL_TINT =
            "getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I";

    @Inject(method = EXTRACT, at = @At("TAIL"))
    private void smartAnimals$markDecoy(
            LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (state instanceof BreezeRenderState) {
            boolean decoy = entity instanceof Breeze breeze && BreezeState.isDecoy(breeze);
            ((BreezeRenderStateAccess) state).smartAnimals$setDecoy(decoy);

            if (entity instanceof Breeze breeze) {
                ((BreezeRenderStateAccess) state).smartAnimals$setClimbMode(
                        BreezeState.getClimbMode(breeze));
            }
        }
    }

    @Inject(
            method = "getRenderType(Lnet/minecraft/client/renderer/entity/state/"
                    + "LivingEntityRenderState;ZZZ)"
                    + "Lnet/minecraft/client/renderer/rendertype/RenderType;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$decoyRenderType(
            LivingEntityRenderState state,
            boolean visible,
            boolean translucent,
            boolean glowing,
            CallbackInfoReturnable<RenderType> cir
    ) {
        if (isDecoyState(state)) {
            cir.setReturnValue(RenderTypes.entityTranslucentCull(
                    ((LivingEntityRenderer) (Object) this).getTextureLocation(state)
            ));
        }
    }

    @Inject(method = MODEL_TINT, at = @At("HEAD"), cancellable = true)
    private void smartAnimals$decoyTint(
            LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (isDecoyState(state)) {
            cir.setReturnValue(smartAnimals$translucentColor());
        }
    }

    @Inject(
            method = "shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/"
                    + "LivingEntityRenderState;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$skipDecoyLayers(
            LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (isDecoyState(state)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private boolean isDecoyState(LivingEntityRenderState state) {
        return state instanceof BreezeRenderState bs && ((BreezeRenderStateAccess) bs).smartAnimals$isDecoy();
    }

    @Unique
    private int smartAnimals$translucentColor() {
        int alpha = (int) (BreezeConfig.BREEZE_DECOY_ALPHA * 255.0F + 0.5F);
        if (alpha < 0) {
            alpha = 0;
        } else if (alpha > 255) {
            alpha = 255;
        }
        return (alpha << 24) | 0x00FFFFFF;
    }
}
