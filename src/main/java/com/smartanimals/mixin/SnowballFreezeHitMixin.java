package com.smartanimals.mixin;

import com.smartanimals.entity.IceBallCompat;
import com.smartanimals.mechanics.SnowballFreezeSystem;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
public class SnowballFreezeHitMixin {

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void smartAnimals$recordSnowballHit(EntityHitResult hit, CallbackInfo ci) {
        if ((Object) this instanceof Snowball) {
            SnowballFreezeSystem.onSnowballHit(hit.getEntity());
        } else if (IceBallCompat.isIceBall((net.minecraft.world.entity.Entity) (Object) this)) {
            SnowballFreezeSystem.onSnowballHit(hit.getEntity(), 2);
        }
    }
}
