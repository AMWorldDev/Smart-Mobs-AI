package com.smartanimals.mixin;

import com.smartanimals.ai.PiglinTrust;
import com.smartanimals.ai.PiglinUtil;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PiglinAi.class})
public class PiglinAiMixin {
   private static final Map<Piglin, UUID> SMART_ANIMALS_THROWERS = new WeakHashMap();

   @Inject(
      method = {"pickUpItem"},
      at = {@At("HEAD")}
   )
   private static void smartAnimals$trackGoldPickup(ServerLevel level, Piglin piglin, ItemEntity itemEntity, CallbackInfo ci) {
      if (itemEntity.getItem().getItem() == Items.GOLD_INGOT) {
         EntityReference<?> thrower = ((ItemEntityAccessor)itemEntity).smartAnimals$getThrower();
         if (thrower != null) {
            UUID throwerUUID = thrower.getUUID();
            if (throwerUUID != null) {
               SMART_ANIMALS_THROWERS.put(piglin, throwerUUID);
               ServerPlayer player = level.getServer().getPlayerList().getPlayer(throwerUUID);
               if (player != null) {
                  PiglinTrust.recordVanillaBarter(player, 1);
               }
            }
         }
      }
   }

   @Inject(
      method = {"getBarterResponseItems"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void smartAnimals$checkBarterReward(Piglin piglin, CallbackInfoReturnable<List<ItemStack>> cir) {
      if (com.smartanimals.ai.PiglinSilentBlade.isDarkCityPiglin(piglin)) {
         cir.setReturnValue(List.of());
         return;
      }
      UUID throwerUUID = (UUID)SMART_ANIMALS_THROWERS.get(piglin);
      if (throwerUUID != null) {
         Player thrower = null;

         for(Player player : piglin.level().players()) {
            if (player.getUUID().equals(throwerUUID)) {
               thrower = player;
               break;
            }
         }

         if (thrower == null) {
            SMART_ANIMALS_THROWERS.remove(piglin);
         } else if (PiglinTrust.hasPiglinCurse(thrower)) {
            cir.setReturnValue(List.of());
            SMART_ANIMALS_THROWERS.remove(piglin);
         } else if (PiglinUtil.hasPiglinGoldProtection(thrower)) {
            SMART_ANIMALS_THROWERS.remove(piglin);
         } else {
            cir.setReturnValue(List.of());
            SMART_ANIMALS_THROWERS.remove(piglin);
         }
      }
   }

   @Inject(
      method = {"isWearingSafeArmor"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void smartAnimals$goldSaveCountsAsGoldArmor(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
      if (entity instanceof Player player) {
         if (PiglinTrust.hasPiglinCurse(player)) {
            cir.setReturnValue(false);
         } else if (PiglinTrust.hasGoldSave(player)) {
            cir.setReturnValue(true);
         } else if (com.smartanimals.ai.PiglinSilentBlade.isVisiblyHoldingSilentBlade(player)) {
            cir.setReturnValue(true);
         }
      }

   }

   @Inject(
      method = {"isPlayerHoldingLovedItem"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void smartAnimals$visibleSilentBladeIsLoved(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
      if (entity instanceof Player player
              && com.smartanimals.ai.PiglinSilentBlade.isVisiblyHoldingSilentBlade(player)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(
      method = {"isNearestValidAttackTarget"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void smartAnimals$silentBladeWarriorTargetsGoldArmor(
           ServerLevel level,
           Piglin piglin,
           LivingEntity target,
           CallbackInfoReturnable<Boolean> cir) {
      if (com.smartanimals.ai.PiglinSilentBlade.isEligibleWarriorTarget(piglin, target)) {
         cir.setReturnValue(true);
      } else if (com.smartanimals.ai.PiglinSilentBlade.isDarkCityPiglin(piglin)
              && com.smartanimals.ai.PiglinSilentBlade.holdsSilentBlade(piglin)
              && target instanceof Player player
              && com.smartanimals.ai.PiglinSilentBlade.isVisiblyHoldingSilentBlade(player)) {
         cir.setReturnValue(false);
      }
   }
}
