package com.smartanimals.mixin;

import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.cubemob.Slime;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class SlimeStickyTargetMixin {

    @Inject(method = "isAttackable", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$stickyNotAttackable(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Slime slime
                && SlimeStickyState.isTrapActive(SlimeStickyState.phase(slime))) {
            cir.setReturnValue(false);
        }
    }
}
