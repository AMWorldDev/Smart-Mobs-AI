package com.smartanimals.mixin;

import com.smartanimals.config.BreezeConfig;
import com.smartanimals.entity.BreezeState;
import com.smartanimals.entity.WindChargeGravityState;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.phys.EntityHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWindCharge.class)
public class WindChargeGravityMixin implements WindChargeGravityState {

    @Unique
    private boolean smartAnimals$rolled;

    @Unique
    private boolean smartAnimals$gravity;

    @Override
    @Unique
    public boolean smartAnimals$hasRolled() {
        return this.smartAnimals$rolled;
    }

    @Override
    @Unique
    public void smartAnimals$setRolled(boolean rolled) {
        this.smartAnimals$rolled = rolled;
    }

    @Override
    @Unique
    public boolean smartAnimals$isGravityCharge() {
        return this.smartAnimals$gravity;
    }

    @Override
    @Unique
    public void smartAnimals$setGravityCharge(boolean gravity) {
        this.smartAnimals$gravity = gravity;
    }

    @Inject(
            method = "onHitEntity",
            at = @At("TAIL")
    )
    private void smartAnimals$liftTarget(EntityHitResult hit, CallbackInfo ci) {
        if (!this.smartAnimals$isGravityCharge()) {
            return;
        }

        AbstractWindCharge self = (AbstractWindCharge) (Object) this;
        if (!(self.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(hit.getEntity() instanceof LivingEntity victim)) {
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.WIND_CHARGE_GRAVITY)) {
            return;
        }

        com.smartanimals.mechanics.Mechanics.witness(
                self,
                com.smartanimals.mechanics.Mechanic.WIND_CHARGE_GRAVITY
        );

        victim.addEffect(
                new MobEffectInstance(
                        MobEffects.LEVITATION,
                        BreezeConfig.BREEZE_GRAVITY_LEVITATION_TICKS
                )
        );

        level.sendParticles(
                ParticleTypes.END_ROD,
                victim.getX(),
                victim.getY() + victim.getBbHeight() * 0.5D,
                victim.getZ(),
                24,
                victim.getBbWidth() * 0.6D,
                victim.getBbHeight() * 0.5D,
                victim.getBbWidth() * 0.6D,
                0.02D
        );
    }
}
