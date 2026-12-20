package com.smartanimals.mixin;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;

import net.minecraft.world.entity.ai.behavior.warden.Sniffing;
import net.minecraft.world.entity.monster.warden.Warden;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Sniffing.class)
public abstract class SniffingRadiusMixin {

    @ModifyArg(
            method = "lambda$stop$0",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/monster/warden/Warden;closerThan"
                            + "(Lnet/minecraft/world/entity/Entity;DD)Z"
            ),
            index = 1
    )
    private static double smartAnimals$widenSniffRadius(double original) {
        if (original == 6.0D
                && Mechanics.enabled(Mechanic.WARDEN_RAGE)) {
            return 8.0D;
        }
        return original;
    }
}
