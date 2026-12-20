package com.smartanimals.ai;

import com.smartanimals.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class PiglinTradeRandomizer {
   private static final List<PiglinTradeReward> REWARDS = new ArrayList();
   private static volatile List<PiglinTradeReward> rewardsView;
   public static final double SILENT_BLADE_CHANCE = PiglinBarterSettings.SILENT_BLADE_CHANCE;
   public static final double NETHERITE_SCRAP_CHANCE = 0.02;
   public static final double ANCIENT_DEBRIS_CHANCE = 0.03;
   public static final double HIGH_TRUST_SPECIAL_MIN_TRUST = 100.0D;
   public static final int SILENT_BLADE_MIN_PRICE = 30;
   public static final int SILENT_BLADE_MAX_PRICE = 36;
   private static final String SILENT_BLADE_REWARD_ID = "silent_blade|SILENT_BLADE";
   private static final String NETHERITE_SCRAP_REWARD_ID = "minecraft:netherite_scrap|NORMAL";
   private static final String ANCIENT_DEBRIS_REWARD_ID = "minecraft:ancient_debris|NORMAL";

   private PiglinTradeRandomizer() {
   }

   public static PiglinTradeReward getRandomFreeGiftReward(RandomSource random) {
      if (random == null) {
         return null;
      } else {
         double totalWeight = (double)0.0F;

         for(PiglinTradeReward reward : REWARDS) {
            if (isEligibleFreeGift(reward)) {
               totalWeight += reward.getChance();
            }
         }

         if (totalWeight <= (double)0.0F) {
            return null;
         } else {
            double roll = random.nextDouble() * totalWeight;
            double currentWeight = (double)0.0F;

            for(PiglinTradeReward reward : REWARDS) {
               if (isEligibleFreeGift(reward)) {
                  currentWeight += reward.getChance();
                  if (roll < currentWeight) {
                     return reward;
                  }
               }
            }

            return null;
         }
      }
   }

   static boolean isEligibleFreeGift(PiglinTradeReward reward) {
      return reward != null && !reward.isSilentBlade() && reward.getChance() > (double)0.0F && reward.getItem() != Items.NETHERITE_SCRAP && reward.getItem() != Items.ANCIENT_DEBRIS;
   }

   public static PiglinTradeReward getRandomReward(RandomSource random) {
      return getRandomReward(random, Set.of(), true, 0.0D);
   }

   public static PiglinTradeReward getRandomReward(RandomSource random, Set<String> excludedRewardIds) {
      return getRandomReward(random, excludedRewardIds, true, 0.0D);
   }

   public static PiglinTradeReward getRandomReward(
           RandomSource random,
           Set<String> excludedRewardIds,
           double trust
   ) {
      return getRandomReward(random, excludedRewardIds, true, trust);
   }

   static PiglinTradeReward getRandomReward(RandomSource random, Set<String> excludedRewardIds, boolean excludeAnyReward) {
      return getRandomReward(random, excludedRewardIds, excludeAnyReward, 0.0D);
   }

   static PiglinTradeReward getRandomReward(
           RandomSource random,
           Set<String> excludedRewardIds,
           boolean excludeAnyReward,
           double trust
   ) {
      if (random == null) {
         return null;
      }
      Set<String> excluded = excludedRewardIds == null ? Set.of() : excludedRewardIds;
      PiglinTradeReward special = getSpecialReward(random.nextDouble(), excluded, excludeAnyReward, trust);
      if (special != null) {
         return special;
      }

      double totalWeight = 0.0D;
      for (PiglinTradeReward reward : REWARDS) {
         if (isWeightedReward(reward, excluded, excludeAnyReward)) {
            totalWeight += reward.getChance();
         }
      }
      if (totalWeight <= 0.0D) {
         return null;
      }

      double roll = random.nextDouble() * totalWeight;
      double currentWeight = 0.0D;
      for (PiglinTradeReward reward : REWARDS) {
         if (isWeightedReward(reward, excluded, excludeAnyReward)) {
            currentWeight += reward.getChance();
            if (roll < currentWeight) {
               return reward;
            }
         }
      }

      for (int i = REWARDS.size() - 1; i >= 0; --i) {
         PiglinTradeReward reward = REWARDS.get(i);
         if (isWeightedReward(reward, excluded, excludeAnyReward)) {
            return reward;
         }
      }
      return null;
   }

   static PiglinTradeReward getSpecialReward(double roll, Set<String> excludedRewardIds, boolean excludeAnyReward) {
      return getSpecialReward(roll, excludedRewardIds, excludeAnyReward, 0.0D);
   }

   static PiglinTradeReward getSpecialReward(
           double roll,
           Set<String> excludedRewardIds,
           boolean excludeAnyReward,
           double trust
   ) {
      if (roll < 0.0D || roll >= 1.0D) {
         return null;
      }
      Set<String> excluded = excludedRewardIds == null ? Set.of() : excludedRewardIds;
      PiglinTradeReward reward;
      if (roll < NETHERITE_SCRAP_CHANCE) {
         reward = findRegularReward(Items.NETHERITE_SCRAP);
      } else if (roll < NETHERITE_SCRAP_CHANCE + ANCIENT_DEBRIS_CHANCE) {
         reward = findRegularReward(Items.ANCIENT_DEBRIS);
      } else if (roll < NETHERITE_SCRAP_CHANCE + ANCIENT_DEBRIS_CHANCE + SILENT_BLADE_CHANCE) {
         if (excluded.contains(SILENT_BLADE_REWARD_ID)) {
            return null;
         }
         reward = getSilentBladeReward();
      } else {
         return null;
      }
      if (requiresHighTrust(reward) && !hasHighTrust(trust)) {
         return null;
      }
      return isExcluded(reward, excluded, excludeAnyReward) ? null : reward;
   }

   static boolean hasHighTrust(double trust) {
      return Double.isFinite(trust) && trust >= HIGH_TRUST_SPECIAL_MIN_TRUST;
   }

   static boolean requiresHighTrust(PiglinTradeReward reward) {
      return reward != null
              && (reward.getItem() == Items.NETHERITE_SCRAP || reward.getItem() == Items.ANCIENT_DEBRIS);
   }

   static boolean requiresHighTrust(String rewardId) {
      return NETHERITE_SCRAP_REWARD_ID.equals(rewardId)
              || ANCIENT_DEBRIS_REWARD_ID.equals(rewardId);
   }

   private static PiglinTradeReward findRegularReward(net.minecraft.world.item.Item item) {
      for (PiglinTradeReward reward : REWARDS) {
         if (reward.getItem() == item) {
            return reward;
         }
      }
      return null;
   }

   private static boolean isExcluded(PiglinTradeReward reward, Set<String> excluded, boolean excludeAnyReward) {
      return reward != null && excluded.contains(reward.getId()) && (excludeAnyReward || reward.isUnique());
   }

   private static boolean isWeightedReward(PiglinTradeReward reward, Set<String> excluded, boolean excludeAnyReward) {
      return reward != null
              && !reward.isSilentBlade()
              && reward.getItem() != Items.NETHERITE_SCRAP
              && reward.getItem() != Items.ANCIENT_DEBRIS
              && reward.getChance() > 0.0D
              && !isExcluded(reward, excluded, excludeAnyReward);
   }

   private static PiglinTradeReward getSilentBladeReward() {
      return SilentBladeHolder.REWARD;
   }

   public static int rollOfferCount(RandomSource random) {
      if (random == null) {
         return 5;
      } else {
         double roll = random.nextDouble() * (double)100.0F;
         if (roll < (double)9.0F) {
            return 2;
         } else if (roll < (double)31.0F) {
            return 3;
         } else if (roll < (double)55.0F) {
            return 4;
         } else if (roll < (double)77.0F) {
            return 5;
         } else {
            return roll < (double)91.0F ? 6 : 7;
         }
      }
   }

   public static int getRandomAmount(PiglinTradeReward reward, RandomSource random) {
      if (reward != null && random != null) {
         int min = reward.getMinAmount();
         int max = reward.getMaxAmount();
         return max <= min ? Math.max(0, min) : random.nextInt(max - min + 1) + min;
      } else {
         return 0;
      }
   }

   public static int getRandomPrice(PiglinTradeReward reward, RandomSource random) {
      if (reward != null && random != null) {
         int min = reward.getMinPrice();
         int max = reward.getMaxPrice();
         return max <= min ? Math.max(0, min) : random.nextInt(max - min + 1) + min;
      } else {
         return 0;
      }
   }

   public static List<PiglinTradeReward> getRewards() {
      List<PiglinTradeReward> view = rewardsView;
      if (view == null) {
         List<PiglinTradeReward> all = new ArrayList<>(REWARDS);
         all.add(SilentBladeHolder.REWARD);
         view = List.copyOf(all);
         rewardsView = view;
      }

      return view;
   }

   static List<PiglinTradeReward> getBaseRewards() {
      return List.copyOf(REWARDS);
   }

   static {
      REWARDS.add(offer(Items.GRAVEL, PiglinTradeRarity.COMMON, 34.0D, 6, 12, 3, 5, 4));
      REWARDS.add(offer(Items.BLACKSTONE, PiglinTradeRarity.COMMON, 32.0D, 6, 12, 2, 4, 4));
      REWARDS.add(offer(Items.BASALT, PiglinTradeRarity.COMMON, 32.0D, 6, 12, 3, 5, 4));
      REWARDS.add(offer(Items.NETHER_BRICKS, PiglinTradeRarity.COMMON, 28.0D, 3, 8, 2, 4, 4));
      REWARDS.add(offer(Items.STRING, PiglinTradeRarity.COMMON, 28.0D, 3, 9, 5, 7, 4));
      REWARDS.add(offer(Items.LEATHER, PiglinTradeRarity.COMMON, 26.0D, 2, 4, 2, 4, 4));
      REWARDS.add(offer(Items.BONE, PiglinTradeRarity.COMMON, 26.0D, 3, 5, 2, 4, 4));
      REWARDS.add(offer(Items.SOUL_SAND, PiglinTradeRarity.COMMON, 28.0D, 3, 8, 3, 5, 4));
      REWARDS.add(offer(Items.SPECTRAL_ARROW, PiglinTradeRarity.COMMON, 24.0D, 4, 8, 3, 6, 4));
      REWARDS.add(offer(Items.IRON_NUGGET, PiglinTradeRarity.COMMON, 28.0D, 6, 12, 4, 5, 4));
      REWARDS.add(offer(Items.QUARTZ, PiglinTradeRarity.COMMON, 24.0D, 3, 6, 3, 5, 4));
      REWARDS.add(offer(Items.GLOWSTONE_DUST, PiglinTradeRarity.COMMON, 26.0D, 2, 3, 2, 3, 4));
      REWARDS.add(offer(Items.FIRE_CHARGE, PiglinTradeRarity.COMMON, 22.0D, 1, 1, 2, 4, 4));
      REWARDS.add(offer(Items.MAGMA_CREAM, PiglinTradeRarity.COMMON, 20.0D, 1, 3, 2, 3, 4));
      REWARDS.add(offer(Items.POTION, PiglinTradeReward.RewardType.FIRE_RESISTANCE,
              PiglinTradeRarity.UNCOMMON, 12.0D, 1, 1, 7, 11, 4));
      REWARDS.add(offer(Items.SPLASH_POTION, PiglinTradeReward.RewardType.SPLASH_FIRE_RESISTANCE,
              PiglinTradeRarity.UNCOMMON, 9.0D, 1, 1, 8, 12, 4));
      REWARDS.add(offer(Items.ENDER_PEARL, PiglinTradeRarity.RARE, 12.0D, 1, 2, 5, 8, 4));
      REWARDS.add(offer(Items.OBSIDIAN, PiglinTradeRarity.UNCOMMON, 9.0D, 3, 5, 10, 13, 4));
      REWARDS.add(offer(Items.CRYING_OBSIDIAN, PiglinTradeRarity.UNCOMMON, 11.0D, 1, 1, 6, 8, 4));
      REWARDS.add(offer(Items.GILDED_BLACKSTONE, PiglinTradeRarity.UNCOMMON, 8.0D, 1, 2, 4, 7, 4));
      REWARDS.add(offer(Items.NETHER_WART, PiglinTradeRarity.COMMON, 12.0D, 2, 5, 2, 4, 6));
      REWARDS.add(offer(Items.SHROOMLIGHT, PiglinTradeRarity.UNCOMMON, 10.0D, 1, 3, 3, 5, 4));
      REWARDS.add(offer(Items.NETHERITE_SCRAP, PiglinTradeRarity.RARE,
              NETHERITE_SCRAP_CHANCE, 1, 2, 20, 25, 1));
      REWARDS.add(offer(Items.ANCIENT_DEBRIS, PiglinTradeRarity.UNCOMMON,
              ANCIENT_DEBRIS_CHANCE, 3, 5, 15, 20, 1));
      REWARDS.add(offer(Items.ENCHANTED_BOOK, PiglinTradeReward.RewardType.SOUL_SPEED_I,
              PiglinTradeRarity.UNCOMMON, 6.0D, 1, 1, 7, 11, 1));
      REWARDS.add(offer(Items.ENCHANTED_BOOK, PiglinTradeReward.RewardType.SOUL_SPEED_II,
              PiglinTradeRarity.RARE, 4.0D, 1, 1, 12, 15, 1));
      REWARDS.add(offer(Items.ENCHANTED_BOOK, PiglinTradeReward.RewardType.SOUL_SPEED_III,
              PiglinTradeRarity.VERY_RARE, 2.5D, 1, 1, 15, 18, 1));
      double bootsWeight = 5.0D / 3.0D;
      REWARDS.add(offer(Items.GOLDEN_BOOTS, PiglinTradeReward.RewardType.SOUL_SPEED_BOOTS_I,
              PiglinTradeRarity.VERY_RARE, bootsWeight, 1, 1, 8, 12, 1));
      REWARDS.add(offer(Items.GOLDEN_BOOTS, PiglinTradeReward.RewardType.SOUL_SPEED_BOOTS_II,
              PiglinTradeRarity.VERY_RARE, bootsWeight, 1, 1, 13, 16, 1));
      REWARDS.add(offer(Items.GOLDEN_BOOTS, PiglinTradeReward.RewardType.SOUL_SPEED_BOOTS,
              PiglinTradeRarity.VERY_RARE, bootsWeight, 1, 1, 16, 19, 1));
   }

   private static PiglinTradeReward offer(
           Item item,
           PiglinTradeRarity rarity,
           double weight,
           int minAmount,
           int maxAmount,
           int minPrice,
           int maxPrice,
           int purchaseLimit
   ) {
      return offer(item, PiglinTradeReward.RewardType.NORMAL, rarity, weight,
              minAmount, maxAmount, minPrice, maxPrice, purchaseLimit);
   }

   private static PiglinTradeReward offer(
           Item item,
           PiglinTradeReward.RewardType type,
           PiglinTradeRarity rarity,
           double weight,
           int minAmount,
           int maxAmount,
           int minPrice,
           int maxPrice,
           int purchaseLimit
   ) {
      return new PiglinTradeReward(item, type, rarity, weight,
              minAmount, maxAmount, minPrice, maxPrice, purchaseLimit);
   }

   private static final class SilentBladeHolder {
      private static final PiglinTradeReward REWARD = new PiglinTradeReward(
              ModItems.SILENT_BLADE,
              PiglinTradeReward.RewardType.SILENT_BLADE,
              (double)1.5F,
              1,
              1,
              SILENT_BLADE_MIN_PRICE,
              SILENT_BLADE_MAX_PRICE,
              1
      );
   }
}
