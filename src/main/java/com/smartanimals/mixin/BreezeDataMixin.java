package com.smartanimals.mixin;

import com.smartanimals.entity.BreezeState;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class BreezeDataMixin {

    private static final String TAG_DECOY = "SmartAnimalsDecoy";

    @Inject(
            method = "defineSynchedData",
            at = @At("TAIL")
    )
    private void smartAnimals$defineDecoyData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if ((Object) this instanceof Breeze) {
            BreezeState.define(builder);
        }
    }

    @Inject(
            method = "addAdditionalSaveData",
            at = @At("TAIL")
    )
    private void smartAnimals$saveDecoy(ValueOutput output, CallbackInfo ci) {
        if ((Object) this instanceof Breeze breeze) {
            if (BreezeState.isDecoy(breeze)) {
                output.putBoolean(TAG_DECOY, true);
            }
        }
    }

    @Inject(
            method = "readAdditionalSaveData",
            at = @At("TAIL")
    )
    private void smartAnimals$readDecoy(ValueInput input, CallbackInfo ci) {
        if ((Object) this instanceof Breeze breeze) {
            BreezeState.setDecoy(breeze, input.getBooleanOr(TAG_DECOY, false));

            BreezeState.setClimbMode(breeze, 0);

            breeze.setNoGravity(false);
        }
    }
}
