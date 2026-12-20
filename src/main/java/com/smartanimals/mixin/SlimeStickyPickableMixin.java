package com.smartanimals.mixin;

import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class SlimeStickyPickableMixin {

    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$stickyNotPickable(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Slime slime
                && SlimeStickyState.isTrapActive(SlimeStickyState.phase(slime))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$stickyNotPushable(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Slime slime
                && SlimeStickyState.isTrapActive(SlimeStickyState.phase(slime))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$stickyNoPush(CallbackInfo ci) {
        if ((Object) this instanceof Slime slime
                && SlimeStickyState.isTrapActive(SlimeStickyState.phase(slime))) {
            ci.cancel();
        }
    }
}
