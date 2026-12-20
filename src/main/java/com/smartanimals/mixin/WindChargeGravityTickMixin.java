package com.smartanimals.mixin;

import com.smartanimals.config.BreezeConfig;
import com.smartanimals.entity.BreezeState;
import com.smartanimals.entity.WindChargeGravityParticles;
import com.smartanimals.entity.WindChargeGravityState;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractHurtingProjectile.class)
public abstract class WindChargeGravityTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void smartAnimals$rollOnLaunch(CallbackInfo ci) {
        AbstractHurtingProjectile self = (AbstractHurtingProjectile) (Object) this;
        if (!(self instanceof AbstractWindCharge)
                || !(self instanceof WindChargeGravityState state)
                || self.level().isClientSide()
                || state.smartAnimals$hasRolled()) {
            return;
        }
        state.smartAnimals$setRolled(true);

        Entity owner = self.getOwner();
        if (!(owner instanceof Breeze breeze) || BreezeState.isDecoy(breeze)) {
            return;
        }
        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.WIND_CHARGE_GRAVITY)) {
            return;
        }
        if (self.level().getRandom().nextFloat() >= BreezeConfig.BREEZE_GRAVITY_CHARGE_CHANCE) {
            return;
        }

        state.smartAnimals$setGravityCharge(true);
        if (self.level() instanceof ServerLevel level) {
            level.sendParticles(
                    WindChargeGravityParticles.BURST,
                    self.getX(),
                    self.getY(),
                    self.getZ(),
                    14,
                    0.14D,
                    0.14D,
                    0.14D,
                    0.0D
            );
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$paintAura(CallbackInfo ci) {
        AbstractHurtingProjectile self = (AbstractHurtingProjectile) (Object) this;
        if (!(self instanceof AbstractWindCharge)
                || !(self instanceof WindChargeGravityState state)
                || !state.smartAnimals$isGravityCharge()
                || !com.smartanimals.mechanics.Mechanics.enabled(
                        com.smartanimals.mechanics.Mechanic.WIND_CHARGE_GRAVITY)
                || self.tickCount % 4 != 0
                || !(self.level() instanceof ServerLevel level)) {
            return;
        }

        double radius = self.getBbWidth() * 0.4D;
        level.sendParticles(
                WindChargeGravityParticles.AURA,
                self.getX(),
                self.getY(),
                self.getZ(),
                3,
                radius,
                radius,
                radius,
                0.005D
        );
    }
}
