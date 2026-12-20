package com.smartanimals.client.mixin;

import com.smartanimals.client.render.FadedWindChargeRenderState;
import com.smartanimals.entity.BreezeState;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class WindChargeDecoyFlagMixin {

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
                    + "F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$markDecoyCharge(
            Entity entity, EntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (!(state instanceof FadedWindChargeRenderState faded)) {
            return;
        }

        faded.smartAnimals$decoyCharge = entity instanceof AbstractWindCharge charge
                && charge.getOwner() instanceof Breeze breeze
                && BreezeState.isDecoy(breeze);
    }
}
