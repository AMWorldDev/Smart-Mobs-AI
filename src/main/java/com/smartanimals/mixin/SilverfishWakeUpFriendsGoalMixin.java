package com.smartanimals.mixin;

import com.smartanimals.ai.SilverfishSwarmAlert;

import net.minecraft.world.entity.monster.Silverfish;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.entity.monster.Silverfish$SilverfishWakeUpFriendsGoal")
public abstract class SilverfishWakeUpFriendsGoalMixin {

    @Shadow
    @Final
    private Silverfish silverfish;

    @Shadow
    private int lookForFriends;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$deferVanillaWakeDuringSwarm(
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (SilverfishSwarmAlert.isInOperation(silverfish)) {
            lookForFriends = 0;
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "notifyHurt", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$ignoreDamageWakeDuringSwarm(CallbackInfo ci) {
        if (SilverfishSwarmAlert.isInOperation(silverfish)) {
            ci.cancel();
        }
    }
}
