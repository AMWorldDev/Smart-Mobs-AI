package com.smartanimals.mixin;

import com.smartanimals.ai.BarterServerLogic;
import com.smartanimals.ai.PiglinBarterMenu;
import com.smartanimals.ai.PiglinTradeData;
import com.smartanimals.ai.PiglinTrading;
import com.smartanimals.ai.PiglinTrust;
import com.smartanimals.entity.PiglinBarterAnimationState;
import com.smartanimals.ai.PiglinUtil;
import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import com.smartanimals.util.GameplayTips;
import java.util.OptionalInt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Piglin.class})
public class PiglinEntityMixin {
   @Inject(
      method = {"mobInteract"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void smartAnimals$customPiglinBarter(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (!player.level().isClientSide()) {
         Piglin piglin = (Piglin)(Object)this;
         if (com.smartanimals.ai.PiglinSilentBlade.isDarkCityPiglin(piglin)) {
            cir.setReturnValue(InteractionResult.FAIL);
         } else if (!piglin.isBaby()) {
            if (PiglinTrust.hasPiglinCurse(player)) {
               cir.setReturnValue(InteractionResult.FAIL);
            } else if (!PiglinUtil.hasPiglinGoldProtection(player)) {
               GameplayTips.fire(player, "tip.smartmobs.piglin_gold", "minecraft:piglin");
               cir.setReturnValue(InteractionResult.FAIL);
            } else {
               PiglinTradeData tradeData = PiglinTradeData.getGlobalTrustData((ServerLevel)player.level());
               tradeData.clearArmorWarned(player.getUUID());
               PiglinTrading.start(piglin, player);
               BarterServerLogic.openAndSync((ServerLevel)player.level(), piglin, (ServerPlayer)player, RandomSource.create());
               OptionalInt openedMenu = player.openMenu(new SimpleMenuProvider((containerId, inventory, menuPlayer) -> new PiglinBarterMenu(containerId, inventory, piglin), Component.translatable("screen.smartanimals.piglin_barter")));
               if (openedMenu.isPresent()) {
                  PiglinBarterAnimationState.open(piglin);
                  Mechanics.discover((ServerPlayer)player, Mechanic.PIGLIN_BARTER, "minecraft:piglin", "witness");
               }

               cir.setReturnValue(openedMenu.isPresent() ? InteractionResult.SUCCESS : InteractionResult.FAIL);
            }
         }
      }
   }

   @Inject(
      method = {"wantsToPickUp"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void smartAnimals$disableGroundGoldBarter(ServerLevel level, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      Piglin piglin = (Piglin)(Object)this;
      if (stack.getItem() == Items.GOLD_INGOT) {
         label15: {
            LivingEntity var6 = piglin.getTarget();
            if (var6 instanceof Player) {
               Player target = (Player)var6;
               if (PiglinTrust.hasPiglinCurse(target)) {
                  break label15;
               }
            }

            if (Mechanics.vanillaGoldPickup()) {
               return;
            }
         }

         cir.setReturnValue(false);
      }

   }
}
