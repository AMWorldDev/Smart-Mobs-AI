package com.smartanimals.ai;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

public final class BarterStats {
   private int tradesTotal;
   private int totalGoldSpent;
   private int discountTrades;
   private int raisedTrades;
   private int bonusTrades;
   private int extraOffersGenerated;
   private int silentBladeClaimed;
   private int largestRaisePaid;
   private int highestTrust;
   private Map<PiglinTradeRarity, Integer> rarityCounts;
   private static final PiglinTradeRarity[] RARITY_VALUES = PiglinTradeRarity.values();

   private Map<PiglinTradeRarity, Integer> rarityCounts() {
      if (this.rarityCounts == null) {
         this.rarityCounts = new EnumMap(PiglinTradeRarity.class);
      }
      return this.rarityCounts;
   }

   public void record(PiglinTradeRarity rarity, boolean silentBlade, boolean discounted, boolean bonus, int raisePaid, int goldSpent, int trustAfter) {
      ++this.tradesTotal;
      this.totalGoldSpent += Math.max(0, goldSpent);
      if (discounted) {
         ++this.discountTrades;
      }

      if (raisePaid > 0) {
         ++this.raisedTrades;
      }

      if (bonus) {
         ++this.bonusTrades;
      }

      if (silentBlade) {
         ++this.silentBladeClaimed;
      }

      if (rarity != null) {
         this.rarityCounts().merge(rarity, 1, Integer::sum);
      }

      if (raisePaid > this.largestRaisePaid) {
         this.largestRaisePaid = raisePaid;
      }

      this.highestTrust = Math.max(this.highestTrust, Math.max(0, Math.min(PiglinTrust.MAX_TRUST, trustAfter)));
   }

   public void generatedExtraOffer() {
      ++this.extraOffersGenerated;
   }

   public int getTradesTotal() {
      return this.tradesTotal;
   }

   public int getTotalGoldSpent() {
      return this.totalGoldSpent;
   }

   public int getDiscountTrades() {
      return this.discountTrades;
   }

   public int getRaisedTrades() {
      return this.raisedTrades;
   }

   public int getBonusTrades() {
      return this.bonusTrades;
   }

   public int getExtraOffersGenerated() {
      return this.extraOffersGenerated;
   }

   public int getSilentBladeClaimed() {
      return this.silentBladeClaimed;
   }

   public int getLargestRaisePaid() {
      return this.largestRaisePaid;
   }

   public int getHighestTrust() {
      return this.highestTrust;
   }

   public int getRarityCount(PiglinTradeRarity rarity) {
      return rarity == null || this.rarityCounts == null ? 0 : (Integer)this.rarityCounts.getOrDefault(rarity, 0);
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putInt("TradesTotal", this.tradesTotal);
      tag.putInt("TotalGoldSpent", this.totalGoldSpent);
      tag.putInt("DiscountTrades", this.discountTrades);
      tag.putInt("RaisedTrades", this.raisedTrades);
      tag.putInt("BonusTrades", this.bonusTrades);
      tag.putInt("ExtraOffersGenerated", this.extraOffersGenerated);
      tag.putInt("SilentBladeClaimed", this.silentBladeClaimed);
      tag.putInt("LargestRaisePaid", this.largestRaisePaid);
      tag.putInt("HighestTrust", this.highestTrust);
      CompoundTag rarityTag = new CompoundTag();

      if (this.rarityCounts != null) {
         for(Map.Entry<PiglinTradeRarity, Integer> entry : this.rarityCounts.entrySet()) {
            rarityTag.putInt(((PiglinTradeRarity)entry.getKey()).name(), (Integer)entry.getValue());
         }
      }

      tag.put("RarityCounts", rarityTag);
      return tag;
   }

   public int[] saveCompact() {
      int raritySize = this.rarityCounts == null ? 0 : this.rarityCounts.size();
      int[] packed = new int[9 + raritySize * 2];
      packed[0] = this.tradesTotal;
      packed[1] = this.totalGoldSpent;
      packed[2] = this.discountTrades;
      packed[3] = this.raisedTrades;
      packed[4] = this.bonusTrades;
      packed[5] = this.extraOffersGenerated;
      packed[6] = this.silentBladeClaimed;
      packed[7] = this.largestRaisePaid;
      packed[8] = this.highestTrust;
      int position = 9;

      if (this.rarityCounts != null) {
         for(Map.Entry<PiglinTradeRarity, Integer> entry : this.rarityCounts.entrySet()) {
            packed[position++] = ((PiglinTradeRarity)entry.getKey()).ordinal();
            packed[position++] = (Integer)entry.getValue();
         }
      }

      return packed;
   }

   public static BarterStats loadCompact(int[] list) {
      BarterStats stats = new BarterStats();
      stats.tradesTotal = Math.max(0, at(list, 0));
      stats.totalGoldSpent = Math.max(0, at(list, 1));
      stats.discountTrades = Math.max(0, at(list, 2));
      stats.raisedTrades = Math.max(0, at(list, 3));
      stats.bonusTrades = Math.max(0, at(list, 4));
      stats.extraOffersGenerated = Math.max(0, at(list, 5));
      stats.silentBladeClaimed = Math.max(0, at(list, 6));
      stats.largestRaisePaid = Math.max(0, at(list, 7));
      stats.highestTrust = Math.max(0, Math.min(PiglinTrust.MAX_TRUST, at(list, 8)));
      for(int i = 9; i + 1 < list.length; i += 2) {
         int ordinal = list[i];
         int count = list[i + 1];
         if (ordinal >= 0 && ordinal < RARITY_VALUES.length) {
            stats.rarityCounts().put(RARITY_VALUES[ordinal], Math.max(0, count));
         }
      }

      return stats;
   }

   private static int at(int[] array, int index) {
      return index < array.length ? array[index] : 0;
   }

   public static BarterStats load(CompoundTag tag) {
      BarterStats stats = new BarterStats();
      stats.tradesTotal = Math.max(0, tag.getIntOr("TradesTotal", 0));
      stats.totalGoldSpent = Math.max(0, tag.getIntOr("TotalGoldSpent", 0));
      stats.discountTrades = Math.max(0, tag.getIntOr("DiscountTrades", 0));
      stats.raisedTrades = Math.max(0, tag.getIntOr("RaisedTrades", 0));
      stats.bonusTrades = Math.max(0, tag.getIntOr("BonusTrades", 0));
      stats.extraOffersGenerated = Math.max(0, tag.getIntOr("ExtraOffersGenerated", 0));
      stats.silentBladeClaimed = Math.max(0, tag.getIntOr("SilentBladeClaimed", 0));
      stats.largestRaisePaid = Math.max(0, tag.getIntOr("LargestRaisePaid", 0));
      stats.highestTrust = Math.max(0, Math.min(PiglinTrust.MAX_TRUST, tag.getIntOr("HighestTrust", 0)));
      if (tag.contains("RarityCounts")) {
         CompoundTag rarityTag = tag.getCompoundOrEmpty("RarityCounts");

         for(String key : rarityTag.keySet()) {
            try {
               PiglinTradeRarity rarity = PiglinTradeRarity.valueOf(key);
               stats.rarityCounts().put(rarity, Math.max(0, rarityTag.getIntOr(key, 0)));
            } catch (IllegalArgumentException var6) {
            }
         }
      }

      return stats;
   }
}
