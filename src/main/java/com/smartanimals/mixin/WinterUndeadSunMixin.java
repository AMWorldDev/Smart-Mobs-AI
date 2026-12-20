package com.smartanimals.mixin;

import com.smartanimals.entity.WinterZombieCompat;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.Stray;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class WinterUndeadSunMixin {

    @Inject(method = "burnUndead", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$preventWinterUndeadBurning(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (mob instanceof Stray || WinterZombieCompat.isWinterZombie(mob)) {
            ci.cancel();
        }
    }
}
