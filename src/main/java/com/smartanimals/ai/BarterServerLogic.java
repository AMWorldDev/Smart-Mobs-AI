package com.smartanimals.ai;

import com.smartanimals.mechanics.Difficulty;
import com.smartanimals.network.BarterSyncS2C;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;

public final class BarterServerLogic {
   public static final int DISCOUNT_PERCENT_TRUSTED = 10;
   public static final double DISCOUNT_CHANCE = 0.03;
   public static final double BONUS_PAGE_EVENT_CHANCE = 0.03;
   public static final double BONUS_TWO_PAGE_CHANCE = 0.2;
   private static final Map<SessionKey, BarterData> SESSIONS = new ConcurrentHashMap();

   private BarterServerLogic() {
   }

   private record SessionKey(UUID piglinUUID, UUID playerUUID) {
   }

   private static SessionKey sessionKey(UUID piglinUUID, UUID playerUUID) {
      return new SessionKey(piglinUUID, playerUUID);
   }

   public static void storeSession(BarterData data) {
      SESSIONS.put(sessionKey(data.getPiglinUUID(), data.getPlayerUUID()), data);
   }

   public static BarterData getSession(Piglin piglin, Player player) {
      return piglin != null && player != null ? SESSIONS.get(sessionKey(piglin.getUUID(), player.getUUID())) : null;
   }

   public static void removeSession(Piglin piglin, Player player) {
      if (piglin != null && player != null) {
         SESSIONS.remove(sessionKey(piglin.getUUID(), player.getUUID()));
      }
   }

   public static void syncSnapshot(ServerLevel level, Piglin piglin, ServerPlayer player, BarterData data) {
      BarterSyncS2C.sendToClient(player, BarterDataSnapshot.from(level, piglin, player, data));
   }

   public static void syncOpenMenus(MinecraftServer server) {
      syncOpenMenus(server, (PiglinBarterReaction)null);
   }

   public static void syncOpenMenus(MinecraftServer server, PiglinBarterReaction trustChangeReaction) {
      for(ServerPlayer player : server.getPlayerList().getPlayers()) {
         AbstractContainerMenu openMenu = player.containerMenu;
         if (openMenu instanceof PiglinBarterMenu barterMenu) {
            Piglin piglin = barterMenu.getPiglin();
            if (piglin != null) {
               Level var8 = piglin.level();
               if (var8 instanceof ServerLevel) {
                  ServerLevel level = (ServerLevel)var8;
                  barterMenu.refreshForGlobalTrustChange(trustChangeReaction);
                  BarterData session = getSession(piglin, player);
                  if (session != null) {
                     syncSnapshot(level, piglin, player, session);
                  }
               }
            }
         }
      }

   }

   public static void syncTrustChange(MinecraftServer server, PiglinBarterReaction reaction) {
      syncOpenMenus(server, reaction);
   }

   public static void syncTrustChange(ServerPlayer player, PiglinBarterReaction reaction) {
      AbstractContainerMenu openMenu = player.containerMenu;
      if (openMenu instanceof PiglinBarterMenu barterMenu) {
         Piglin piglin = barterMenu.getPiglin();
         if (piglin != null) {
            Level var6 = piglin.level();
            if (var6 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var6;
               barterMenu.refreshForGlobalTrustChange(reaction);
               BarterData session = getSession(piglin, player);
               if (session != null) {
                  syncSnapshot(level, piglin, player, session);
               }

               return;
            }
         }

      }
   }

   public static BarterData openBarter(ServerLevel level, Piglin piglin, Player player, RandomSource random) {
      BarterData data = new BarterData(player.getUUID(), piglin.getUUID());
      data.setOpenTick(level.getGameTime());
      populate(data, level, piglin, player, random);
      return data;
   }

   public static void populate(BarterData data, ServerLevel level, Piglin piglin, Player player, RandomSource random) {
      double trust = PiglinTrust.getTrust(level, player.getUUID());
      boolean bonusEligible = PiglinTrust.canHaveBonusPages(trust);
      PiglinTradeData tradeData = PiglinTradeData.get(level);
      if (tradeData.hasGeneratedDiscountRoll(piglin.getUUID(), player.getUUID())) {
         data.setDiscountRoll(tradeData.getDiscountRoll(piglin.getUUID(), player.getUUID()));
      } else {
         double discountRoll = random.nextDouble();
         data.setDiscountRoll(discountRoll);
         tradeData.setDiscountRoll(piglin.getUUID(), player.getUUID(), discountRoll);
      }

      refreshDiscountForTrust(data, trust);
      if (tradeData.hasGeneratedBonusOffers(piglin.getUUID(), player.getUUID())) {
         data.restoreBonusOffers(tradeData.getBonusOfferCount(piglin.getUUID(), player.getUUID()), tradeData.getBonusOfferIds(piglin.getUUID(), player.getUUID()));
      } else {
         int extra = bonusEligible ? rollBonusPageCount(trust, random) : 0;
         if (extra > 0) {
            pickBonusOffers(data, level, piglin, player, random, extra, trust);
         }

         data.setExtraOfferCount(data.getBonusRewardIds().size());
         tradeData.setBonusOffers(piglin.getUUID(), player.getUUID(), data.getBonusRewardIds().size(), data.getBonusRewardIds());
      }

      filterUnavailableSpecialBonusOffers(data, level, piglin, player, trust);
      data.setExtraOfferCount(data.getBonusRewardIds().size());
      PiglinTrading.createBonusTrades(level, piglin, player, data.getBonusRewardIds());
      data.markDirty();
   }

   static boolean filterUnavailableSpecialBonusOffers(
           BarterData session,
           ServerLevel level,
           Piglin piglin,
           Player player,
           double trust
   ) {
      if (level == null || piglin == null || player == null
              || PiglinTradeRandomizer.hasHighTrust(trust)) {
         return false;
      }

      return filterUnavailableSpecialBonusOffers(
              PiglinTradeData.get(level), piglin.getUUID(), player.getUUID(), session, trust);
   }

   static boolean filterUnavailableSpecialBonusOffers(
           PiglinTradeData store,
           UUID piglinUuid,
           UUID playerUuid,
           BarterData session,
           double trust
   ) {
      if (store == null
              || piglinUuid == null
              || playerUuid == null
              || PiglinTradeRandomizer.hasHighTrust(trust)) {
         return false;
      }

      List<String> storedIds = store.getBonusOfferIds(piglinUuid, playerUuid);
      List<String> eligibleIds = new ArrayList<>(storedIds.size());
      List<PiglinTradeData.TradeData> eligibleTrades = new ArrayList<>(storedIds.size());
      int baseCount = store.getOfferCount(piglinUuid, playerUuid);
      if (baseCount <= 0) {
         baseCount = PiglinTrading.BASE_OFFERS;
      }

      boolean removed = false;
      for (int i = 0; i < storedIds.size(); i++) {
         String rewardId = storedIds.get(i);
         if (PiglinTradeRandomizer.requiresHighTrust(rewardId)) {
            removed = true;
         } else {
            eligibleIds.add(rewardId);
            eligibleTrades.add(store.getTrade(piglinUuid, playerUuid, baseCount + i));
         }
      }

      if (removed) {
         for (int i = baseCount; i < 7; i++) {
            if (store.getTrade(piglinUuid, playerUuid, i) != null) {
               store.setTrade(piglinUuid, playerUuid, i, null);
            }
         }
         for (int i = 0; i < eligibleTrades.size(); i++) {
            PiglinTradeData.TradeData trade = eligibleTrades.get(i);
            if (trade != null) {
               store.setTrade(piglinUuid, playerUuid, baseCount + i, trade);
            }
         }
         store.clearBonusOffers(piglinUuid, playerUuid);
         store.setBonusOffers(piglinUuid, playerUuid, eligibleIds.size(), eligibleIds);
      }

      boolean sessionChanged = session != null
              && !session.getBonusRewardIds().equals(eligibleIds);
      if (sessionChanged) {
         session.restoreBonusOffers(eligibleIds.size(), eligibleIds);
      }
      return removed || sessionChanged;
   }

   public static void refreshDiscountForTrust(BarterData data, double trust) {
      double chance = getDiscountChance(trust);
      boolean active = data.getDiscountRoll() < chance;
      data.setDiscountActive(active);
      data.setDiscountPercent(active ? DISCOUNT_PERCENT_TRUSTED : 0);
   }

   public static double getDiscountChance(double trust) {
      if (trust < 20.0D) {
         return 0.0D;
      }
      int trustStep = (int)Math.floor(trust);
      return Math.min(0.10D, 0.03D + Math.max(0, (trustStep - 20) / 10) / 100.0D);
   }

   static int rollBonusPageCount(double trust, RandomSource random) {
      return PiglinTrust.canHaveBonusPages(trust) && random != null ? rollBonusPageCount(trust, random.nextDouble(), random.nextDouble()) : 0;
   }

   static int rollBonusPageCount(double trust, double eventRoll, double pageCountRoll) {
      if (PiglinTrust.canHaveBonusPages(trust) && !(eventRoll >= 0.03 * Difficulty.rareChanceMultiplier())) {
         return pageCountRoll < 0.8 ? 1 : 2;
      } else {
         return 0;
      }
   }

   private static void pickBonusOffers(
           BarterData data,
           ServerLevel level,
           Piglin piglin,
           Player player,
           RandomSource random,
           int extraCount,
           double trust
   ) {
      BarterRewardTable table = BarterRewardTable.getInstance();
      PiglinTradeData tradeData = PiglinTradeData.get(level);
      Set<String> excluded = table.getExcludedUniqueIds(tradeData.getTrades(piglin.getUUID(), player.getUUID()));
      excluded.addAll(tradeData.getPreviousRewardIds(piglin.getUUID(), player.getUUID()));
      int silentBladeClaimed = PiglinBarterStats.getStats(level, piglin, player).getSilentBladeClaimed();
      if (silentBladeClaimed > 0) {
         PiglinTradeReward silentBlade = table.getSilentBlade();
         if (silentBlade != null) {
            excluded.add(silentBlade.getId());
         }
      }

      data.clearBonusOffers();

      for(int i = 0; i < extraCount; ++i) {
         PiglinTradeReward reward = table.getRandomReward(random, excluded, trust);
         if (reward == null) {
            break;
         }

         excluded.add(reward.getId());
         PiglinTradeData.get(level).generatedExtraOffer(piglin.getUUID(), player.getUUID());
         data.addBonusRewardId(reward.getId());
      }

   }

   public static void openAndSync(ServerLevel level, Piglin piglin, ServerPlayer player, RandomSource random) {
      BarterData data = openBarter(level, piglin, player, random);
      storeSession(data);
      BarterSyncS2C.sendToClient(player, BarterDataSnapshot.from(level, piglin, player, data));
   }
}
