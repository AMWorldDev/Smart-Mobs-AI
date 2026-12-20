package com.smartanimals.mixin;

import com.smartanimals.entity.ZombieAxeJumpAttackState;
import com.smartanimals.entity.ZombieSwordSweepState;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class ZombieAxeAttackDataMixin {

    @Inject(
            method = "defineSynchedData",
            at = @At("TAIL")
    )
    private void smartAnimals$defineAxeAttackState(
            SynchedEntityData.Builder builder,
            CallbackInfo ci) {
        if ((Object) this instanceof Zombie) {
            ZombieAxeJumpAttackState.define(builder);
            ZombieSwordSweepState.define(builder);
        }
    }
}
