package com.smartanimals.mixin;

import com.smartanimals.entity.PiglinBarterAnimationState;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.Piglin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class PiglinBarterAnimationDataMixin {

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void smartAnimals$defineBarterAnimation(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if ((Object) this instanceof Piglin) {
            PiglinBarterAnimationState.define(builder);
        }
    }
}
