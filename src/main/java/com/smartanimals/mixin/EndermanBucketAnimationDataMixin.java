package com.smartanimals.mixin;

import com.smartanimals.entity.EndermanBucketAnimationState;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enderman;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class EndermanBucketAnimationDataMixin {
    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void smartAnimals$defineBucketAnimation(
            SynchedEntityData.Builder builder,
            CallbackInfo ci) {
        if ((Object) this instanceof Enderman) {
            EndermanBucketAnimationState.define(builder);
        }
    }
}
