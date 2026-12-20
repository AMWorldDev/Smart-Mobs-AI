package com.smartanimals.ai;

import net.minecraft.util.RandomSource;

public final class PiglinBarterSettings {
   public static final double SILENT_BLADE_CHANCE = 0.008;
   public static final double GOLD_DEAL_CHANCE = 0.01;

   private PiglinBarterSettings() {
   }

   public static boolean shouldOfferSilentBlade(RandomSource random) {
      return random.nextDouble() < 0.008;
   }

   public static boolean shouldOfferGoldDeal(RandomSource random) {
      return random != null && random.nextDouble() < GOLD_DEAL_CHANCE;
   }

   public static boolean shouldGiveFreeGift(RandomSource random) {
      return random != null && isFreeGiftRollSuccessful(random.nextDouble());
   }

   static boolean isFreeGiftRollSuccessful(double roll) {
      return roll >= (double)0.0F && roll < 0.01;
   }
}
