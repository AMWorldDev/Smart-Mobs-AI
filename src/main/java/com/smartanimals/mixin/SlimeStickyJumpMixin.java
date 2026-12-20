package com.smartanimals.mixin;

import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.Slime;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCubeMob.class)
public class SlimeStickyJumpMixin {

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$noTrapJump(CallbackInfo ci) {
        if ((Object) this instanceof Slime slime
                && SlimeStickyState.isTrapActive(SlimeStickyState.phase(slime))) {
            ci.cancel();
        }
    }
}
