package com.smartanimals.mixin;

import com.smartanimals.entity.FallingSpikeCompat;
import com.smartanimals.entity.FallingSpikeKnockback;
import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.phys.EntityHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWindCharge.class)
public class WindChargeFallingSpikeMixin {

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void smartAnimals$knockFallingSpike(EntityHitResult hit, CallbackInfo ci) {
        AbstractWindCharge charge = (AbstractWindCharge) (Object) this;
        if (!(hit.getEntity() instanceof FallingBlockEntity falling)
                || !(charge.level() instanceof ServerLevel)
                || !FallingSpikeCompat.isIcicle(falling)
                || !Mechanics.enabled(Mechanic.SNOWBALL_FALLING_SPIKES)
                || !FallingSpikeKnockback.knockAside(falling, charge.getDeltaMovement())) {
            return;
        }

        if (charge.getOwner() instanceof ServerPlayer thrower) {
            Mechanics.discover(thrower, Mechanic.SNOWBALL_FALLING_SPIKES);
        }
    }
}
