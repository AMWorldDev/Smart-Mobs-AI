package com.smartanimals.ai;

import com.smartanimals.effect.ModEffects;
import com.smartanimals.util.GameplayTips;
import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.advancements.AdvancementHolder;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;

public final class PiglinTrust {
   private static final Identifier LAP_BY_LAP_ADVANCEMENT =
           Identifier.tryBuild("smartanimals", "lap_by_lap");
   private static final String LAP_BY_LAP_CRITERION = "trust_cycle";
   private static final TagKey<Structure> BASTION_REMNANT_TAG =
           TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("minecraft", "bastion_remnant"));
   private static final Activity RECOVERY_ACTIVITY = new Activity("smartanimals_trust_recovery");
   private static final Set<UUID> RECOVERY_PLAYERS = new HashSet<>();
   private static final Set<UUID> CURSE_PLAYERS = new HashSet<>();
   private static final Map<ServerPlayer, TrustRecoveryBehavior> RECOVERY_BEHAVIORS = new WeakHashMap<>();
   public static final int MAX_TRUST = 150;
   public static final int MAX_TRUST_HALF_UNITS = MAX_TRUST * 2;
   public static final int MAX_TRUST_QUARTER_UNITS = MAX_TRUST * 4;
   public static final int PIGLIN_KILL_PENALTY_QUARTER_UNITS = 8;
   public static final int BASTION_THEFT_PENALTY_QUARTER_UNITS = 12;
   public static final int BASTION_THEFT_COOLDOWN_TICKS = 12_000;
   public static final int NETHER_GOLD_ORE_PENALTY_QUARTER_UNITS = 4;
   public static final int NETHER_GOLD_ORE_COOLDOWN_TICKS = 600;
   public static final int GOLD_BLOCK_PENALTY_QUARTER_UNITS = 4;
   public static final int GOLD_BLOCK_COOLDOWN_TICKS = 12_000;
   public static final double PIGLIN_THEFT_DETECTION_RANGE = 16.0D;
   public static final int GOLD_SAVE_DURATION_TICKS = 72000;
   public static final int GOLD_SAVE_I_DURATION_TICKS = 6000;
   public static final int GOLD_SAVE_II_DURATION_TICKS = 12000;
   static final int GOLD_SAVE_THRESHOLD_QUARTER_UNITS = MAX_TRUST_QUARTER_UNITS;

   private PiglinTrust() {
   }

   public static void registerRecovery() {
      ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((ServerEntityLevelChangeEvents.AfterPlayerChange)(player, origin, destination) -> {
         PiglinTradeData data = PiglinTradeData.getGlobalTrustData(origin);
         persistRecoveryProgress(player, data);
         tickPiglinCurse(player, data, destination.getGameTime());
         refreshRecoveryState(player, data);
      });
      ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
         ServerPlayer player = handler.player;
         PiglinTradeData data = PiglinTradeData.getGlobalTrustData(server.overworld());
         if (processGoldSaveThreshold(player)) {
            BarterServerLogic.syncTrustChange(player, PiglinBarterReaction.GOLD_SAVE_GRANTED);
         }
         tickPiglinCurse(player, data, player.level().getGameTime());
         refreshRecoveryState(player, data);
      });
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
         ServerPlayer player = handler.player;
         PiglinTradeData data = PiglinTradeData.getGlobalTrustData(server.overworld());
         persistRecoveryProgress(player, data);
         stopRecovery(player, data, false);
         RECOVERY_BEHAVIORS.remove(player);
         CURSE_PLAYERS.remove(player.getUUID());
      });
      ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
         PiglinTradeData data = PiglinTradeData.getGlobalTrustData(server.overworld());
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            persistRecoveryProgress(player, data);
            stopRecovery(player, data, false);
         }
         RECOVERY_PLAYERS.clear();
         CURSE_PLAYERS.clear();
         RECOVERY_BEHAVIORS.clear();
      });
   }

   public static void tickPlayerTasks(ServerPlayer player) {
      ServerLevel level = (ServerLevel)player.level();
      UUID playerUuid = player.getUUID();
      if (CURSE_PLAYERS.contains(playerUuid) && level.getGameTime() % 20L == 0L) {
         tickPiglinCurse(player, PiglinTradeData.getGlobalTrustData(level), level.getGameTime());
      }
      if (RECOVERY_PLAYERS.contains(playerUuid) && isRecoveryDimension(level)) {
         tickRecoveryBrain(player, level);
      }
   }

   private static boolean isRecoveryDimension(ServerLevel level) {
      return level.dimension() == Level.OVERWORLD || level.dimension() == Level.END;
   }

   private static void refreshRecoveryState(ServerPlayer player, PiglinTradeData data) {
      UUID playerUuid = player.getUUID();
      if (data.getPlayerTrustQuarterUnits(playerUuid) <= 0 && !data.hasPiglinCurse(playerUuid)) {
         startPiglinCurse(player, data);
      }
      if (data.hasPiglinCurse(playerUuid) || data.getPlayerTrustQuarterUnits(playerUuid) >= 80) {
         stopRecovery(player, data, true);
      } else {
         scheduleRecovery(player, data);
      }
   }

   private static void scheduleRecovery(ServerPlayer player, PiglinTradeData data) {
      UUID playerUuid = player.getUUID();
      if (data.getPlayerTrustQuarterUnits(playerUuid) <= 0
              || data.getPlayerTrustQuarterUnits(playerUuid) >= 80
              || data.hasPiglinCurse(playerUuid)) {
         return;
      }
      RECOVERY_PLAYERS.add(playerUuid);
      if (!RECOVERY_BEHAVIORS.containsKey(player)) {
         TrustRecoveryBehavior behavior = new TrustRecoveryBehavior();
         Brain<LivingEntity> brain = castPlayerBrain(player);
         brain.addActivity(
                 RECOVERY_ACTIVITY,
                 ImmutableList.of(Pair.of(0, behavior)),
                 Set.of(),
                 Set.of()
         );
         brain.setCoreActivities(Set.of(RECOVERY_ACTIVITY));
         RECOVERY_BEHAVIORS.put(player, behavior);
      }
   }

   private static void stopRecovery(ServerPlayer player, PiglinTradeData data, boolean persist) {
      RECOVERY_PLAYERS.remove(player.getUUID());
      TrustRecoveryBehavior behavior = RECOVERY_BEHAVIORS.get(player);
      if (behavior != null) {
         ServerLevel level = (ServerLevel)player.level();
         if (persist) {
            persistRecoveryProgress(player, data);
         }
         behavior.stopNow(level, player);
      }
   }

   private static void persistRecoveryProgress(ServerPlayer player, PiglinTradeData data) {
      TrustRecoveryBehavior behavior = RECOVERY_BEHAVIORS.get(player);
      if (behavior != null) {
         int recovered = behavior.persist(data, player.getUUID());
         if (recovered > 0) {
            BarterServerLogic.syncTrustChange(player, PiglinBarterReaction.PRICE_CHANGED);
         }
      }
   }

   private static void tickRecoveryBrain(ServerPlayer player, ServerLevel level) {
      castPlayerBrain(player).tick(level, player);
   }

   @SuppressWarnings("unchecked")
   private static Brain<LivingEntity> castPlayerBrain(ServerPlayer player) {
      return (Brain<LivingEntity>)player.getBrain();
   }

   public static int getTrustHalfUnits(ServerLevel level, ServerPlayer player) {
      return getTrustHalfUnits(level, player.getUUID());
   }

   public static int getTrustHalfUnits(ServerLevel level, UUID playerUuid) {
      return PiglinTradeData.getGlobalTrustData(level).getPlayerTrustHalfUnits(playerUuid);
   }

   public static int getTrustQuarterUnits(ServerLevel level, UUID playerUuid) {
      return PiglinTradeData.getGlobalTrustData(level).getPlayerTrustQuarterUnits(playerUuid);
   }

   public static double getTrust(ServerLevel level, ServerPlayer player) {
      return (double)getTrustQuarterUnits(level, player.getUUID()) / (double)4.0F;
   }

   public static double getTrust(ServerLevel level, UUID playerUuid) {
      return (double)getTrustQuarterUnits(level, playerUuid) / (double)4.0F;
   }

   public static int getTrustTier(double trust) {
      if (trust >= (double)90.0F) {
         return 2;
      } else {
         return trust >= (double)80.0F ? 1 : 0;
      }
   }

   public static boolean hasGoldSave(Player player) {
      return player.hasEffect(ModEffects.GOLD_SAVE) || player.hasEffect(ModEffects.GOLD_SAVE_II);
   }

   public static int getTrustTierFromHalfUnits(int trustHalfUnits) {
      return getTrustTier((double)Math.max(0, Math.min(MAX_TRUST_HALF_UNITS, trustHalfUnits)) / (double)2.0F);
   }

   public static boolean canReceiveDiscount(double trust) {
      return trust >= (double)20.0F;
   }

   public static boolean canHaveBonusPages(double trust) {
      return trust >= (double)80.0F;
   }

   public static int purchaseGainHalfUnits(PiglinTradeReward reward) {
      return reward == null ? 0 : purchaseGainHalfUnits(reward.getRarity(), reward.isSilentBlade());
   }

   public static int purchaseGainHalfUnits(PiglinTradeRarity rarity, boolean silentBlade) {
      if (silentBlade) {
         return 8;
      } else if (rarity == null) {
         return 0;
      } else {
         byte var10000;
         switch (rarity) {
            case COMMON -> var10000 = 2;
            case UNCOMMON -> var10000 = 4;
            case RARE, VERY_RARE -> var10000 = 6;
            case SILENT_BLADE -> var10000 = 8;
            default -> throw new IncompatibleClassChangeError();
         }

         return var10000;
      }
   }

   public static boolean recordPurchase(ServerPlayer player, PiglinTradeReward reward) {
      int gain = purchaseGainHalfUnits(reward);
      if (gain == 0) {
         return false;
      } else {
         PiglinTradeData data = PiglinTradeData.getGlobalTrustData(player.level());
         data.adjustPlayerTrustHalfUnits(player.getUUID(), gain);
         GameplayTips.fire(player, "tip.smartmobs.piglin_trust", "minecraft:piglin");
         refreshRecoveryState(player, data);
         boolean goldSaveGranted = processGoldSaveThreshold(player);
         refreshRecoveryState(player, data);
         return goldSaveGranted;
      }
   }

   public static boolean recordSale(ServerPlayer player, Item soldItem, int deals) {
      if (player == null || deals <= 0) {
         return false;
      }
      int quarterUnitsPerDeal = soldItem == Items.DIAMOND ? 8 : 4;
      PiglinTradeData data = PiglinTradeData.getGlobalTrustData(player.level());
      data.adjustPlayerTrustQuarterUnits(player.getUUID(), quarterUnitsPerDeal * deals);
      GameplayTips.fire(player, "tip.smartmobs.piglin_trust", "minecraft:piglin");
      refreshRecoveryState(player, data);
      boolean goldSaveGranted = processGoldSaveThreshold(player);
      refreshRecoveryState(player, data);
      return goldSaveGranted;
   }

   public static boolean recordVanillaBarter(ServerPlayer player, int goldIngotsReceived) {
      if (player == null || goldIngotsReceived <= 0) {
         return false;
      }
      PiglinTradeData data = PiglinTradeData.getGlobalTrustData(player.level());
      boolean goldSaveGranted = false;
      for (int i = 0; i < goldIngotsReceived; ++i) {
         data.adjustPlayerTrustHalfUnits(player.getUUID(), 2);
         goldSaveGranted |= processGoldSaveThreshold(player);
      }
      refreshRecoveryState(player, data);
      GameplayTips.fire(player, "tip.smartmobs.piglin_trust", "minecraft:piglin");
      BarterServerLogic.syncTrustChange(
              player,
              goldSaveGranted ? PiglinBarterReaction.GOLD_SAVE_GRANTED : PiglinBarterReaction.TRUST_CHANGED
      );
      return true;
   }

   public static boolean recordPiglinKill(ServerPlayer player) {
      return applyChange(player, -PIGLIN_KILL_PENALTY_QUARTER_UNITS, true);
   }

   public static boolean recordNetherGoldOreAggression(ServerPlayer player, ServerLevel level) {
      if (player == null || level == null || player.level() != level) {
         return false;
      }
      PiglinTradeData data = PiglinTradeData.getGlobalTrustData(level);
      long gameTime = level.getServer().overworld().getGameTime();
      if (!data.tryStartNetherGoldOreCooldown(player.getUUID(), gameTime)) {
         return false;
      }
      return applyChange(player, -NETHER_GOLD_ORE_PENALTY_QUARTER_UNITS, true);
   }

   public static boolean recordGoldBlockBreak(ServerPlayer player, ServerLevel level) {
      if (player == null || level == null || player.level() != level) {
         return false;
      }

      PiglinTradeData data = PiglinTradeData.getGlobalTrustData(level);
      long gameTime = level.getServer().overworld().getGameTime();
      if (!data.tryStartGoldBlockCooldown(player.getUUID(), gameTime)) {
         return false;
      }
      return applyChange(player, -GOLD_BLOCK_PENALTY_QUARTER_UNITS, true);
   }

   public static boolean recordBastionTheft(ServerPlayer player, ServerLevel level, BlockPos containerPos) {
      if (player.level() != level
              || !(level.getBlockEntity(containerPos) instanceof RandomizableContainerBlockEntity container)
              || container.getLootTable() == null
              || level.structureManager().getStructureWithPieceAt(containerPos, BASTION_REMNANT_TAG) == null) {
         return false;
      }

      var visiblePiglins = level.getEntitiesOfClass(
              Piglin.class,
              player.getBoundingBox().inflate(PIGLIN_THEFT_DETECTION_RANGE),
              piglin -> BehaviorUtils.canSee(piglin, player)
      );
      if (visiblePiglins.isEmpty()) {
         return false;
      }

      PiglinAi.angerNearbyPiglins(level, player, true);
      for (Piglin piglin : visiblePiglins) {
         piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, player.getUUID(), 600L);
         piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, player, 600L);
      }

      PiglinTradeData data = PiglinTradeData.getGlobalTrustData(level);
      long gameTime = level.getServer().overworld().getGameTime();
      if (!data.tryStartBastionTheftCooldown(player.getUUID(), gameTime)) {
         return false;
      }
      return applyChange(player, -BASTION_THEFT_PENALTY_QUARTER_UNITS, true);
   }

   public static boolean recordPiglinBruteKill(ServerPlayer player) {
      return applyChange(player, -2, true);
   }

   private static boolean applyChange(ServerPlayer player, int deltaQuarterUnits, boolean synchronize) {
      PiglinTradeData data = PiglinTradeData.getGlobalTrustData(player.level());
      boolean changed = data.adjustPlayerTrustQuarterUnits(player.getUUID(), deltaQuarterUnits);
      refreshRecoveryState(player, data);

      boolean goldSaveGranted = processGoldSaveThreshold(player);
      refreshRecoveryState(player, data);
      if (synchronize && (changed || goldSaveGranted)) {
         BarterServerLogic.syncTrustChange(player, goldSaveGranted ? PiglinBarterReaction.GOLD_SAVE_GRANTED : PiglinBarterReaction.TRUST_CHANGED);
      }

      return changed || goldSaveGranted;
   }

   public static boolean hasPiglinCurse(Player player) {
      return player != null && player.hasEffect(ModEffects.PIGLIN_CURSE);
   }

   private static void tickPiglinCurse(ServerPlayer player, PiglinTradeData data, long gameTime) {
      if (data.hasPiglinCurse(player.getUUID())) {
         if (hasPiglinCurse(player)) {
            CURSE_PLAYERS.add(player.getUUID());
            enforcePiglinAggression(player);
         } else {
            CURSE_PLAYERS.remove(player.getUUID());
            data.clearPiglinCurse(player.getUUID());
            data.setPlayerTrustHalfUnits(player.getUUID(), 40);
            data.setPlayerOverworldTickRemainder(player.getUUID(), 0);
            stopRecovery(player, data, true);
            BarterServerLogic.syncTrustChange(player, PiglinBarterReaction.TRUST_CHANGED);
         }
      } else if (data.getPlayerTrustQuarterUnits(player.getUUID()) <= 0) {
         startPiglinCurse(player, data);
      }
   }

   private static void startPiglinCurse(ServerPlayer player, PiglinTradeData data) {
      stopRecovery(player, data, true);
      if (data.hasPiglinCurse(player.getUUID())) {
         CURSE_PLAYERS.add(player.getUUID());
         enforcePiglinAggression(player);
      } else {
         boolean applied = player.addEffect(new MobEffectInstance(ModEffects.PIGLIN_CURSE, 36000, 0, false, true, true));
         if (applied || hasPiglinCurse(player)) {
            data.markPiglinCurse(player.getUUID());
            CURSE_PLAYERS.add(player.getUUID());
            player.closeContainer();
            GameplayTips.fire(player, "tip.smartmobs.piglin_curse", "minecraft:piglin");
            enforcePiglinAggression(player);
         }
      }
   }

   private static void enforcePiglinAggression(ServerPlayer player) {
      ServerLevel level = player.level();

      for (Piglin piglin : level.getEntitiesOfClass(
              Piglin.class, player.getBoundingBox().inflate(32.0D), LivingEntity::isAlive)) {
         piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, player, 100L);
      }

   }

   static boolean hasReachedGoldSaveThreshold(int trustQuarterUnits) {
      return trustQuarterUnits >= GOLD_SAVE_THRESHOLD_QUARTER_UNITS;
   }

   private static boolean processGoldSaveThreshold(ServerPlayer player) {
      PiglinTradeData data = PiglinTradeData.getGlobalTrustData(player.level());
      if (!hasReachedGoldSaveThreshold(data.getPlayerTrustQuarterUnits(player.getUUID()))) {
         return false;
      }
      boolean applied = player.addEffect(
              new MobEffectInstance(ModEffects.GOLD_SAVE, GOLD_SAVE_DURATION_TICKS, 0, false, true, true));
      if (!applied && !player.hasEffect(ModEffects.GOLD_SAVE)) {
         return false;
      }
      GameplayTips.fire(player, "tip.smartmobs.gold_save", "minecraft:piglin");
      boolean cycleCompleted = data.completeGoldSaveCycle(player.getUUID());
      if (cycleCompleted) {
         stopRecovery(player, data, true);
         awardLapByLap(player);
      }
      return cycleCompleted;
   }

   private static void awardLapByLap(ServerPlayer player) {
      MinecraftServer server = player.level().getServer();
      if (server == null) {
         return;
      }
      AdvancementHolder advancement = server.getAdvancements().get(LAP_BY_LAP_ADVANCEMENT);
      if (advancement != null
              && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
         player.getAdvancements().award(advancement, LAP_BY_LAP_CRITERION);
      }
   }

   private static final class TrustRecoveryBehavior extends Behavior<LivingEntity> {
      private int pendingTicks;

      private TrustRecoveryBehavior() {
         super(Map.of(), Integer.MAX_VALUE);
      }

      @Override
      protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity entity) {
         return entity instanceof ServerPlayer player && isRecoveryActive(player, level);
      }

      @Override
      protected boolean canStillUse(ServerLevel level, LivingEntity entity, long gameTime) {
         return entity instanceof ServerPlayer player && isRecoveryActive(player, level);
      }

      @Override
      protected void tick(ServerLevel level, LivingEntity entity, long gameTime) {
         if (!(entity instanceof ServerPlayer player)) {
            return;
         }
         if (++this.pendingTicks < 20) {
            return;
         }
         PiglinTradeData data = PiglinTradeData.getGlobalTrustData(level);
         int recovered = this.persist(data, player.getUUID());
         if (recovered > 0) {
            BarterServerLogic.syncTrustChange(player, PiglinBarterReaction.PRICE_CHANGED);
         }
         if (data.getPlayerTrustQuarterUnits(player.getUUID()) >= 80
                 || data.hasPiglinCurse(player.getUUID())) {
            stopRecovery(player, data, false);
         }
      }

      private boolean isRecoveryActive(ServerPlayer player, ServerLevel level) {
         if (!RECOVERY_PLAYERS.contains(player.getUUID())
                 || !isRecoveryDimension(level)
                 || hasPiglinCurse(player)) {
            return false;
         }
         int trustQuarterUnits = PiglinTradeData.getGlobalTrustData(level).getPlayerTrustQuarterUnits(player.getUUID());
         return trustQuarterUnits > 0 && trustQuarterUnits < 80;
      }

      private int persist(PiglinTradeData data, UUID playerUuid) {
         int ticks = this.pendingTicks;
         this.pendingTicks = 0;
         return ticks > 0 ? data.advancePlayerRecovery(playerUuid, ticks) : 0;
      }

      private void stopNow(ServerLevel level, ServerPlayer player) {
         if (this.getStatus() == Status.RUNNING) {
            this.doStop(level, player, level.getGameTime());
         }
      }
   }
}
