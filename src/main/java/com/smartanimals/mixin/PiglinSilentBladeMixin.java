package com.smartanimals.mixin;

import com.smartanimals.ai.PiglinSilentBlade;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Piglin.class)
public class PiglinSilentBladeMixin {

    @Inject(method = "finalizeSpawn", at = @At("TAIL"))
    private void smartAnimals$spawnWithSilentBlade(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            EntitySpawnReason spawnReason,
            SpawnGroupData spawnData,
            CallbackInfoReturnable<SpawnGroupData> cir
    ) {
        Piglin piglin = (Piglin) (Object) this;
        if (spawnReason == EntitySpawnReason.LOAD
                || spawnReason == EntitySpawnReason.DIMENSION_TRAVEL
                || piglin.isBaby()
                || PiglinSilentBlade.rollSpawn(level.getRandom()) == false) {
            return;
        }
        piglin.setItemSlot(EquipmentSlot.MAINHAND, PiglinSilentBlade.createBlade());
        piglin.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        PiglinSilentBlade.markDarkCityPiglin(piglin);
    }
}
