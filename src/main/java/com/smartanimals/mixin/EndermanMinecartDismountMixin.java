package com.smartanimals.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class EndermanMinecartDismountMixin {

    private static final int MINECART_CHECK_INTERVAL = 20;

    @Inject(method = "rideTick", at = @At("HEAD"))
    private void smartAnimals$endermanLeaveMinecart(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof Enderman
                && self.tickCount % MINECART_CHECK_INTERVAL == 0
                && !self.level().isClientSide()
                && self.getVehicle() instanceof AbstractMinecart) {
            self.stopRiding();
        }
    }
}
