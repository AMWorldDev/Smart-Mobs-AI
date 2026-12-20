package com.smartanimals.mixin;

import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.Slime;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class SlimeStickyDataMixin {

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void smartAnimals$defineStickyState(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if ((Object) this instanceof Slime) {
            SlimeStickyState.define(builder);
        }
    }
}
