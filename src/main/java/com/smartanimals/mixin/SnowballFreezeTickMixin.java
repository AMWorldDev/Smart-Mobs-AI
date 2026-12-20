package com.smartanimals.mixin;

import com.smartanimals.mechanics.SnowballFreezeSystem;

import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class SnowballFreezeTickMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$updateSnowballFreezing(CallbackInfo ci) {
        SnowballFreezeSystem.tick((LivingEntity) (Object) this);
    }
}
