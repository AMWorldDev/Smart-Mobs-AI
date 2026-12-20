package com.smartanimals.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;

public final class BarterDataSnapshot {
   public final double trust;
   public final int trustTier;
   public final boolean discountActive;
   public final int discountPercent;
   public final int extraOfferCount;
   public final List<String> history;
   public final int tradesTotal;
   public final int totalGoldSpent;
   public final int discountTrades;
   public final int raisedTrades;
   public final int bonusTrades;
   public final int extraOffersGenerated;
   public final int silentBladeClaimed;
   public final int largestRaisePaid;
   public final int highestTrust;
   public final int[] rarityCounts;

   private BarterDataSnapshot(int trustQuarterUnits, int trustTier, boolean discountActive, int discountPercent, int extraOfferCount, List<String> history, int tradesTotal, int totalGoldSpent, int discountTrades, int raisedTrades, int bonusTrades, int extraOffersGenerated, int silentBladeClaimed, int largestRaisePaid, int highestTrust, int[] rarityCounts) {
      this.trust = (double)Math.max(0, Math.min(PiglinTrust.MAX_TRUST_QUARTER_UNITS, trustQuarterUnits)) / (double)4.0F;
      this.trustTier = trustTier;
      this.discountActive = discountActive;
      this.discountPercent = discountPercent;
      this.extraOfferCount = extraOfferCount;
      this.history = unmodifiableCopy(history);
      this.tradesTotal = tradesTotal;
      this.totalGoldSpent = totalGoldSpent;
      this.discountTrades = discountTrades;
      this.raisedTrades = raisedTrades;
      this.bonusTrades = bonusTrades;
      this.extraOffersGenerated = extraOffersGenerated;
      this.silentBladeClaimed = silentBladeClaimed;
      this.largestRaisePaid = largestRaisePaid;
      this.highestTrust = highestTrust;
      this.rarityCounts = rarityCounts == null ? new int[0] : rarityCounts.clone();
   }

   private static List<String> unmodifiableCopy(List<String> list) {
      return list == null ? List.of() : Collections.unmodifiableList(new ArrayList(list));
   }

   public static BarterDataSnapshot from(ServerLevel level, Piglin piglin, Player player, BarterData data) {
      BarterStats stats = PiglinBarterStats.getStats(level, piglin, player);
      List<String> history = PiglinBarterStats.getHistory(level, piglin, player);
      PiglinTradeRarity[] rarities = PiglinTradeRarity.values();
      int[] rc = new int[rarities.length];

      for(int i = 0; i < rarities.length; ++i) {
         rc[i] = stats.getRarityCount(rarities[i]);
      }

      int trustQuarterUnits = PiglinTrust.getTrustQuarterUnits(level, player.getUUID());
      return new BarterDataSnapshot(trustQuarterUnits, PiglinTrust.getTrustTier((double)trustQuarterUnits / (double)4.0F), data.isDiscountActive(), data.getDiscountPercent(), data.getExtraOfferCount(), history, stats.getTradesTotal(), stats.getTotalGoldSpent(), stats.getDiscountTrades(), stats.getRaisedTrades(), stats.getBonusTrades(), stats.getExtraOffersGenerated(), stats.getSilentBladeClaimed(), stats.getLargestRaisePaid(), stats.getHighestTrust(), rc);
   }

   public void write(FriendlyByteBuf buf) {
      writeInt(buf, (int)Math.round(this.trust * (double)4.0F));
      writeInt(buf, this.trustTier);
      buf.writeBoolean(this.discountActive);
      writeInt(buf, this.discountPercent);
      writeInt(buf, this.extraOfferCount);
      writeStringList(buf, this.history);
      writeInt(buf, this.tradesTotal);
      writeInt(buf, this.totalGoldSpent);
      writeInt(buf, this.discountTrades);
      writeInt(buf, this.raisedTrades);
      writeInt(buf, this.bonusTrades);
      writeInt(buf, this.extraOffersGenerated);
      writeInt(buf, this.silentBladeClaimed);
      writeInt(buf, this.largestRaisePaid);
      writeInt(buf, this.highestTrust);
      writeIntArray(buf, this.rarityCounts);
   }

   public static BarterDataSnapshot read(FriendlyByteBuf buf) {
      int trustQuarterUnits = readInt(buf);
      int trustTier = readInt(buf);
      boolean discountActive = buf.readBoolean();
      int discountPercent = readInt(buf);
      int extraOfferCount = readInt(buf);
      List<String> history = readStringList(buf);
      int tradesTotal = readInt(buf);
      int totalGoldSpent = readInt(buf);
      int discountTrades = readInt(buf);
      int raisedTrades = readInt(buf);
      int bonusTrades = readInt(buf);
      int extraOffersGenerated = readInt(buf);
      int silentBladeClaimed = readInt(buf);
      int largestRaisePaid = readInt(buf);
      int highestTrust = readInt(buf);
      int[] rarityCounts = readIntArray(buf);
      return new BarterDataSnapshot(trustQuarterUnits, trustTier, discountActive, discountPercent, extraOfferCount, history, tradesTotal, totalGoldSpent, discountTrades, raisedTrades, bonusTrades, extraOffersGenerated, silentBladeClaimed, largestRaisePaid, highestTrust, rarityCounts);
   }

   private static void writeInt(FriendlyByteBuf buf, int value) {
      buf.writeVarInt(value);
   }

   private static int readInt(FriendlyByteBuf buf) {
      return buf.readVarInt();
   }

   private static void writeStringList(FriendlyByteBuf buf, List<String> list) {
      List<String> safe = list == null ? List.of() : list;
      writeInt(buf, safe.size());

      for(String s : safe) {
         buf.writeUtf(s);
      }

   }

   private static List<String> readStringList(FriendlyByteBuf buf) {
      int size = readInt(buf);
      List<String> list = new ArrayList(size);

      for(int i = 0; i < size; ++i) {
         list.add(buf.readUtf());
      }

      return list;
   }

   private static void writeIntArray(FriendlyByteBuf buf, int[] array) {
      int[] safe = array == null ? new int[0] : array;
      writeInt(buf, safe.length);

      for(int value : safe) {
         writeInt(buf, value);
      }

   }

   private static int[] readIntArray(FriendlyByteBuf buf) {
      int size = readInt(buf);
      int[] array = new int[size];

      for(int i = 0; i < size; ++i) {
         array[i] = readInt(buf);
      }

      return array;
   }
}
