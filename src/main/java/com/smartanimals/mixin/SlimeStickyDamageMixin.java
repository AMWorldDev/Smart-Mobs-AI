package com.smartanimals.mixin;

import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.Slime;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractCubeMob.class)
public class SlimeStickyDamageMixin {

    @Inject(method = "canDealDamage", at = @At("RETURN"), cancellable = true)
    private void smartAnimals$trapCannotDealDamage(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Slime slime
                && SlimeStickyState.isTrapActive(SlimeStickyState.phase(slime))) {
            cir.setReturnValue(false);
        }
    }
}
