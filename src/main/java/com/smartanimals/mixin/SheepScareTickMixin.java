package com.smartanimals.mixin;

import com.smartanimals.mechanics.ChickenScareSystem;
import com.smartanimals.mechanics.CowScareSystem;
import com.smartanimals.mechanics.PigScareSystem;
import com.smartanimals.mechanics.SheepScareSystem;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class SheepScareTickMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$scareTick(CallbackInfo ci) {
        if ((Object) this instanceof Sheep sheep) {
            SheepScareSystem.tick(sheep);
        } else if ((Object) this instanceof Cow cow) {
            CowScareSystem.tick(cow);
        } else if ((Object) this instanceof Pig pig) {
            PigScareSystem.tick(pig);
        } else if ((Object) this instanceof Chicken chicken) {
            ChickenScareSystem.tick(chicken);
        }
    }
}
