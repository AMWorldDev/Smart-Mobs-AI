package com.smartanimals.client.mixin;

import com.smartanimals.client.render.SlimeStickyRenderState;
import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class SlimeStickyExtractMixin {

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractStickyState(
            LivingEntity entity,
            LivingEntityRenderState state,
            float partialTick,
            CallbackInfo ci
    ) {
        if (entity instanceof Slime slime && state instanceof SlimeRenderState slimeState) {
            SlimeStickyRenderState sticky = (SlimeStickyRenderState) slimeState;
            sticky.sa$setStickyPhase(SlimeStickyState.phase(slime));
            sticky.sa$setStickyAge(SlimeStickyState.age(slime) + partialTick);
        }
    }
}
