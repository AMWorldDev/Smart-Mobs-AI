package com.smartanimals.ai;

import com.smartanimals.entity.PiglinBarterAnimationState;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BarterPurchaseHandler {
   private BarterPurchaseHandler() {
   }

   public static void recordBasePurchase(ServerLevel level, Player player, Piglin piglin, PiglinTradeReward reward, int purchaseCount, int amount, boolean discounted, int raisePaid, int goldSpent, boolean bonusPage) {
      if (player instanceof ServerPlayer serverPlayer) {
         recordSuccessfulPurchases(level, piglin, serverPlayer, reward, purchaseCount, bonusPage, discounted, raisePaid, goldSpent);
      }
   }

   private static void recordSuccessfulPurchases(ServerLevel level, Piglin piglin, ServerPlayer player, PiglinTradeReward reward, int purchaseCount, boolean bonus, boolean discounted, int raisePaid, int goldSpent) {
      boolean goldSaveGranted = false;
      int count = Math.max(0, purchaseCount);

      for(int i = 0; i < count; ++i) {
         boolean currentGoldSave = PiglinTrust.recordPurchase(player, reward);
         goldSaveGranted |= currentGoldSave;
         PiglinBarterStats.recordPurchase(level, piglin, player, reward, bonus, discounted, raisePaid, goldSpent, currentGoldSave ? PiglinTrust.MAX_TRUST : (int)Math.round(PiglinTrust.getTrust(level, player)));
         awardFreeGift(level, player);
      }

      if (count > 0) {
         PiglinBarterAnimationState.purchased(piglin);
         BarterServerLogic.syncTrustChange(player, goldSaveGranted ? PiglinBarterReaction.GOLD_SAVE_GRANTED : PiglinBarterReaction.TRUST_CHANGED);
      }
   }

   private static void awardFreeGift(ServerLevel level, ServerPlayer player) {
      if (PiglinBarterSettings.shouldGiveFreeGift(player.getRandom())) {
         PiglinTradeReward reward = PiglinTradeRandomizer.getRandomFreeGiftReward(player.getRandom());
         if (reward != null) {
            ItemStack gift = PiglinTradeItemFactory.createReward(level, reward, 1);
            if (!gift.isEmpty()) {
               Component giftName = gift.getHoverName();
               if (!player.getInventory().add(gift)) {
                  player.drop(gift, false, Prediction.PREDICTED);
               }

               player.sendSystemMessage(Component.translatable("message.smartmobs.piglin_free_gift", new Object[]{giftName}));
            }
         }
      }
   }
}
