package com.smartanimals.mixin;

import com.smartanimals.ai.PiglinSilentBlade;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class PiglinSilentBladeLootMixin {

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void smartAnimals$dropSilentBladeOnDeath(
            ServerLevel level,
            net.minecraft.world.damagesource.DamageSource damageSource,
            CallbackInfo ci
    ) {
        if (!((Object) this instanceof Piglin piglin)) {
            return;
        }
        if (PiglinSilentBlade.isDarkCityPiglin(piglin)
                && PiglinSilentBlade.holdsSilentBlade(piglin)
                && PiglinSilentBlade.rollDeathDrop(piglin.getRandom())) {
            piglin.spawnAtLocation(level, PiglinSilentBlade.createBlade());
        }
    }
}
