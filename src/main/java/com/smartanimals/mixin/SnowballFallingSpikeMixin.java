package com.smartanimals.mixin;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import com.smartanimals.entity.FallingSpikeCompat;
import com.smartanimals.entity.FallingSpikeKnockback;
import com.smartanimals.entity.IceBallCompat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
public class SnowballFallingSpikeMixin {

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void smartAnimals$knockFallingSpike(EntityHitResult hit, CallbackInfo ci) {
        Projectile projectile = (Projectile) (Object) this;
        if (!(projectile instanceof Snowball) && !IceBallCompat.isIceBall(projectile)
                || !(hit.getEntity() instanceof FallingBlockEntity falling)
                || !(projectile.level() instanceof ServerLevel)
                || !FallingSpikeCompat.isFallingSpike(falling)
                || !Mechanics.enabled(Mechanic.SNOWBALL_FALLING_SPIKES)) {
            return;
        }

        if (!FallingSpikeKnockback.knockAside(falling, projectile.getDeltaMovement())) {
            return;
        }

        if (projectile.getOwner() instanceof ServerPlayer thrower) {
            Mechanics.discover(thrower, Mechanic.SNOWBALL_FALLING_SPIKES);
        }
    }
}
