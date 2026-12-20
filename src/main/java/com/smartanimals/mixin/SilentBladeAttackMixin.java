package com.smartanimals.mixin;

import com.smartanimals.ai.PiglinSilentBlade;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public class SilentBladeAttackMixin {

    @Inject(method = "doHurtTarget", at = @At("RETURN"))
    private void smartAnimals$silentBladeDarkness(
            ServerLevel level,
            Entity target,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!cir.getReturnValue()
                || !(((Object) this) instanceof Piglin piglin)
                || !(target instanceof LivingEntity living)
                || !PiglinSilentBlade.isDarkCityPiglin(piglin)
                || !PiglinSilentBlade.holdsSilentBlade(piglin)) {
            return;
        }
        PiglinSilentBlade.applyDarkness(living);
    }
}
