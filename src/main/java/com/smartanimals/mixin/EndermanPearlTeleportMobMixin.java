package com.smartanimals.mixin;

import com.smartanimals.ai.EndermanPearlTeleportManager;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public class EndermanPearlTeleportMobMixin {

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$saveTeleportState(ValueOutput output, CallbackInfo ci) {
        if ((Object) this instanceof Enderman enderman) {
            EndermanPearlTeleportManager.saveState(enderman, output);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$restoreTeleportState(ValueInput input, CallbackInfo ci) {
        if ((Object) this instanceof Enderman enderman) {
            EndermanPearlTeleportManager.restoreAfterLoad(enderman, input);
        }
    }

    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$stopTeleportingEndermanAttack(
            net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.entity.Entity target,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof Enderman enderman
                && EndermanPearlTeleportManager.isActive(enderman)) {
            cir.setReturnValue(false);
        }
    }
}
