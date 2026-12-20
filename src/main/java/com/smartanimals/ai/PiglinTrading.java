package com.smartanimals.ai;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class PiglinTrading {
   private static final Map<Piglin, Player> ACTIVE_TRADES = new WeakHashMap();
   public static final int BASE_OFFERS = 5;
   public static final int GOLD_DEAL_PRICE = 1;
   public static final int MAX_GOLD_DEALS = 3;

   private PiglinTrading() {
   }

   public static void start(Piglin piglin, Player player) {
      if (piglin != null && player != null) {
         if (!PiglinTrust.hasPiglinCurse(player)) {
            if (piglin.level() instanceof ServerLevel) {
               ACTIVE_TRADES.put(piglin, player);
               ServerLevel level = (ServerLevel)piglin.level();
               PiglinTradeData data = PiglinTradeData.get(level);
               data.advanceRestock(piglin.getUUID(), level.getGameTime());
               double trust = PiglinTrust.getTrust(level, player.getUUID());
               removeUnavailableSpecialOffers(data, piglin.getUUID(), player.getUUID(), trust);
               PiglinTradeData.TradeData[] trades = data.getTrades(piglin.getUUID(), player.getUUID());
               for (int i = 0; i < trades.length; i++) {
                  PiglinTradeData.TradeData trade = trades[i];
                  if (trade != null && normalizeStoredOfferPrice(
                          trade, findRewardByTradeId(trade.getRewardId()))) {
                     data.setTrade(piglin.getUUID(), player.getUUID(), i, trade);
                  }
               }
               Set<String> excludedRewardIds = new HashSet(data.getPreviousRewardIds(piglin.getUUID(), player.getUUID()));

               for(String rewardId : data.getBonusOfferIds(piglin.getUUID(), player.getUUID())) {
                  PiglinTradeReward reward = BarterRewardTable.getInstance().getById(rewardId);
                  if (reward != null && reward.isUnique() && reward.getItem() != null) {
                     excludedRewardIds.add(reward.getId());
                  }
               }

               int offerCount = data.getOfferCount(piglin.getUUID(), player.getUUID());
               if (offerCount <= 0) {
                  int existing = 0;

                  for(PiglinTradeData.TradeData t : trades) {
                     if (t != null) {
                        ++existing;
                     }
                  }

                  if (existing > 0) {
                     offerCount = existing;
                     data.setOfferCount(piglin.getUUID(), player.getUUID(), existing);
                  } else {
                     offerCount = PiglinTradeRandomizer.rollOfferCount(piglin.getRandom());
                     data.setOfferCount(piglin.getUUID(), player.getUUID(), -offerCount);
                  }
               }

               for(int i = 0; i < offerCount; ++i) {
                  if (trades[i] != null) {
                     String rewardId = trades[i].getRewardId();

                     for(PiglinTradeReward reward : PiglinTradeRandomizer.getRewards()) {
                        if (createRewardId(reward).equals(rewardId)) {
                           excludedRewardIds.add(reward.getId());
                           break;
                        }
                     }
                  }
               }

               BarterData session = BarterServerLogic.getSession(piglin, player);
               if (session != null) {
                  for(String rewardId : session.getBonusRewardIds()) {
                     PiglinTradeReward reward = BarterRewardTable.getInstance().getById(rewardId);
                     if (reward != null && reward.isUnique() && reward.getItem() != null) {
                        excludedRewardIds.add(reward.getId());
                     }
                  }
               }

               int goldDeals = countGoldDeals(trades);
               for(int i = 0; i < offerCount; ++i) {
                  if (trades[i] == null) {
                     PiglinTradeReward reward = PiglinTradeRandomizer.getRandomReward(
                             piglin.getRandom(), excludedRewardIds, trust);
                     if (reward != null) {
                        excludedRewardIds.add(reward.getId());
                        int price = rollOfferPrice(piglin, reward, goldDeals < MAX_GOLD_DEALS);
                        if (price == GOLD_DEAL_PRICE) {
                           goldDeals++;
                        }
                        int amount = PiglinTradeRandomizer.getRandomAmount(reward, piglin.getRandom());
                        PiglinTrading.TradeDataFix.createTrade(data, piglin, player, i, reward, price, amount);
                     }
                  }
               }

               piglin.getNavigation().stop();
            }
         }
      }
   }

   public static PiglinTradeData.TradeData getTrade(Piglin piglin, Player player, int index) {
      if (piglin != null && player != null) {
         if (index >= 0 && index < 7) {
            if (!(piglin.level() instanceof ServerLevel)) {
               return null;
            } else {
               ServerLevel level = (ServerLevel)piglin.level();
               PiglinTradeData data = PiglinTradeData.get(level);
               removeUnavailableSpecialOffers(
                       data,
                       piglin.getUUID(),
                       player.getUUID(),
                       PiglinTrust.getTrust(level, player.getUUID())
               );
               PiglinTradeData.TradeData trade = data.getTrade(piglin.getUUID(), player.getUUID(), index);
               if (trade != null && normalizeStoredOfferPrice(
                       trade, findRewardByTradeId(trade.getRewardId()))) {
                  data.setTrade(piglin.getUUID(), player.getUUID(), index, trade);
               }
               return trade;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean purchase(Piglin piglin, Player player, int index) {
      return purchase(piglin, player, index, 1);
   }

   public static boolean purchase(Piglin piglin, Player player, int index, int amount) {
      if (piglin != null && player != null && amount > 0) {
         if (PiglinTrust.hasPiglinCurse(player)) {
            return false;
         } else if (index >= 0 && index < 7) {
            if (!(piglin.level() instanceof ServerLevel)) {
               return false;
            } else {
               ServerLevel level = (ServerLevel)piglin.level();
               PiglinTradeData data = PiglinTradeData.get(level);
               PiglinTradeData.TradeData trade = getTrade(piglin, player, index);
               if (trade == null) {
                  return false;
               } else if (!trade.canPurchase()) {
                  return false;
               } else if (!trade.addPurchases(amount)) {
                  return false;
               } else {
                  data.setTrade(piglin.getUUID(), player.getUUID(), index, trade);
                  return true;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean rollbackPurchase(Piglin piglin, Player player, int index) {
      return rollbackPurchases(piglin, player, index, 1);
   }

   public static boolean rollbackPurchases(Piglin piglin, Player player, int index, int amount) {
      if (piglin == null || player == null || index < 0 || index >= 7 || amount <= 0
            || !(piglin.level() instanceof ServerLevel level)) {
         return false;
      }
      PiglinTradeData data = PiglinTradeData.get(level);
      PiglinTradeData.TradeData trade = getTrade(piglin, player, index);
      if (trade == null || trade.getPurchases() <= 0) {
         return false;
      }
      trade.rollbackPurchases(amount);
      data.setTrade(piglin.getUUID(), player.getUUID(), index, trade);
      return true;
   }

   public static boolean canPurchase(Piglin piglin, Player player, int index) {
      PiglinTradeData.TradeData trade = getTrade(piglin, player, index);
      return trade != null && !PiglinTrust.hasPiglinCurse(player) && trade.canPurchase();
   }

   static boolean normalizeStoredOfferPrice(
           PiglinTradeData.TradeData trade,
           PiglinTradeReward reward
   ) {
      if (trade == null || reward == null || trade.getBasePrice() == GOLD_DEAL_PRICE) {
         return false;
      }

      int oldPrice = trade.getBasePrice();
      int newPrice = Math.max(reward.getMinPrice(), Math.min(reward.getMaxPrice(), oldPrice));
      if (newPrice == oldPrice) {
         return false;
      }

      int oldRaisedPrice = trade.getRaisedPrice();
      long raiseDelta = Math.max(0L, (long)oldRaisedPrice - oldPrice);
      trade.setBasePrice(newPrice);
      if (oldRaisedPrice > 0) {
         trade.setRaisedPrice((int)Math.min(Integer.MAX_VALUE, (long)newPrice + raiseDelta));
      }
      return true;
   }

   public static boolean isTrading(Piglin piglin) {
      return piglin != null && ACTIVE_TRADES.containsKey(piglin);
   }

   public static boolean isOutOfStock(Piglin piglin) {
      if (piglin != null) {
         Level var2 = piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            return PiglinTradeData.get(level).isOutOfStock(piglin.getUUID());
         }
      }

      return false;
   }

   public static long getRestockDeadline(Piglin piglin) {
      if (piglin != null && piglin.level() instanceof ServerLevel level) {
         return PiglinTradeData.get(level).getRestockDeadline(piglin.getUUID());
      }
      return 0L;
   }

   public static boolean isRestockCurrent(Piglin piglin, Player player, long openedRestockAt) {
      if (piglin != null && player != null && piglin.level() instanceof ServerLevel level) {
         return PiglinTradeData.get(level).isRestockCurrent(
                 piglin.getUUID(), openedRestockAt, level.getGameTime());
      }
      return false;
   }

   public static int getOfferCount(Piglin piglin, Player player) {
      return 5;
   }

   public static void tickRestock(Piglin piglin) {
      if (piglin == null || !piglin.isAlive() || piglin.tickCount % 20 != 0
              || !(piglin.level() instanceof ServerLevel level)) {
         return;
      }
      PiglinTradeData data = PiglinTradeData.get(level);
      if (!data.hasRestockTimer(piglin.getUUID())
              || !data.advanceRestock(piglin.getUUID(), level.getGameTime())) {
         return;
      }
      Player player = ACTIVE_TRADES.get(piglin);
      if (player == null) {
         return;
      }
      start(piglin, player);
      BarterData session = BarterServerLogic.getSession(piglin, player);
      if (session != null) {
         session.setOpenTick(level.getGameTime());
         BarterServerLogic.populate(session, level, piglin, player, piglin.getRandom());
      }
      if (player.containerMenu instanceof PiglinBarterMenu menu) {
         menu.refreshForRestock();
         if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer && session != null) {
            BarterServerLogic.syncSnapshot(level, piglin, serverPlayer, session);
         }
      }
   }

   public static void tick(Piglin piglin) {
      if (piglin != null) {
         Player player = (Player)ACTIVE_TRADES.get(piglin);
         if (player != null) {
            if (player.isAlive() && !player.isSpectator()) {
               if (!piglin.isAlive()) {
                  stop(piglin);
               } else {
                  Level var3 = piglin.level();
                  if (var3 instanceof ServerLevel) {
                     ServerLevel level = (ServerLevel)var3;
                     if (level.getGameTime() % 20L == 0L) {
                        tickSpamCooldown(piglin, player, level);
                     }
                  }

                  clearStaleTradeReactions(piglin, player);
                  piglin.getNavigation().stop();
               }
            } else {
               stop(piglin);
            }
         }
      }
   }

   private static void clearStaleTradeReactions(Piglin piglin, Player player) {
      Level var3 = piglin.level();
      if (var3 instanceof ServerLevel level) {
         if (level.getGameTime() % 100L == 0L) {
            PiglinTradeData data = PiglinTradeData.get(level);
            PiglinTradeData.TradeData[] trades = data.getTrades(piglin.getUUID(), player.getUUID());

            for(int i = 0; i < trades.length; ++i) {
               PiglinTradeData.TradeData trade = trades[i];
               if (trade != null && !trade.isRaisePending() && (trade.getReaction() != 0 || trade.getRefusedReason() != 0)) {
                  trade.clearUiState();
                  trades[i] = trade;
               }
            }         }
      }
   }

   private static void tickSpamCooldown(Piglin piglin, Player player, ServerLevel level) {
      PiglinTradeData data = PiglinTradeData.get(level);

      for(int i = 0; i < 7; ++i) {
         PiglinTradeData.TradeData trade = data.getTrade(piglin.getUUID(), player.getUUID(), i);
         if (trade != null && trade.getSpamCooldown() > 0) {
            trade.setSpamCooldown(Math.max(0, trade.getSpamCooldown() - 20));
         }
      }   }

   public static void stop(Piglin piglin) {
      if (piglin != null) {
         ACTIVE_TRADES.remove(piglin);
         piglin.getNavigation().stop();
      }
   }

   public static void createBonusTrades(ServerLevel level, Piglin piglin, Player player, List<String> rewardIds) {
      if (level != null && piglin != null && player != null && rewardIds != null) {
         PiglinTradeData data = PiglinTradeData.get(level);
         double trust = PiglinTrust.getTrust(level, player.getUUID());
         removeUnavailableSpecialOffers(data, piglin.getUUID(), player.getUUID(), trust);
         int baseCount = data.getOfferCount(piglin.getUUID(), player.getUUID());
         if (baseCount <= 0) {
            baseCount = 5;
         }

         int goldDeals = countGoldDeals(data.getTrades(piglin.getUUID(), player.getUUID()));
         for(int i = 0; i < rewardIds.size() && baseCount + i < 7; ++i) {
            int pageIndex = baseCount + i;
            if (data.getTrade(piglin.getUUID(), player.getUUID(), pageIndex) == null) {
               PiglinTradeReward reward = BarterRewardTable.getInstance().getById((String)rewardIds.get(i));
               if (reward != null
                       && (!PiglinTradeRandomizer.requiresHighTrust(reward)
                       || PiglinTradeRandomizer.hasHighTrust(trust))) {
                  int price = rollOfferPrice(piglin, reward, goldDeals < MAX_GOLD_DEALS);
                  if (price == GOLD_DEAL_PRICE) {
                     goldDeals++;
                  }
                  PiglinTrading.TradeDataFix.createTrade(data, piglin, player, pageIndex, reward, price, PiglinTradeRandomizer.getRandomAmount(reward, piglin.getRandom()));
               }
            }
         }
      }
   }

   static boolean removeUnavailableSpecialOffers(
           PiglinTradeData data,
           UUID piglinUuid,
           UUID playerUuid,
           double trust
   ) {
      if (data == null
              || piglinUuid == null
              || playerUuid == null
              || PiglinTradeRandomizer.hasHighTrust(trust)) {
         return false;
      }

      boolean removed = false;
      for (int i = 0; i < 7; i++) {
         PiglinTradeData.TradeData trade = data.getTrade(piglinUuid, playerUuid, i);
         if (trade != null && PiglinTradeRandomizer.requiresHighTrust(trade.getRewardId())) {
            data.setTrade(piglinUuid, playerUuid, i, null);
            removed = true;
         }
      }
      return removed;
   }

   private static int countGoldDeals(PiglinTradeData.TradeData[] trades) {
      int count = 0;
      for(PiglinTradeData.TradeData trade : trades) {
         if (trade != null && trade.getBasePrice() == GOLD_DEAL_PRICE) {
            count++;
         }
      }
      return count;
   }

   private static int rollOfferPrice(Piglin piglin, PiglinTradeReward reward, boolean goldDealAllowed) {
      net.minecraft.util.RandomSource random = piglin.getRandom();
      return goldDealAllowed && !reward.isSilentBlade() && PiglinBarterSettings.shouldOfferGoldDeal(random)
              ? GOLD_DEAL_PRICE
              : PiglinTradeRandomizer.getRandomPrice(reward, random);
   }

   public static void revertGoldDeals(Piglin piglin, Player player, int purchasedIndex) {
      if (piglin == null || player == null || !(piglin.level() instanceof ServerLevel level)) {
         return;
      }
      PiglinTradeData data = PiglinTradeData.get(level);
      PiglinTradeData.TradeData[] trades = data.getTrades(piglin.getUUID(), player.getUUID());
      net.minecraft.util.RandomSource random = piglin.getRandom();

      for(int i = 0; i < trades.length; ++i) {
         if (i == purchasedIndex) {
            continue;
         }
         PiglinTradeData.TradeData trade = trades[i];
         if (trade == null || trade.getBasePrice() != GOLD_DEAL_PRICE) {
            continue;
         }
         PiglinTradeReward reward = findRewardByTradeId(trade.getRewardId());
         if (reward == null) {
            continue;
         }
         trade.setBasePrice(PiglinTradeRandomizer.getRandomPrice(reward, random));
         trade.setRaisedPrice(0);
         data.setTrade(piglin.getUUID(), player.getUUID(), i, trade);
      }
   }

   private static PiglinTradeReward findRewardByTradeId(String tradeId) {
      if (tradeId == null || tradeId.isEmpty()) {
         return null;
      }
      for(PiglinTradeReward reward : PiglinTradeRandomizer.getRewards()) {
         if (reward != null && createRewardId(reward).equals(tradeId)) {
            return reward;
         }
      }
      return null;
   }

   public static String createRewardId(PiglinTradeReward reward) {
      if (reward == null) {
         return "";
      } else if (reward.isSilentBlade()) {
         return "silent_blade|" + reward.getType().name();
      } else if (reward.getItem() == null) {
         return "";
      } else {
         Identifier key = BuiltInRegistries.ITEM.getKey(reward.getItem());
         String var10000 = key.toString();
         return var10000 + "|" + reward.getType().name();
      }
   }

   private static final class TradeDataFix {
      private static void createTrade(PiglinTradeData data, Piglin piglin, Player player, int index, PiglinTradeReward reward, int price, int amount) {
         int purchaseLimit = reward.getPurchaseLimit();
         if (purchaseLimit > 1) {
            purchaseLimit = piglin.getRandom().nextInt(3) + 2;
         }

         PiglinTradeData.TradeData trade = new PiglinTradeData.TradeData(PiglinTrading.createRewardId(reward), price, amount, purchaseLimit);
         data.setTrade(piglin.getUUID(), player.getUUID(), index, trade);
      }
   }
}
