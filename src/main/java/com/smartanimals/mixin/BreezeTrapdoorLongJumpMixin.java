package com.smartanimals.mixin;

import com.smartanimals.ai.TrapdoorAwareness;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.breeze.LongJump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LongJump.class)
public abstract class BreezeTrapdoorLongJumpMixin {
    @Inject(
            method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/breeze/Breeze;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$avoidLongJumpNearOpenTrapdoor(
            ServerLevel level, Breeze breeze, CallbackInfoReturnable<Boolean> cir) {
        if (smartAnimals$hasNearbyOpenTrapdoor(breeze)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "canStillUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/breeze/Breeze;J)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$stopLongJumpNearOpenTrapdoor(
            ServerLevel level, Breeze breeze, long timestamp, CallbackInfoReturnable<Boolean> cir) {
        if (smartAnimals$hasNearbyOpenTrapdoor(breeze)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "stop(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/breeze/Breeze;J)V",
            at = @At("HEAD")
    )
    private void smartAnimals$brakeLongJumpNearOpenTrapdoor(
            ServerLevel level, Breeze breeze, long timestamp, CallbackInfo ci) {
        if (smartAnimals$hasNearbyOpenTrapdoor(breeze)) {
            var motion = breeze.getDeltaMovement();
            breeze.setDeltaMovement(0.0D, motion.y, 0.0D);
        }
    }

    @Unique
    private static boolean smartAnimals$hasNearbyOpenTrapdoor(Breeze breeze) {
        return TrapdoorAwareness.hasAwareness(breeze)
                && breeze.getBrain().hasMemoryValue(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR);
    }
}
