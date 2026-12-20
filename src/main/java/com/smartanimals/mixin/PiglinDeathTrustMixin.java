package com.smartanimals.mixin;

import com.smartanimals.ai.PiglinTradeData;
import com.smartanimals.ai.PiglinTrust;
import com.smartanimals.util.CowMilkData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LivingEntity.class})
public class PiglinDeathTrustMixin {
   @Inject(
      method = {"die"},
      at = {@At("TAIL")}
   )
   private void smartAnimals$decreasePiglinTrust(DamageSource damageSource, CallbackInfo ci) {
      LivingEntity entity = (LivingEntity)(Object)this;
      if (entity.level() instanceof ServerLevel serverLevel) {

         if (entity instanceof Piglin) {
            PiglinTradeData.get(serverLevel).forgetPiglin(entity.getUUID());
         } else if (entity instanceof AbstractCow) {
            CowMilkData.get(serverLevel).forgetCow(entity.getUUID());
         }
      }
      if (entity.level() instanceof ServerLevel) {
         Entity var5 = damageSource.getEntity();
         if (var5 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var5;
            if (entity instanceof PiglinBrute) {
               PiglinTrust.recordPiglinBruteKill(player);
            } else if (entity instanceof Piglin) {
               PiglinTrust.recordPiglinKill(player);
            }

            return;
         }
      }

   }
}
