package com.smartanimals.client.mixin;

import com.smartanimals.client.render.BreezeRenderStateAccess;
import net.minecraft.client.renderer.entity.BreezeRenderer;
import net.minecraft.client.renderer.entity.state.BreezeRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BreezeRenderer.class)
public class BreezeRendererMixin {
    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void smartAnimals$orientForClimb(
            net.minecraft.world.entity.monster.breeze.Breeze entity,
            BreezeRenderState state,
            float partialTicks,
            CallbackInfo ci) {

        int climbMode = ((BreezeRenderStateAccess) state).smartAnimals$getClimbMode();

        BreezeRenderStateAccess access = (BreezeRenderStateAccess) state;
        access.smartAnimals$advanceWallPitch(
                climbMode == BreezeRenderStateAccess.SURFACE_WALL ? 90.0F : 0.0F);

        if (climbMode == BreezeRenderStateAccess.SURFACE_CEILING) {
            state.isUpsideDown = true;
        }

        if (climbMode == BreezeRenderStateAccess.SURFACE_WALL
                || climbMode == BreezeRenderStateAccess.SURFACE_CEILING) {
            state.xRot = 0.0F;
        }
    }
}
