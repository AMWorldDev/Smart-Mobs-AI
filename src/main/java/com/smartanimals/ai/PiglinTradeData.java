package com.smartanimals.ai;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public class PiglinTradeData extends SavedData {
   private static final String DATA_NAME = "smartanimals_piglin_trades";
   private static final Codec<PiglinTradeData> CODEC;
   private static final SavedDataType<PiglinTradeData> TYPE;
   private static final int MAX_PIGLIN_DISCOVERY_REWARDS = 64;
   private final Map<UUID, Map<UUID, TradeData[]>> trades = new HashMap();
   private final Map<UUID, Map<UUID, String[]>> previousRewards = new HashMap();
   private final Map<UUID, Long> restockAt = new HashMap();

   private final Map<UUID, long[]> sellRolls = new HashMap();
   private final Set<UUID> soldOutPiglins = new HashSet();
   private final Map<UUID, Map<UUID, Integer>> offerCounts = new HashMap();
   private final Map<UUID, Map<UUID, BonusOfferState>> bonusOffers = new HashMap();
   public static final long RESTOCK_TICKS = 6000L;
   private final Map<UUID, PlayerTrustState> playerTrust = new HashMap();
   private final Map<UUID, Long> bastionTheftCooldownUntil = new HashMap();
   private final Map<UUID, Long> netherGoldOreCooldownUntil = new HashMap();
   private final Map<UUID, Long> goldBlockCooldownUntil = new HashMap();
   private final Set<UUID> piglinCursePlayers = new HashSet();
   private final Map<UUID, Set<String>> playerFavorites = new HashMap();
   private final Map<UUID, Set<String>> playerDiscovered = new HashMap();
   private final Map<UUID, Map<UUID, Set<String>>> piglinDiscovered = new HashMap();
   private boolean trustMigrationComplete;
   private final Map<UUID, Map<UUID, List<String>>> history = new HashMap();
   private final Map<UUID, Map<UUID, BarterStats>> stats = new HashMap();
   public static final int MAX_HISTORY = 20;
   private static final BonusOfferState EMPTY_BONUS_OFFER = new BonusOfferState();
   private static final PlayerTrustState DEFAULT_TRUST_STATE = new PlayerTrustState(80);

   private static final CompoundTag EMPTY_COMPOUND_TAG = new CompoundTag();
   private static final ListTag EMPTY_LIST_TAG = new ListTag();

   public static PiglinTradeData get(ServerLevel level) {
      return getLocal(level);
   }

   public static PiglinTradeData getGlobalTrustData(ServerLevel level) {
      MinecraftServer server = level.getServer();
      PiglinTradeData data = getLocal(server.overworld());
      data.migrateLegacyTrust(server);
      return data;
   }

   private static PiglinTradeData getLocal(ServerLevel level) {
      return (PiglinTradeData)level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
   }

   private void migrateLegacyTrust(MinecraftServer server) {
      if (!this.trustMigrationComplete) {
         for(ServerLevel level : server.getAllLevels()) {
            PiglinTradeData source = getLocal(level);

            for(Map.Entry<UUID, PlayerTrustState> entry : source.playerTrust.entrySet()) {
               if (!this.playerTrust.containsKey(entry.getKey())) {
                  this.playerTrust.put((UUID)entry.getKey(), (PlayerTrustState)entry.getValue());
               }
            }

            if (source != this && !source.playerTrust.isEmpty()) {
               source.playerTrust.clear();
               source.setDirty();
            }
         }

         this.trustMigrationComplete = true;
         this.setDirty();
      }
   }

   private static <V> Map<UUID, V> pairInner(Map<UUID, Map<UUID, V>> outer, UUID piglinUuid) {
      return piglinUuid == null ? null : outer.get(piglinUuid);
   }

   private static <V> V pairGet(Map<UUID, Map<UUID, V>> outer, UUID piglinUuid, UUID playerUuid) {
      Map<UUID, V> inner = pairInner(outer, piglinUuid);
      return inner == null ? null : inner.get(playerUuid);
   }

   private static <V> Map<UUID, V> pairInnerForWrite(Map<UUID, Map<UUID, V>> outer, UUID piglinUuid) {
      return outer.computeIfAbsent(piglinUuid, ignored -> new Object2ObjectOpenHashMap<>());
   }

   public boolean isFavorite(UUID playerUuid, String rewardId) {
      Set<String> set = (Set)this.playerFavorites.get(playerUuid);
      return set != null && set.contains(rewardId);
   }

   public void setFavorite(UUID playerUuid, String rewardId, boolean favorite) {
      if (playerUuid != null && rewardId != null && !rewardId.isEmpty()) {
         Set<String> set = (Set)this.playerFavorites.get(playerUuid);
         if (favorite) {
            if (set == null) {
               set = new HashSet();
               this.playerFavorites.put(playerUuid, set);
            }

            set.add(rewardId);
         } else if (set != null) {
            set.remove(rewardId);
            if (set.isEmpty()) {
               this.playerFavorites.remove(playerUuid);
            }
         }

         this.setDirty();
      }
   }

   public Set<String> getFavorites(UUID playerUuid) {
      Set<String> set = (Set)this.playerFavorites.get(playerUuid);
      return set == null ? Set.of() : Set.copyOf(set);
   }

   public int getFavoriteCount(UUID playerUuid) {
      Set<String> set = (Set)this.playerFavorites.get(playerUuid);
      return set == null ? 0 : set.size();
   }

   public boolean isDiscovered(UUID playerUuid, String rewardId) {
      Set<String> set = (Set)this.playerDiscovered.get(playerUuid);
      return set != null && set.contains(rewardId);
   }

   public void markDiscovered(UUID playerUuid, String rewardId) {
      if (playerUuid != null && rewardId != null && !rewardId.isEmpty()) {
         Set<String> set = (Set)this.playerDiscovered.get(playerUuid);
         if (set == null) {
            set = new HashSet();
            this.playerDiscovered.put(playerUuid, set);
         }

         if (set.add(rewardId)) {
            this.setDirty();
         }

      }
   }

   public Set<String> getDiscovered(UUID playerUuid) {
      Set<String> set = (Set)this.playerDiscovered.get(playerUuid);
      return set == null ? Set.of() : Set.copyOf(set);
   }

   public int getDiscoveredCount(UUID playerUuid) {
      Set<String> set = (Set)this.playerDiscovered.get(playerUuid);
      return set == null ? 0 : set.size();
   }

   public boolean isDiscoveredByPiglin(UUID piglinUuid, UUID playerUuid, String rewardId) {
      Set<String> set = pairGet(this.piglinDiscovered, piglinUuid, playerUuid);
      return set != null && set.contains(rewardId);
   }

   public void markDiscoveredByPiglin(UUID piglinUuid, UUID playerUuid, String rewardId) {
      if (piglinUuid != null && playerUuid != null && rewardId != null && !rewardId.isEmpty()) {
         Set<String> set = pairInnerForWrite(this.piglinDiscovered, piglinUuid)
                 .computeIfAbsent(playerUuid, ignored -> new HashSet());
         if ((set.size() < MAX_PIGLIN_DISCOVERY_REWARDS || set.contains(rewardId)) && set.add(rewardId)) {
            this.setDirty();
         }
      }
   }

   public CompoundTag save(CompoundTag tag) {
      Object2IntOpenHashMap<String> rewardIndex = new Object2IntOpenHashMap<>();
      List<String> rewardIds = new ArrayList();
      CompoundTag pairsTag = new CompoundTag();
      Set<UUID> piglinUuids = new HashSet();
      piglinUuids.addAll(this.trades.keySet());
      piglinUuids.addAll(this.previousRewards.keySet());
      piglinUuids.addAll(this.offerCounts.keySet());
      piglinUuids.addAll(this.bonusOffers.keySet());
      piglinUuids.addAll(this.piglinDiscovered.keySet());
      piglinUuids.addAll(this.history.keySet());
      piglinUuids.addAll(this.stats.keySet());

      Set<UUID> playerUuids = new HashSet();
      for(UUID piglinUuid : piglinUuids) {
         playerUuids.clear();
         addInnerKeys(playerUuids, this.trades.get(piglinUuid));
         addInnerKeys(playerUuids, this.previousRewards.get(piglinUuid));
         addInnerKeys(playerUuids, this.offerCounts.get(piglinUuid));
         addInnerKeys(playerUuids, this.bonusOffers.get(piglinUuid));
         addInnerKeys(playerUuids, this.piglinDiscovered.get(piglinUuid));
         addInnerKeys(playerUuids, this.history.get(piglinUuid));
         addInnerKeys(playerUuids, this.stats.get(piglinUuid));
         if (playerUuids.isEmpty()) {
            continue;
         }

         CompoundTag piglinTag = new CompoundTag();

         for(UUID playerUuid : playerUuids) {
            CompoundTag pairTag = new CompoundTag();
            writePairTrades(pairTag, pairGet(this.trades, piglinUuid, playerUuid), rewardIndex, rewardIds);
            writePairPreviousRewards(pairTag, pairGet(this.previousRewards, piglinUuid, playerUuid), rewardIndex, rewardIds);
            Integer offerCount = pairGet(this.offerCounts, piglinUuid, playerUuid);
            if (offerCount != null) {
               pairTag.putInt("C", offerCount);
            }

            BonusOfferState bonus = pairGet(this.bonusOffers, piglinUuid, playerUuid);
            if (bonus != null && !bonus.isDefault()) {
               pairTag.put("B", bonus.saveCompact(rewardIndex, rewardIds));
            }

            Set<String> discovered = pairGet(this.piglinDiscovered, piglinUuid, playerUuid);
            if (discovered != null && !discovered.isEmpty()) {
               int[] indices = new int[discovered.size()];
               int count = 0;

               for(String id : discovered) {
                  int index = internReward(rewardIndex, rewardIds, id);
                  if (index >= 0 && count < MAX_PIGLIN_DISCOVERY_REWARDS) {
                     indices[count++] = index;
                  }
               }

               if (count > 0) {
                  pairTag.putIntArray("D", count == indices.length ? indices : Arrays.copyOf(indices, count));
               }
            }

            List<String> pairHistory = pairGet(this.history, piglinUuid, playerUuid);
            if (pairHistory != null && !pairHistory.isEmpty()) {
               int[] indices = new int[pairHistory.size()];
               int count = 0;

               for(String id : pairHistory) {
                  int index = internReward(rewardIndex, rewardIds, id);
                  if (index >= 0 && count < MAX_HISTORY) {
                     indices[count++] = index;
                  }
               }

               if (count > 0) {
                  pairTag.putIntArray("H", count == indices.length ? indices : Arrays.copyOf(indices, count));
               }
            }

            BarterStats pairStats = pairGet(this.stats, piglinUuid, playerUuid);
            if (pairStats != null) {
               pairTag.putIntArray("S", pairStats.saveCompact());
            }

            if (!pairTag.isEmpty()) {
               piglinTag.put(playerUuid.toString(), pairTag);
            }
         }

         if (!piglinTag.isEmpty()) {
            pairsTag.put(piglinUuid.toString(), piglinTag);
         }
      }

      tag.put("Pairs", pairsTag);
      tag.putInt("PairFormat", 3);
      CompoundTag soldOutTag = new CompoundTag();

      for(UUID piglinUuid : this.soldOutPiglins) {
         soldOutTag.putBoolean(piglinUuid.toString(), true);
      }

      tag.put("SoldOutPiglins", soldOutTag);
      CompoundTag restockTag = new CompoundTag();

      for(Map.Entry<UUID, Long> entry : this.restockAt.entrySet()) {
         restockTag.putLong(((UUID)entry.getKey()).toString(), (Long)entry.getValue());
      }

      tag.put("RestockAt", restockTag);
      ListTag sellRollsTag = new ListTag();
      for (Map.Entry<UUID, long[]> entry : this.sellRolls.entrySet()) {
         long[] roll = entry.getValue();
         if (roll == null || roll.length != 17) {
            continue;
         }
         CompoundTag rollTag = new CompoundTag();
         rollTag.putString("P", entry.getKey().toString());
         rollTag.putLong("D", roll[0]);
         int[] costs = new int[8];
         int[] lefts = new int[8];
         for (int i = 0; i < 8; i++) {
            costs[i] = (int) roll[1 + i];
            lefts[i] = (int) roll[9 + i];
         }
         rollTag.putIntArray("C", costs);
         rollTag.putIntArray("L", lefts);
         sellRollsTag.add(rollTag);
      }
      tag.put("SellRolls", sellRollsTag);
      CompoundTag playerTrustTag = new CompoundTag();

      for(Map.Entry<UUID, PlayerTrustState> entry : this.playerTrust.entrySet()) {
         playerTrustTag.put(((UUID)entry.getKey()).toString(), ((PlayerTrustState)entry.getValue()).save());
      }

      tag.put("PlayerTrust", playerTrustTag);
      CompoundTag bastionTheftCooldownTag = new CompoundTag();
      for (Map.Entry<UUID, Long> entry : this.bastionTheftCooldownUntil.entrySet()) {
         bastionTheftCooldownTag.putLong(entry.getKey().toString(), entry.getValue());
      }
      tag.put("BastionTheftCooldownUntil", bastionTheftCooldownTag);
      CompoundTag netherGoldOreCooldownTag = new CompoundTag();
      for (Map.Entry<UUID, Long> entry : this.netherGoldOreCooldownUntil.entrySet()) {
         netherGoldOreCooldownTag.putLong(entry.getKey().toString(), entry.getValue());
      }
      tag.put("NetherGoldOreCooldownUntil", netherGoldOreCooldownTag);
      CompoundTag goldBlockCooldownTag = new CompoundTag();
      for (Map.Entry<UUID, Long> entry : this.goldBlockCooldownUntil.entrySet()) {
         goldBlockCooldownTag.putLong(entry.getKey().toString(), entry.getValue());
      }
      tag.put("GoldBlockCooldownUntil", goldBlockCooldownTag);
      tag.putBoolean("TrustMigrationComplete", this.trustMigrationComplete);
      CompoundTag piglinCurseTag = new CompoundTag();

      for(UUID playerUuid : this.piglinCursePlayers) {
         piglinCurseTag.putBoolean(playerUuid.toString(), true);
      }

      tag.put("PiglinCursePlayers", piglinCurseTag);
      CompoundTag playerFavoritesTag = new CompoundTag();

      for(Map.Entry<UUID, Set<String>> entry : this.playerFavorites.entrySet()) {
         int[] indices = new int[entry.getValue().size()];
         int count = 0;

         for(String id : entry.getValue()) {
            int index = internReward(rewardIndex, rewardIds, id);
            if (index >= 0) {
               indices[count++] = index;
            }
         }

         playerFavoritesTag.putIntArray(((UUID)entry.getKey()).toString(),
                 count == indices.length ? indices : Arrays.copyOf(indices, count));
      }

      tag.put("PlayerFavorites", playerFavoritesTag);
      CompoundTag playerDiscoveredTag = new CompoundTag();

      for(Map.Entry<UUID, Set<String>> entry : this.playerDiscovered.entrySet()) {
         int[] indices = new int[entry.getValue().size()];
         int count = 0;

         for(String id : entry.getValue()) {
            int index = internReward(rewardIndex, rewardIds, id);
            if (index >= 0) {
               indices[count++] = index;
            }
         }

         playerDiscoveredTag.putIntArray(((UUID)entry.getKey()).toString(),
                 count == indices.length ? indices : Arrays.copyOf(indices, count));
      }

      tag.put("PlayerDiscovered", playerDiscoveredTag);
      ListTag rewardDict = new ListTag();

      for(String id : rewardIds) {
         rewardDict.add(StringTag.valueOf(id));
      }

      tag.put("RewardIds", rewardDict);
      return tag;
   }

   public static PiglinTradeData load(CompoundTag tag) {
      PiglinTradeData data = new PiglinTradeData();
      List<String> rewardDict = new ArrayList();
      ListTag rewardIdsTag = listOrNull(tag, "RewardIds");
      if (rewardIdsTag != null) {
         rewardDict = new ArrayList(rewardIdsTag.size());

         for(int i = 0; i < rewardIdsTag.size(); ++i) {
            rewardDict.add(rewardIdsTag.getStringOr(i, ""));
         }
      }

      CompoundTag pairsTag = compoundOrNull(tag, "Pairs");
      if (pairsTag != null) {
         loadPairsV2(pairsTag, rewardDict, tag.getIntOr("PairFormat", 2), data);
      } else if (!tag.contains("Pairs")) {
         loadPairsLegacySections(tag, data);
      }

      CompoundTag soldOutTag = compoundOrNull(tag, "SoldOutPiglins");
      if (soldOutTag != null) {
         for(String key : soldOutTag.keySet()) {
            if (soldOutTag.getBooleanOr(key, false)) {
               try {
                  data.soldOutPiglins.add(UUID.fromString(key));
               } catch (IllegalArgumentException ignored) {
               }
            }
         }
      }

      CompoundTag restockTag = compoundOrNull(tag, "RestockAt");
      if (restockTag != null) {
         for(String key : restockTag.keySet()) {
            try {
               data.restockAt.put(UUID.fromString(key), restockTag.getLongOr(key, 0L));
               if (!tag.contains("SoldOutPiglins") && restockTag.getLongOr(key, 0L) > 0L) {
                  data.soldOutPiglins.add(UUID.fromString(key));
               }
            } catch (IllegalArgumentException var15) {
            }
         }
      }

      ListTag storedSellRolls = listOrNull(tag, "SellRolls");
      if (storedSellRolls != null) {
         for (int i = 0; i < storedSellRolls.size(); ++i) {
            if (!(storedSellRolls.get(i) instanceof CompoundTag rollTag)) {
               continue;
            }
            try {
               UUID piglinUuid = UUID.fromString(rollTag.getStringOr("P", ""));
               long deadline = rollTag.getLongOr("D", 0L);
               int[] costs = intArrayOrNull(rollTag, "C");
               int[] lefts = intArrayOrNull(rollTag, "L");
               if (deadline > 0L && costs.length >= 8 && lefts.length >= 8) {
                  data.putSellRoll(piglinUuid, deadline, costs, lefts);
               }
            } catch (IllegalArgumentException ignored) {
            }
         }
      }

      CompoundTag storedTrust = compoundOrNull(tag, "PlayerTrust");
      if (storedTrust != null) {
         for(String key : storedTrust.keySet()) {
            try {
               UUID playerUuid = UUID.fromString(key);
               CompoundTag trustTag = compoundOrNull(storedTrust, key);
               data.playerTrust.put(playerUuid, PiglinTradeData.PlayerTrustState.load(trustTag != null ? trustTag : EMPTY_COMPOUND_TAG));
            } catch (IllegalArgumentException var13) {
            }
         }
      }

      CompoundTag storedBastionTheftCooldowns = compoundOrNull(tag, "BastionTheftCooldownUntil");
      if (storedBastionTheftCooldowns != null) {
         for (String key : storedBastionTheftCooldowns.keySet()) {
            try {
               UUID playerUuid = UUID.fromString(key);
               long cooldownUntil = storedBastionTheftCooldowns.getLongOr(key, 0L);
               if (cooldownUntil > 0L) {
                  data.bastionTheftCooldownUntil.put(playerUuid, cooldownUntil);
               }
            } catch (IllegalArgumentException ignored) {
            }
         }
      }

      CompoundTag storedNetherGoldOreCooldowns = compoundOrNull(tag, "NetherGoldOreCooldownUntil");
      if (storedNetherGoldOreCooldowns != null) {
         for (String key : storedNetherGoldOreCooldowns.keySet()) {
            try {
               UUID playerUuid = UUID.fromString(key);
               long cooldownUntil = storedNetherGoldOreCooldowns.getLongOr(key, 0L);
               if (cooldownUntil > 0L) {
                  data.netherGoldOreCooldownUntil.put(playerUuid, cooldownUntil);
               }
            } catch (IllegalArgumentException ignored) {
            }
         }
      }

      CompoundTag storedGoldBlockCooldowns = compoundOrNull(tag, "GoldBlockCooldownUntil");
      if (storedGoldBlockCooldowns != null) {
         for (String key : storedGoldBlockCooldowns.keySet()) {
            try {
               UUID playerUuid = UUID.fromString(key);
               long cooldownUntil = storedGoldBlockCooldowns.getLongOr(key, 0L);
               if (cooldownUntil > 0L) {
                  data.goldBlockCooldownUntil.put(playerUuid, cooldownUntil);
               }
            } catch (IllegalArgumentException ignored) {
            }
         }
      }

      data.trustMigrationComplete = tag.getBooleanOr("TrustMigrationComplete", false);
      CompoundTag piglinCurseTag = compoundOrNull(tag, "PiglinCursePlayers");
      if (piglinCurseTag != null) {
         for(String key : piglinCurseTag.keySet()) {
            if (piglinCurseTag.getBooleanOr(key, false)) {
               try {
                  data.piglinCursePlayers.add(UUID.fromString(key));
               } catch (IllegalArgumentException var12) {
               }
            }
         }
      }

      CompoundTag storedDisc = compoundOrNull(tag, "PlayerDiscovered");
      if (storedDisc != null) {
         for(String key : storedDisc.keySet()) {
            try {
               UUID playerUuid = UUID.fromString(key);
               Set<String> set = readRewardIdTag(storedDisc.get(key), rewardDict);

               if (!set.isEmpty()) {
                  data.playerDiscovered.put(playerUuid, set);
               }
            } catch (IllegalArgumentException var17) {
            }
         }
      }

      CompoundTag storedFavs = compoundOrNull(tag, "PlayerFavorites");
      if (storedFavs != null) {
         for(String key : storedFavs.keySet()) {
            try {
               UUID playerUuid = UUID.fromString(key);
               Set<String> set = readRewardIdTag(storedFavs.get(key), rewardDict);

               if (!set.isEmpty()) {
                  data.playerFavorites.put(playerUuid, set);
               }
            } catch (IllegalArgumentException var16) {
            }
         }
      }

      for(String legacyKey : new String[]{"Trust", "Reputation"}) {
         CompoundTag oldValues = compoundOrNull(tag, legacyKey);
         if (oldValues != null) {
            for(String pairKey : oldValues.keySet()) {
               UUID playerUuid = playerUuidFromLegacyPair(pairKey);
               if (playerUuid != null) {
                  int oldTrust = Math.max(0, Math.min(100, oldValues.getIntOr(pairKey, 0)));
                  PlayerTrustState existing = (PlayerTrustState)data.playerTrust.get(playerUuid);
                  if (existing == null || existing.trustQuarterUnits < oldTrust * 4) {
                     data.playerTrust.put(playerUuid, new PlayerTrustState(oldTrust * 4));
                  }
               }
            }
         }
      }

      return data;
   }

   private static void loadPairsV2(CompoundTag pairsTag, List<String> rewardDict, int pairFormat, PiglinTradeData data) {

      int tradeStride = pairFormat >= 3 ? 7 : 5;
      for(String piglinKey : pairsTag.keySet()) {
         UUID piglinUuid;
         try {
            piglinUuid = UUID.fromString(piglinKey);
         } catch (IllegalArgumentException var14) {
            continue;
         }

         CompoundTag piglinTag = compoundOrNull(pairsTag, piglinKey);
         if (piglinTag == null) {
            continue;
         }

         int expectedPlayers = piglinTag.keySet().size();
         for(String playerKey : piglinTag.keySet()) {
            UUID playerUuid;
            try {
               playerUuid = UUID.fromString(playerKey);
            } catch (IllegalArgumentException var13) {
               continue;
            }

            CompoundTag pairTag = compoundOrNull(piglinTag, playerKey);
            if (pairTag == null) {
               continue;
            }
            int[] packedTrades = intArrayOrNull(pairTag, "T");
            if (packedTrades != null) {
               TradeData[] offers = new TradeData[7];

               for(int i = 0, offerIndex = 0; i + tradeStride - 1 < packedTrades.length && offerIndex < 7; i += tradeStride, ++offerIndex) {
                  int flag = packedTrades[i];
                  if (flag == -2) {
                     continue;
                  }

                  int raisedPrice = tradeStride > 5 ? Math.max(0, packedTrades[i + 5]) : 0;
                  int spamCount = tradeStride > 5 ? Math.max(0, packedTrades[i + 6]) : 0;
                  offers[offerIndex] = loadTradeCompact(flag, packedTrades[i + 1], packedTrades[i + 2], packedTrades[i + 3], packedTrades[i + 4], raisedPrice, spamCount, rewardDict);
               }

               pairInnerForLoadStatic(data.trades, piglinUuid, expectedPlayers).put(playerUuid, offers);
            }

            int[] previousIndices = intArrayOrNull(pairTag, "P");
            if (previousIndices != null) {
               String[] ids = new String[7];
               int count = Math.min(7, previousIndices.length);

               for(int i = 0; i < count; ++i) {
                  int index = previousIndices[i];
                  if (index >= 0 && index < rewardDict.size()) {
                     ids[i] = rewardDict.get(index);
                  }
               }

               pairInnerForLoadStatic(data.previousRewards, piglinUuid, expectedPlayers).put(playerUuid, ids);
            }

            if (pairTag.contains("C")) {
               pairInnerForLoadStatic(data.offerCounts, piglinUuid, expectedPlayers).put(playerUuid, pairTag.getIntOr("C", 0));
            }

            if (pairTag.contains("B")) {
               pairInnerForLoadStatic(data.bonusOffers, piglinUuid, expectedPlayers)
                       .put(playerUuid, BonusOfferState.loadCompact(compoundOrEmpty(pairTag, "B"), rewardDict));
            }

            int[] discoveredIndices = intArrayOrNull(pairTag, "D");
            if (discoveredIndices != null) {
               Set<String> set = new HashSet(Math.min(MAX_PIGLIN_DISCOVERY_REWARDS, discoveredIndices.length));

               for(int index : discoveredIndices) {
                  if (set.size() >= MAX_PIGLIN_DISCOVERY_REWARDS) {
                     break;
                  }
                  if (index >= 0 && index < rewardDict.size()) {
                     set.add(rewardDict.get(index));
                  }
               }

               if (!set.isEmpty()) {
                  pairInnerForLoadStatic(data.piglinDiscovered, piglinUuid, expectedPlayers).put(playerUuid, set);
               }
            }

            int[] historyIndices = intArrayOrNull(pairTag, "H");
            if (historyIndices != null) {
               List<String> ids = new ArrayList(Math.min(MAX_HISTORY, historyIndices.length));

               for(int index : historyIndices) {
                  ids.add(index >= 0 && index < rewardDict.size() ? rewardDict.get(index) : "");
                  if (ids.size() >= 20) {
                     break;
                  }
               }

               pairInnerForLoadStatic(data.history, piglinUuid, expectedPlayers).put(playerUuid, ids);
            }

            int[] statsPacked = intArrayOrNull(pairTag, "S");
            if (statsPacked != null) {
               pairInnerForLoadStatic(data.stats, piglinUuid, expectedPlayers)
                       .put(playerUuid, BarterStats.loadCompact(statsPacked));
            }
         }
      }
   }

   private static void loadPairsLegacySections(CompoundTag tag, PiglinTradeData data) {
      CompoundTag tradesTag = compoundOrNull(tag, "Trades");
      if (tradesTag != null) {
         for(String key : tradesTag.keySet()) {
            CompoundTag offerTag = compoundOrEmpty(tradesTag, key);
            TradeData[] list = new TradeData[7];

            for(int i = 0; i < 7; ++i) {
               String offerKey = "Offer" + i;
               if (offerTag.contains(offerKey)) {
                  list[i] = PiglinTradeData.TradeData.load(compoundOrEmpty(offerTag, offerKey));
               }
            }

            legacyPairPut(data.trades, key, list);
         }
      }

      CompoundTag previousTag = compoundOrNull(tag, "PreviousRewards");
      if (previousTag != null) {
         for(String key : previousTag.keySet()) {
            ListTag list = listOrEmpty(previousTag, key);
            String[] ids = new String[7];
            int count = Math.min(7, list.size());

            for(int i = 0; i < count; ++i) {
               ids[i] = list.getStringOr(i, "");
            }

            legacyPairPut(data.previousRewards, key, ids);
         }
      }

      CompoundTag countsTag = compoundOrNull(tag, "OfferCounts");
      if (countsTag != null) {
         for(String key : countsTag.keySet()) {
            legacyPairPut(data.offerCounts, key, countsTag.getIntOr(key, 0));
         }
      }

      CompoundTag offersTag = compoundOrNull(tag, "BonusOffers");
      if (offersTag != null) {
         for(String key : offersTag.keySet()) {
            legacyPairPut(data.bonusOffers, key, PiglinTradeData.BonusOfferState.load(compoundOrEmpty(offersTag, key)));
         }
      }

      CompoundTag storedDisc = compoundOrNull(tag, "PiglinDiscovered");
      if (storedDisc != null) {
         for(String key : storedDisc.keySet()) {
            ListTag list = listOrEmpty(storedDisc, key);
            Set<String> set = new HashSet(Math.min(MAX_PIGLIN_DISCOVERY_REWARDS, list.size()));

            for(int i = 0; i < list.size() && set.size() < MAX_PIGLIN_DISCOVERY_REWARDS; ++i) {
               String id = list.getStringOr(i, "");
               if (!id.isEmpty()) {
                  set.add(id);
               }
            }

            if (!set.isEmpty()) {
               legacyPairPut(data.piglinDiscovered, key, set);
            }
         }
      }

      CompoundTag historyTag = compoundOrNull(tag, "History");
      if (historyTag != null) {
         for(String key : historyTag.keySet()) {
            ListTag list = listOrEmpty(historyTag, key);
            List<String> ids = new ArrayList(Math.min(MAX_HISTORY, list.size()));

            for(int i = 0; i < list.size(); ++i) {
               ids.add(list.getStringOr(i, ""));
               if (ids.size() >= 20) {
                  break;
               }
            }

            legacyPairPut(data.history, key, ids);
         }
      }

      CompoundTag statsTag = compoundOrNull(tag, "Statistics");
      if (statsTag != null) {
         for(String key : statsTag.keySet()) {
            legacyPairPut(data.stats, key, BarterStats.load(compoundOrEmpty(statsTag, key)));
         }
      }
   }

   private static <V> void legacyPairPut(Map<UUID, Map<UUID, V>> map, String key, V value) {
      int start = -1;
      for(int s = key.length() - 36; s > 0; --s) {
         if (key.charAt(s - 1) == '_') {
            start = s;
            break;
         }
      }
      if (start < 0) {
         return;
      }
      UUID piglinUuid = uuidFromRange(key, 0, start - 1);
      UUID playerUuid = uuidFromRange(key, start, start + 36);
      if (piglinUuid == null || playerUuid == null) {
         return;
      }
      map.computeIfAbsent(piglinUuid, ignored -> new Object2ObjectOpenHashMap<>()).put(playerUuid, value);
   }

   private static UUID uuidFromRange(String key, int start, int end) {
      if (end - start != 36) {
         return null;
      }
      long msb = 0L;
      long lsb = 0L;
      int nibbles = 0;
      for(int i = start; i < end; ++i) {
         char c = key.charAt(i);
         int pos = i - start;
         if (pos == 8 || pos == 13 || pos == 18 || pos == 23) {
            if (c != '-') {
               return null;
            }
            continue;
         }
         int digit;
         if (c >= '0' && c <= '9') {
            digit = c - 48;
         } else if (c >= 'a' && c <= 'f') {
            digit = c - 87;
         } else if (c >= 'A' && c <= 'F') {
            digit = c - 55;
         } else {
            return null;
         }
         if (nibbles < 16) {
            msb = msb << 4 | (long)digit;
         } else {
            lsb = lsb << 4 | (long)digit;
         }
         ++nibbles;
      }
      return new UUID(msb, lsb);
   }

   private static int[] intArrayOrNull(CompoundTag tag, String key) {
      Tag value = tag.get(key);
      return value instanceof IntArrayTag ? ((IntArrayTag)value).getAsIntArray() : null;
   }

   private static CompoundTag compoundOrNull(CompoundTag tag, String key) {
      Tag value = tag.get(key);
      return value instanceof CompoundTag ? (CompoundTag)value : null;
   }

   private static CompoundTag compoundOrEmpty(CompoundTag tag, String key) {
      CompoundTag value = compoundOrNull(tag, key);
      return value != null ? value : EMPTY_COMPOUND_TAG;
   }

   private static ListTag listOrNull(CompoundTag tag, String key) {
      Tag value = tag.get(key);
      return value instanceof ListTag ? (ListTag)value : null;
   }

   private static ListTag listOrEmpty(CompoundTag tag, String key) {
      ListTag value = listOrNull(tag, key);
      return value != null ? value : EMPTY_LIST_TAG;
   }

   private static <V> Map<UUID, V> pairInnerForWriteStatic(Map<UUID, Map<UUID, V>> outer, UUID piglinUuid) {
      return outer.computeIfAbsent(piglinUuid, ignored -> new Object2ObjectOpenHashMap<>());
   }

   private static <V> Map<UUID, V> pairInnerForLoadStatic(Map<UUID, Map<UUID, V>> outer, UUID piglinUuid, int expectedSize) {
      Map<UUID, V> inner = outer.get(piglinUuid);
      if (inner == null) {
         inner = new Object2ObjectOpenHashMap<>(Math.max(1, expectedSize));
         outer.put(piglinUuid, inner);
      }
      return inner;
   }

   private static int internReward(Object2IntOpenHashMap<String> index, List<String> ids, String id) {
      if (id == null || id.isEmpty()) {
         return -1;
      }
      int existing = index.getOrDefault(id, -1);
      if (existing >= 0) {
         return existing;
      }
      int position = ids.size();
      ids.add(id);
      index.put(id, position);
      return position;
   }

   private static void addInnerKeys(Set<UUID> out, Map<UUID, ?> inner) {
      if (inner != null) {
         out.addAll(inner.keySet());
      }
   }

   private static void writePairTrades(CompoundTag pairTag, TradeData[] offers, Object2IntOpenHashMap<String> rewardIndex, List<String> rewardIds) {
      if (offers == null) {
         return;
      }
      boolean any = false;

      for(TradeData offer : offers) {
         if (offer != null) {
            any = true;
            break;
         }
      }

      if (!any) {
         return;
      }

      int[] packed = new int[49];
      Arrays.fill(packed, -2);

      for(int i = 0; i < 7; ++i) {
         TradeData offer = offers[i];
         if (offer != null) {
            int base = i * 7;
            packed[base] = internReward(rewardIndex, rewardIds, offer.getRewardId());
            packed[base + 1] = offer.getPrice();
            packed[base + 2] = offer.getAmount();
            packed[base + 3] = offer.getPurchaseLimit();
            packed[base + 4] = offer.getPurchases();
            packed[base + 5] = offer.getRaisedPrice();
            packed[base + 6] = offer.getSpamCount();
         }
      }

      pairTag.putIntArray("T", packed);
   }

   private static void writePairPreviousRewards(CompoundTag pairTag, String[] previous, Object2IntOpenHashMap<String> rewardIndex, List<String> rewardIds) {
      if (previous == null) {
         return;
      }
      int[] indices = new int[previous.length];
      int count = 0;

      for(String id : previous) {
         int index = internReward(rewardIndex, rewardIds, id);
         if (index >= 0) {
            indices[count++] = index;
         }
      }

      if (count > 0) {
         pairTag.putIntArray("P", count == indices.length ? indices : Arrays.copyOf(indices, count));
      }
   }

   private static TradeData loadTradeCompact(int flag, int price, int amount, int purchaseLimit, int purchases, int raisedPrice, int spamCount, List<String> rewardDict) {
      TradeData data = new TradeData();
      data.rewardId = flag >= 0 && flag < rewardDict.size() ? rewardDict.get(flag) : "";
      data.price = Math.max(0, price);
      if (data.price <= 0 && !data.rewardId.isEmpty()) {
         PiglinTradeReward reward = BarterRewardTable.getInstance().getById(data.rewardId);
         if (reward != null) {
            data.price = Math.max(1, reward.getMinPrice());
         }
      }

      data.amount = Math.max(0, amount);
      data.purchaseLimit = Math.max(0, purchaseLimit);
      data.purchases = Math.max(0, purchases);
      data.raisedPrice = Math.max(0, raisedPrice);
      data.spamCount = Math.max(0, spamCount);
      return data;
   }

   private static Set<String> readRewardIdTag(net.minecraft.nbt.Tag tag, List<String> rewardDict) {
      Set<String> set = new HashSet();
      if (tag instanceof IntArrayTag) {
         for(int index : ((IntArrayTag)tag).getAsIntArray()) {
            if (index >= 0 && index < rewardDict.size()) {
               set.add(rewardDict.get(index));
            }
         }
         return set;
      }
      if (tag instanceof ListTag) {
         ListTag list = (ListTag)tag;
         boolean indexed = !list.isEmpty() && list.get(0) instanceof net.minecraft.nbt.IntTag;

         for(int i = 0; i < list.size(); ++i) {
            String id;
            if (indexed) {
               int index = list.getIntOr(i, -1);
               id = index >= 0 && index < rewardDict.size() ? rewardDict.get(index) : "";
            } else {
               id = list.getStringOr(i, "");
            }
            if (!id.isEmpty()) {
               set.add(id);
            }
         }
      }
      return set;
   }

   public TradeData[] getTrades(UUID piglinUuid, UUID playerUuid) {
      TradeData[] existing = pairGet(this.trades, piglinUuid, playerUuid);
      return existing != null ? existing : new TradeData[7];
   }

   private TradeData[] getOrCreateTrades(UUID piglinUuid, UUID playerUuid) {
      return pairInnerForWrite(this.trades, piglinUuid)
              .computeIfAbsent(playerUuid, ignored -> new TradeData[7]);
   }

   public TradeData getTrade(UUID piglinUuid, UUID playerUuid, int index) {
      if (index < 0 || index >= 7) {
         return null;
      }
      TradeData[] trades = pairGet(this.trades, piglinUuid, playerUuid);
      return trades == null ? null : trades[index];
   }

   public void setTrade(UUID piglinUuid, UUID playerUuid, int index, TradeData trade) {
      if (index >= 0 && index < 7) {
         TradeData[] list = this.getOrCreateTrades(piglinUuid, playerUuid);
         boolean tradeChanged = trade != null && trade.consumeDirty();
         if (list[index] != trade || tradeChanged) {
            list[index] = trade;
            this.setDirty();
         }
      }
   }

   public boolean advanceRestock(UUID piglinUuid, long gameTime) {
      if (piglinUuid == null) {
         return false;
      }
      Long readyAt = (Long)this.restockAt.get(piglinUuid);
      if (readyAt == null || readyAt < 0L) {
         this.restockAt.put(piglinUuid, gameTime + 6000L);
         this.setDirty();
         return false;
      }
      if (gameTime < readyAt) {
         return false;
      }
      this.restockAt.put(piglinUuid, gameTime + 6000L);
      this.resetPiglinPairs(piglinUuid);
      this.soldOutPiglins.remove(piglinUuid);
      this.setDirty();
      return true;
   }

   private void resetPiglinPairs(UUID piglinUuid) {
      Map<UUID, TradeData[]> piglinTrades = pairInner(this.trades, piglinUuid);
      if (piglinTrades == null) {
         return;
      }
      Map<UUID, Integer> piglinOfferCounts = pairInner(this.offerCounts, piglinUuid);
      Map<UUID, BonusOfferState> piglinBonusOffers = pairInner(this.bonusOffers, piglinUuid);
      for(Map.Entry<UUID, TradeData[]> entry : piglinTrades.entrySet()) {
         UUID playerUuid = entry.getKey();
         this.capturePreviousRewards(piglinUuid, playerUuid, entry.getValue());
         Arrays.fill(entry.getValue(), (Object)null);
         if (piglinOfferCounts != null) {
            piglinOfferCounts.remove(playerUuid);
         }
         if (piglinBonusOffers != null) {
            piglinBonusOffers.remove(playerUuid);
         }
      }
   }

   public boolean isOutOfStock(UUID piglinUuid) {
      return this.soldOutPiglins.contains(piglinUuid);
   }

   public void markSoldOut(UUID piglinUuid, long gameTime) {
      if (piglinUuid == null) {
         return;
      }
      Long readyAt = (Long)this.restockAt.get(piglinUuid);
      if (readyAt == null || readyAt < 0L) {
         this.restockAt.put(piglinUuid, gameTime + 6000L);
      }
      if (this.soldOutPiglins.add(piglinUuid)) {
         this.setDirty();
      }
   }

   public boolean hasRestockTimer(UUID piglinUuid) {
      return this.restockAt.containsKey(piglinUuid);
   }

   public int getRestockSecondsRemaining(UUID piglinUuid, long gameTime) {
      Long readyAt = (Long)this.restockAt.get(piglinUuid);
      if (readyAt == null || readyAt < 0L) {
         return 300;
      }
      return (int)Math.max(0L, (readyAt - gameTime + 19L) / 20L);
   }

   public long getRestockDeadline(UUID piglinUuid) {
      return this.restockAt.getOrDefault(piglinUuid, 0L);
   }

   public long[] getSellRoll(UUID piglinUuid, long restockDeadline) {
      long[] roll = this.sellRolls.get(piglinUuid);
      return roll != null && roll.length == 17 && roll[0] == restockDeadline ? roll : null;
   }

   public void putSellRoll(UUID piglinUuid, long restockDeadline, int[] costs, int[] lefts) {
      long[] roll = new long[17];
      roll[0] = restockDeadline;
      for (int i = 0; i < costs.length && i < 8; i++) {
         roll[1 + i] = costs[i];
         roll[9 + i] = lefts[i];
      }
      this.sellRolls.put(piglinUuid, roll);
      this.setDirty();
   }

   public boolean isRestockCurrent(UUID piglinUuid, long openedRestockAt, long gameTime) {
      long deadline = this.getRestockDeadline(piglinUuid);
      return deadline > 0L && deadline == openedRestockAt && gameTime < deadline;
   }

   private void capturePreviousRewards(UUID piglinUuid, UUID playerUuid, TradeData[] pairTrades) {
      String[] previous = new String[7];
      boolean found = false;

      for(int i = 0; i < 7; ++i) {
         TradeData trade = pairTrades[i];
         if (trade != null && trade.getRewardId() != null && !trade.getRewardId().isEmpty()) {
            previous[i] = trade.getRewardId();
            found = true;
         }
      }

      if (found) {
         pairInnerForWrite(this.previousRewards, piglinUuid).put(playerUuid, previous);
      } else {
         Map<UUID, String[]> piglinPrevious = pairInner(this.previousRewards, piglinUuid);
         if (piglinPrevious != null) {
            piglinPrevious.remove(playerUuid);
         }
      }
   }

   public List<String> getPreviousRewardIds(UUID piglinUuid, UUID playerUuid) {
      String[] previous = pairGet(this.previousRewards, piglinUuid, playerUuid);
      if (previous == null) {
         return List.of();
      }
      java.util.ArrayList<String> ids = new java.util.ArrayList<>(7);

      for(String id : previous) {
         if (id != null && !id.isEmpty()) {
            ids.add(id);
         }
      }

      return List.copyOf(ids);
   }

   public void forgetPiglin(UUID piglinUuid) {
      if (piglinUuid == null) {
         return;
      }
      boolean changed = this.restockAt.remove(piglinUuid) != null;
      changed |= this.soldOutPiglins.remove(piglinUuid);
      changed |= this.previousRewards.remove(piglinUuid) != null;
      changed |= this.trades.remove(piglinUuid) != null;
      changed |= this.offerCounts.remove(piglinUuid) != null;
      changed |= this.bonusOffers.remove(piglinUuid) != null;
      changed |= this.piglinDiscovered.remove(piglinUuid) != null;
      changed |= this.history.remove(piglinUuid) != null;
      changed |= this.stats.remove(piglinUuid) != null;
      if (changed) {
         this.setDirty();
      }
   }

   public int getOfferCount(UUID piglinUuid, UUID playerUuid) {
      Integer stored = pairGet(this.offerCounts, piglinUuid, playerUuid);
      return Math.abs(stored == null ? 0 : stored);
   }

   public boolean isOfferCountPending(UUID piglinUuid, UUID playerUuid) {
      Integer stored = pairGet(this.offerCounts, piglinUuid, playerUuid);
      return stored != null && stored < 0;
   }

   public void markOfferCountRevealed(UUID piglinUuid, UUID playerUuid) {
      Map<UUID, Integer> piglinCounts = pairInner(this.offerCounts, piglinUuid);
      Integer stored = piglinCounts == null ? null : piglinCounts.get(playerUuid);
      if (stored != null && stored < 0) {
         piglinCounts.put(playerUuid, -stored);
         this.setDirty();
      }

   }

   public void setOfferCount(UUID piglinUuid, UUID playerUuid, int count) {
      Map<UUID, Integer> piglinCounts = pairInnerForWrite(this.offerCounts, piglinUuid);
      Integer existing = piglinCounts.get(playerUuid);
      if (existing == null || existing != count) {
         piglinCounts.put(playerUuid, count);
         this.setDirty();
      }
   }

   public boolean hasGeneratedBonusOffers(UUID piglinUuid, UUID playerUuid) {
      BonusOfferState state = this.getBonusOfferState(piglinUuid, playerUuid);
      return state.generated;
   }

   public int getBonusOfferCount(UUID piglinUuid, UUID playerUuid) {
      return this.getBonusOfferState(piglinUuid, playerUuid).count;
   }

   public List<String> getBonusOfferIds(UUID piglinUuid, UUID playerUuid) {
      return List.copyOf(this.getBonusOfferState(piglinUuid, playerUuid).rewardIds);
   }

   public boolean hasGeneratedDiscountRoll(UUID piglinUuid, UUID playerUuid) {
      return this.getBonusOfferState(piglinUuid, playerUuid).discountGenerated;
   }

   public double getDiscountRoll(UUID piglinUuid, UUID playerUuid) {
      return this.getBonusOfferState(piglinUuid, playerUuid).discountRoll;
   }

   public void setDiscountRoll(UUID piglinUuid, UUID playerUuid, double roll) {
      BonusOfferState state = this.getOrCreateBonusOfferState(piglinUuid, playerUuid);
      if (!state.discountGenerated) {
         state.discountRoll = Double.isFinite(roll) ? Math.max((double)0.0F, Math.min(Math.nextDown((double)1.0F), roll)) : (double)1.0F;
         state.discountGenerated = true;
         this.setDirty();
      }
   }

   public void setBonusOffers(UUID piglinUuid, UUID playerUuid, int count, List<String> rewardIds) {
      BonusOfferState state = this.getOrCreateBonusOfferState(piglinUuid, playerUuid);
      if (!state.generated) {
         state.count = Math.max(0, Math.min(2, count));
         state.rewardIds.clear();
         if (rewardIds != null) {
            state.rewardIds.addAll(rewardIds.subList(0, Math.min(2, rewardIds.size())));
         }

         state.generated = true;
         this.setDirty();
      }
   }

   public void clearBonusOffers(UUID piglinUuid, UUID playerUuid) {
      BonusOfferState state = pairGet(this.bonusOffers, piglinUuid, playerUuid);
      if (state == null) {
         return;
      }
      if (state.count != 0 || !state.rewardIds.isEmpty() || state.generated) {
         state.count = 0;
         state.rewardIds.clear();
         state.generated = false;
         this.setDirty();
      }

   }

   private BonusOfferState getBonusOfferState(UUID piglinUuid, UUID playerUuid) {
      BonusOfferState state = pairGet(this.bonusOffers, piglinUuid, playerUuid);
      return state == null ? EMPTY_BONUS_OFFER : state;
   }

   private BonusOfferState getOrCreateBonusOfferState(UUID piglinUuid, UUID playerUuid) {
      Map<UUID, BonusOfferState> piglinBonus = pairInnerForWrite(this.bonusOffers, piglinUuid);
      BonusOfferState state = piglinBonus.get(playerUuid);
      if (state == null) {
         state = new BonusOfferState();
         piglinBonus.put(playerUuid, state);
         this.setDirty();
      }
      return state;
   }

   public int getPlayerTrustHalfUnits(UUID playerUuid) {
      PlayerTrustState state = this.getPlayerTrustStateReadOnly(playerUuid);
      return clampTrustHalfUnits(state.trustQuarterUnits / 2);
   }

   public int getPlayerTrustQuarterUnits(UUID playerUuid) {
      return clampTrustQuarterUnits(this.getPlayerTrustStateReadOnly(playerUuid).trustQuarterUnits);
   }

   public boolean setPlayerTrustHalfUnits(UUID playerUuid, int value) {
      return this.setPlayerTrustQuarterUnits(playerUuid, value * 2);
   }

   public boolean setPlayerTrustQuarterUnits(UUID playerUuid, int value) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      int clamped = clampTrustQuarterUnits(value);
      if (state.trustQuarterUnits == clamped) {
         return false;
      } else {
         int previous = state.trustQuarterUnits;
         state.trustQuarterUnits = clamped;
         if (clamped < 80 && previous >= 80) {
            state.overworldTickRemainder = 0;
            state.lastOverworldTick = -1L;
         }

         this.setDirty();
         return true;
      }
   }

   public boolean hasPiglinCurse(UUID playerUuid) {
      return this.piglinCursePlayers.contains(playerUuid);
   }

   public boolean tryStartBastionTheftCooldown(UUID playerUuid, long gameTime) {
      return tryStartPlayerCooldown(
              this.bastionTheftCooldownUntil,
              playerUuid,
              gameTime,
              PiglinTrust.BASTION_THEFT_COOLDOWN_TICKS
      );
   }

   public boolean tryStartNetherGoldOreCooldown(UUID playerUuid, long gameTime) {
      return tryStartPlayerCooldown(
              this.netherGoldOreCooldownUntil,
              playerUuid,
              gameTime,
              PiglinTrust.NETHER_GOLD_ORE_COOLDOWN_TICKS
      );
   }

   public boolean tryStartGoldBlockCooldown(UUID playerUuid, long gameTime) {
      return tryStartPlayerCooldown(
              this.goldBlockCooldownUntil,
              playerUuid,
              gameTime,
              PiglinTrust.GOLD_BLOCK_COOLDOWN_TICKS
      );
   }

   private boolean tryStartPlayerCooldown(
           Map<UUID, Long> cooldowns,
           UUID playerUuid,
           long gameTime,
           int cooldownTicks
   ) {
      if (playerUuid == null) {
         return false;
      }
      long now = Math.max(0L, gameTime);
      Long cooldownUntil = cooldowns.get(playerUuid);
      if (cooldownUntil != null && cooldownUntil > now) {
         return false;
      }
      cooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
      cooldowns.put(
              playerUuid,
              now + cooldownTicks
      );
      this.setDirty();
      return true;
   }

   public boolean markPiglinCurse(UUID playerUuid) {
      boolean added = this.piglinCursePlayers.add(playerUuid);
      if (added) {
         this.setDirty();
      }

      return added;
   }

   public boolean clearPiglinCurse(UUID playerUuid) {
      boolean removed = this.piglinCursePlayers.remove(playerUuid);
      if (removed) {
         this.setDirty();
      }

      return removed;
   }

   public boolean adjustPlayerTrustHalfUnits(UUID playerUuid, int delta) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      return this.setPlayerTrustQuarterUnits(playerUuid, state.trustQuarterUnits + delta * 2);
   }

   public boolean adjustPlayerTrustQuarterUnits(UUID playerUuid, int delta) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      return this.setPlayerTrustQuarterUnits(playerUuid, state.trustQuarterUnits + delta);
   }

   public boolean completeGoldSaveCycle(UUID playerUuid) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      if (state.trustQuarterUnits < PiglinTrust.GOLD_SAVE_THRESHOLD_QUARTER_UNITS) {
         return false;
      } else {
         state.trustQuarterUnits = 80;
         state.overworldTickRemainder = 0;
         state.lastOverworldTick = -1L;
         this.setDirty();
         return true;
      }
   }

   public int recoverPlayerTrust(UUID playerUuid, long gameTime, boolean inOverworld) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      if (!inOverworld) {
         if (state.lastOverworldTick != -1L) {
            state.lastOverworldTick = -1L;
            this.setDirty();
         }

         return 0;
      } else if (state.lastOverworldTick < 0L) {
         state.lastOverworldTick = Math.max(0L, gameTime);
         this.setDirty();
         return 0;
      } else if (gameTime < state.lastOverworldTick) {
         state.lastOverworldTick = Math.max(0L, gameTime);
         this.setDirty();
         return 0;
      } else {
         long elapsed = gameTime - state.lastOverworldTick + (long)state.overworldTickRemainder;
         long intervals = elapsed / 1200L;
         if (intervals <= 0L) {
            return 0;
         } else {
            int previous = state.trustQuarterUnits;
            state.lastOverworldTick += intervals * 1200L;
            if (previous >= 80) {
               state.overworldTickRemainder = 0;
            } else {
               state.overworldTickRemainder = (int)(elapsed % 1200L);
               state.trustQuarterUnits = (int)Math.min(80L, (long)previous + intervals * 4L);
               if (state.trustQuarterUnits >= 80) {
                  state.overworldTickRemainder = 0;
               }
            }

            this.setDirty();
            return (state.trustQuarterUnits - previous) / 2;
         }
      }
   }

   public int finishPlayerOverworldSegment(UUID playerUuid, long gameTime, boolean wasInOverworld) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      int recovered = 0;
      if (wasInOverworld && state.lastOverworldTick >= 0L && gameTime >= state.lastOverworldTick) {
         long elapsed = gameTime - state.lastOverworldTick + (long)state.overworldTickRemainder;
         long intervals = elapsed / 1200L;
         int previous = state.trustQuarterUnits;
         if (previous < 80 && intervals > 0L) {
            state.trustQuarterUnits = (int)Math.min(80L, (long)previous + intervals * 4L);
            recovered = (state.trustQuarterUnits - previous) / 2;
         }

         state.overworldTickRemainder = state.trustQuarterUnits >= 80 ? 0 : (int)(elapsed % 1200L);
      }

      state.lastOverworldTick = -1L;
      this.setDirty();
      return recovered;
   }

   public boolean setPlayerOverworldTickRemainder(UUID playerUuid, int ticks) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      int clamped = Math.max(0, Math.min(1199, ticks));
      if (state.overworldTickRemainder == clamped) {
         return false;
      } else {
         state.overworldTickRemainder = clamped;
         this.setDirty();
         return true;
      }
   }

   public int advancePlayerRecovery(UUID playerUuid, int elapsedTicks) {
      if (playerUuid == null || elapsedTicks <= 0) {
         return 0;
      }
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      if (state.trustQuarterUnits <= 0 || state.trustQuarterUnits >= 80) {
         if (state.trustQuarterUnits >= 80 && state.overworldTickRemainder != 0) {
            state.overworldTickRemainder = 0;
            this.setDirty();
         }
         return 0;
      }

      long totalTicks = (long)state.overworldTickRemainder + elapsedTicks;
      int completedMinutes = (int)Math.min(Integer.MAX_VALUE, totalTicks / 1200L);
      int remainder = (int)(totalTicks % 1200L);
      int recovered = Math.min(completedMinutes, (80 - state.trustQuarterUnits + 3) / 4);
      int newTrust = Math.min(80, state.trustQuarterUnits + recovered * 4);
      if (state.overworldTickRemainder != remainder || state.trustQuarterUnits != newTrust) {
         state.overworldTickRemainder = newTrust >= 80 ? 0 : remainder;
         state.trustQuarterUnits = newTrust;
         this.setDirty();
      }
      return recovered;
   }

   public void initializePlayerRecoveryCheckpoint(UUID playerUuid, long gameTime) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      state.lastOverworldTick = Math.max(0L, gameTime);
      this.setDirty();
   }

   public void initializePlayerRecoveryCheckpointIfMissing(UUID playerUuid, long gameTime) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      if (state.lastOverworldTick < 0L) {
         state.lastOverworldTick = Math.max(0L, gameTime);
         this.setDirty();
      }

   }

   public int getPlayerOverworldTickRemainder(UUID playerUuid) {
      return this.getPlayerTrustStateReadOnly(playerUuid).overworldTickRemainder;
   }

   public long getPlayerLastOverworldTick(UUID playerUuid) {
      return this.getPlayerTrustStateReadOnly(playerUuid).lastOverworldTick;
   }

   public boolean isArmorWarned(UUID playerUuid) {
      return this.getPlayerTrustStateReadOnly(playerUuid).armorWarned;
   }

   public void markArmorWarned(UUID playerUuid) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      if (!state.armorWarned) {
         state.armorWarned = true;
         this.setDirty();
      }

   }

   public void clearArmorWarned(UUID playerUuid) {
      PlayerTrustState state = this.getPlayerTrustState(playerUuid);
      if (state.armorWarned) {
         state.armorWarned = false;
         this.setDirty();
      }

   }

   private PlayerTrustState getPlayerTrustState(UUID playerUuid) {
      PlayerTrustState state = (PlayerTrustState)this.playerTrust.get(playerUuid);
      if (state == null) {
         state = new PlayerTrustState(80);
         this.playerTrust.put(playerUuid, state);
         this.setDirty();
      }

      return state;
   }

   private PlayerTrustState getPlayerTrustStateReadOnly(UUID playerUuid) {
      PlayerTrustState state = this.playerTrust.get(playerUuid);
      return state != null ? state : DEFAULT_TRUST_STATE;
   }

   private static UUID playerUuidFromLegacyPair(String key) {
      for(int start = key.length() - 36; start >= 0; --start) {
         if (start <= 0 || key.charAt(start - 1) == '_') {
            try {
               return UUID.fromString(key.substring(start, start + 36));
            } catch (IllegalArgumentException var3) {
               return null;
            }
         }
      }

      return null;
   }

   private static int clampTrustHalfUnits(int value) {
      return Math.max(0, Math.min(PiglinTrust.MAX_TRUST_HALF_UNITS, value));
   }

   private static int clampTrustQuarterUnits(int value) {
      return Math.max(0, Math.min(PiglinTrust.MAX_TRUST_QUARTER_UNITS, value));
   }

   public List<String> getHistory(UUID piglinUuid, UUID playerUuid) {
      List<String> existing = pairGet(this.history, piglinUuid, playerUuid);
      return existing != null ? existing : List.of();
   }

   public BarterStats getStats(UUID piglinUuid, UUID playerUuid) {
      BarterStats existing = pairGet(this.stats, piglinUuid, playerUuid);
      return existing != null ? existing : new BarterStats();
   }

   private BarterStats getOrCreateStats(UUID piglinUuid, UUID playerUuid) {
      Map<UUID, BarterStats> piglinStats = pairInnerForWrite(this.stats, piglinUuid);
      BarterStats existing = piglinStats.get(playerUuid);
      if (existing == null) {
         existing = new BarterStats();
         piglinStats.put(playerUuid, existing);
      }
      return existing;
   }

   public void recordPurchase(UUID piglinUuid, UUID playerUuid, String rewardId, PiglinTradeRarity rarity, boolean silentBlade, boolean bonus, boolean discounted, int raisePaid, int goldSpent, int trustAfter) {
      List<String> hist = pairInnerForWrite(this.history, piglinUuid)
              .computeIfAbsent(playerUuid, ignored -> new ArrayList());
      hist.add(rewardId);

      while(hist.size() > 20) {
         hist.remove(0);
      }

      this.getOrCreateStats(piglinUuid, playerUuid).record(rarity, silentBlade, discounted, bonus, raisePaid, goldSpent, trustAfter);
      this.setDirty();
   }

   public void generatedExtraOffer(UUID piglinUuid, UUID playerUuid) {
      this.getOrCreateStats(piglinUuid, playerUuid).generatedExtraOffer();
      this.setDirty();
   }

   static {
      CODEC = CompoundTag.CODEC.xmap(PiglinTradeData::load, (data) -> data.save(new CompoundTag()));
      TYPE = new SavedDataType(Identifier.tryBuild("smartanimals", "piglin_trades"), PiglinTradeData::new, CODEC, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);
   }

   private static final class PlayerTrustState {
      private int trustQuarterUnits;
      private int overworldTickRemainder;
      private long lastOverworldTick = -1L;
      private boolean armorWarned;

      private PlayerTrustState(int trustQuarterUnits) {
         this.trustQuarterUnits = PiglinTradeData.clampTrustQuarterUnits(trustQuarterUnits);
      }

      private CompoundTag save() {
         CompoundTag tag = new CompoundTag();
         tag.putInt("TrustQuarterUnits", this.trustQuarterUnits);
         tag.putInt("OverworldTickRemainder", this.overworldTickRemainder);
         tag.putLong("LastOverworldTick", this.lastOverworldTick);
         tag.putBoolean("ArmorWarned", this.armorWarned);
         return tag;
      }

      private static PlayerTrustState load(CompoundTag tag) {
         PlayerTrustState state = new PlayerTrustState(
                 tag.contains("TrustQuarterUnits")
                         ? tag.getIntOr("TrustQuarterUnits", 0)
                         : tag.getIntOr("TrustHalfUnits", 0) * 2);
         state.overworldTickRemainder = Math.max(0, Math.min(1199, tag.getIntOr("OverworldTickRemainder", 0)));
         state.lastOverworldTick = Math.max(-1L, tag.getLongOr("LastOverworldTick", 0L));
         state.armorWarned = tag.getBooleanOr("ArmorWarned", false);
         return state;
      }
   }

   private static final class BonusOfferState {
      private boolean generated;
      private int count;
      private final List<String> rewardIds = new ArrayList(2);
      private boolean discountGenerated;
      private double discountRoll = (double)1.0F;

      private CompoundTag save() {
         CompoundTag tag = new CompoundTag();
         tag.putBoolean("Generated", this.generated);
         tag.putInt("Count", this.count);
         tag.putBoolean("DiscountGenerated", this.discountGenerated);
         tag.putDouble("DiscountRoll", this.discountRoll);
         ListTag rewards = new ListTag();

         for(String id : this.rewardIds) {
            rewards.add(StringTag.valueOf(id));
         }

         tag.put("Rewards", rewards);
         return tag;
      }

      private static BonusOfferState load(CompoundTag tag) {
         BonusOfferState state = new BonusOfferState();
         state.generated = tag.getBooleanOr("Generated", false);
         state.count = Math.max(0, Math.min(2, tag.getIntOr("Count", 0)));
         state.discountGenerated = tag.getBooleanOr("DiscountGenerated", false);
         state.discountRoll = Double.isFinite(tag.getDoubleOr("DiscountRoll", (double)0.0F)) ? Math.max((double)0.0F, Math.min(Math.nextDown((double)1.0F), tag.getDoubleOr("DiscountRoll", (double)0.0F))) : (double)1.0F;
         ListTag rewards = listOrNull(tag, "Rewards");

         if (rewards != null) {
            for(int i = 0; i < rewards.size() && i < 2; ++i) {
               state.rewardIds.add(rewards.getStringOr(i, ""));
            }
         }

         return state;
      }

      private boolean isDefault() {
         return !this.generated && this.count == 0 && this.rewardIds.isEmpty() && !this.discountGenerated && this.discountRoll == (double)1.0F;
      }

      private CompoundTag saveCompact(Object2IntOpenHashMap<String> rewardIndex, List<String> rewardIds) {
         CompoundTag tag = new CompoundTag();
         tag.putBoolean("g", this.generated);
         tag.putInt("c", this.count);
         tag.putBoolean("d", this.discountGenerated);
         tag.putDouble("r", this.discountRoll);
         int[] rewards = new int[this.rewardIds.size()];
         int count = 0;

         for(String id : this.rewardIds) {
            int index = internReward(rewardIndex, rewardIds, id);
            if (index >= 0) {
               rewards[count++] = index;
            }
         }

         tag.putIntArray("w", count == rewards.length ? rewards : Arrays.copyOf(rewards, count));
         return tag;
      }

      private static BonusOfferState loadCompact(CompoundTag tag, List<String> rewardDict) {
         BonusOfferState state = new BonusOfferState();
         state.generated = tag.getBooleanOr("g", false);
         state.count = Math.max(0, Math.min(2, tag.getIntOr("c", 0)));
         state.discountGenerated = tag.getBooleanOr("d", false);
         state.discountRoll = Double.isFinite(tag.getDoubleOr("r", (double)0.0F)) ? Math.max((double)0.0F, Math.min(Math.nextDown((double)1.0F), tag.getDoubleOr("r", (double)0.0F))) : (double)1.0F;
         int[] rewards = intArrayOrNull(tag, "w");

         if (rewards != null) {
            for(int i = 0; i < rewards.length && i < 2; ++i) {
               int index = rewards[i];
               state.rewardIds.add(index >= 0 && index < rewardDict.size() ? rewardDict.get(index) : "");
            }
         }

         return state;
      }
   }

   public static class TradeData {
      private String rewardId = "";
      private int price;
      private int amount;
      private int purchaseLimit;
      private int purchases;
      private int raisedPrice;
      private int refusedReason;
      private int reaction;
      private int spamCount;
      private int spamCooldown;
      private boolean dirty;

      public TradeData() {
      }

      public TradeData(String rewardId, int price, int amount, int purchaseLimit) {
         this.rewardId = rewardId == null ? "" : rewardId;
         this.price = Math.max(0, price);
         this.amount = Math.max(0, amount);
         this.purchaseLimit = Math.max(0, purchaseLimit);
         this.purchases = 0;
      }

      public String getRewardId() {
         return this.rewardId;
      }

      public int getPrice() {
         return this.price;
      }

      public int getAmount() {
         return this.amount;
      }

      public int getPurchaseLimit() {
         return this.purchaseLimit;
      }

      public int getPurchases() {
         return this.purchases;
      }

      public boolean rollbackPurchase() {
         if (this.purchases <= 0) {
            return false;
         }
         this.purchases--;
         this.dirty = true;
         return true;
      }

      public boolean consumeDirty() {
         boolean changed = this.dirty;
         this.dirty = false;
         return changed;
      }

      public int getBasePrice() {
         return this.price;
      }

      public void setBasePrice(int value) {
         int clamped = Math.max(0, value);
         if (this.price != clamped) {
            this.price = clamped;
            this.dirty = true;
         }
      }

      public int getRaisedPrice() {
         return this.raisedPrice;
      }

      public void setRaisedPrice(int value) {
         int clamped = Math.max(0, value);
         if (this.raisedPrice != clamped) {
            this.raisedPrice = clamped;
         }
      }

      public boolean isRaisePending() {
         return this.raisedPrice > 0;
      }

      public void clearRaise() {
         if (this.raisedPrice != 0) {
            this.raisedPrice = 0;
         }
      }

      public int getRefusedReason() {
         return this.refusedReason;
      }

      public void setRefusedReason(int value) {
         if (this.refusedReason != value) {
            this.refusedReason = value;
         }
      }

      public int getReaction() {
         return this.reaction;
      }

      public void setReaction(int value) {
         if (this.reaction != value) {
            this.reaction = value;
         }
      }

      public void clearUiState() {
         if (this.refusedReason != 0 || this.reaction != 0) {
            this.refusedReason = 0;
            this.reaction = 0;
         }
      }

      public int getSpamCount() {
         return this.spamCount;
      }

      public void setSpamCount(int value) {
         int clamped = Math.max(0, value);
         if (this.spamCount != clamped) {
            this.spamCount = clamped;
         }
      }

      public int addSpam(int value) {
         if (value != 0) {
            this.spamCount += value;
         }
         return this.spamCount;
      }

      public int getSpamCooldown() {
         return this.spamCooldown;
      }

      public void setSpamCooldown(int value) {
         int clamped = Math.max(0, value);
         if (this.spamCooldown != clamped) {
            this.spamCooldown = clamped;
         }
      }

      public void resetSpam() {
         if (this.spamCount != 0 || this.spamCooldown != 0) {
            this.spamCount = 0;
            this.spamCooldown = 0;
         }
      }

      public void resetSpamCooldown() {
         if (this.spamCooldown != 0) {
            this.spamCooldown = 0;
         }
      }

      public int getRemaining() {
         return Math.max(0, this.purchaseLimit - this.purchases);
      }

      public boolean canPurchase() {
         return this.purchases < this.purchaseLimit;
      }

      public boolean addPurchase() {
         return this.addPurchases(1);
      }

      public boolean addPurchases(int amount) {
         if (amount <= 0 || amount > this.getRemaining()) {
            return false;
         }
         this.purchases += amount;
         this.dirty = true;
         return true;
      }

      public boolean rollbackPurchases(int amount) {
         if (amount <= 0 || amount > this.purchases) {
            return false;
         }
         this.purchases -= amount;
         this.dirty = true;
         return true;
      }

      public CompoundTag save() {
         CompoundTag tag = new CompoundTag();
         tag.putString("RewardId", this.rewardId);
         tag.putInt("Price", this.price);
         tag.putInt("Amount", this.amount);
         tag.putInt("PurchaseLimit", this.purchaseLimit);
         tag.putInt("Purchases", this.purchases);
         tag.putInt("RaisedPrice", this.raisedPrice);
         tag.putInt("SpamCount", this.spamCount);
         return tag;
      }

      public static TradeData load(CompoundTag tag) {
         TradeData data = new TradeData();
         data.rewardId = tag.getStringOr("RewardId", "");
         data.price = Math.max(0, tag.getIntOr("Price", 0));
         if (data.price <= 0 && !data.rewardId.isEmpty()) {
            PiglinTradeReward reward = BarterRewardTable.getInstance().getById(data.rewardId);
            if (reward != null) {
               data.price = Math.max(1, reward.getMinPrice());
            }
         }

         data.amount = Math.max(0, tag.getIntOr("Amount", 0));
         data.purchaseLimit = Math.max(0, tag.getIntOr("PurchaseLimit", 0));
         data.purchases = Math.max(0, tag.getIntOr("Purchases", 0));
         data.raisedPrice = Math.max(0, tag.getIntOr("RaisedPrice", 0));
         data.spamCount = Math.max(0, tag.getIntOr("SpamCount", 0));
         return data;
      }
   }
}
