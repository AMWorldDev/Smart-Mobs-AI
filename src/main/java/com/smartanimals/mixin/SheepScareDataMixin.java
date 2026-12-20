package com.smartanimals.mixin;

import com.smartanimals.entity.ChickenScareState;
import com.smartanimals.entity.CowScareState;
import com.smartanimals.entity.PigScareState;
import com.smartanimals.entity.SheepScareState;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class SheepScareDataMixin {

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void smartAnimals$defineScareState(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if ((Object) this instanceof Sheep) {
            SheepScareState.define(builder);
        } else if ((Object) this instanceof Cow) {
            CowScareState.define(builder);
        } else if ((Object) this instanceof Pig) {
            PigScareState.define(builder);
        } else if ((Object) this instanceof Chicken) {
            ChickenScareState.define(builder);
        }
    }
}
