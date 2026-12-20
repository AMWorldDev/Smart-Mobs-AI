package com.smartanimals.mixin;

import com.smartanimals.ai.EndermanPearlTeleportManager;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class EndermanPearlTeleportDamageMixin {

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$preventDamageDuringTeleport(
            ServerLevel level,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof Enderman enderman
                && EndermanPearlTeleportManager.isActive(enderman)) {
            cir.setReturnValue(false);
        }
    }
}
