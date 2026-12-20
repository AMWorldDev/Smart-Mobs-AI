package com.smartanimals.ai;

import com.smartanimals.network.PiglinDiscoveredS2C;
import com.smartanimals.network.PiglinBarterGuiSyncS2C;
import com.smartanimals.entity.PiglinBarterAnimationState;
import com.smartanimals.util.GameplayTips;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class PiglinBarterMenu extends AbstractContainerMenu {
   public static final int PAGE_COUNT = 7;
   public static final int GOLD_SLOT_COUNT = 2;
   public static final int RESULT_SLOT = GOLD_SLOT_COUNT;
   public static final int CONTAINER_SIZE = RESULT_SLOT + 1;
   public static final int SELL_INPUT_SLOT = 3;
   public static final int SELL_OUTPUT_SLOT = 4;
   public static final int BARTER_SLOTS = 5;
   public static final int MENU_BUTTON_SELL_ON = 200;
   public static final int MENU_BUTTON_SELL_OFF = 201;
   public static final int MENU_BUTTON_SELL_PAGE_BASE = 210;

   public static final int SELL_LIMIT_MIN = 3;
   public static final int SELL_LIMIT_MAX = 5;
   private static final int DATA_SELL_MODE = 18;
   private static final int DATA_SELL_PAGE = 19;
   private static final int DATA_SELL_COST_BASE = 20;
   private static final int DATA_SELL_LEFT_BASE = 28;
   private static final int DATA_COUNT = 36;
   private static final int DATA_HAS_TRADE = 0;
   private static final int DATA_PRICE = 1;
   private static final int DATA_AMOUNT = 2;
   private static final int DATA_LIMIT = 3;
   private static final int DATA_PURCHASES = 4;
   private static final int DATA_NEW_PRICE = 5;
   private static final int DATA_RAISED = 6;
   private static final int DATA_REFUSED = 7;
   private static final int DATA_REACTION = 8;
   private static final int DATA_PAGE_COUNT = 9;
   private static final int DATA_BASE_PRICE = 10;
   private static final int DATA_TRUST = 11;
   private static final int DATA_LIST_PRICE = 12;
   private static final int DATA_INTRO_PENDING = 13;
   private static final int DATA_CURRENT_PAGE = 14;
   private static final int DATA_CURRENT_REWARD_UNSEEN = 15;
   private static final int DATA_RESTOCK_SECONDS = 16;
   private static final int DATA_RARITY = 17;
   private final Container barterContainer;
   private final Piglin piglin;
   private final Player player;
   private final ContainerData tradeData;
   private long openedRestockAt;
   private int currentPage;
   private int discoveryPage = -1;
   private String discoveryRewardId = "";
   private boolean currentRewardUnseen;
   private boolean greeted;
   private PiglinBarterGuiSyncS2C.Snapshot displaySnapshot;

   public PiglinBarterMenu(int containerId, Inventory playerInventory) {
      this(containerId, playerInventory, new SimpleContainer(BARTER_SLOTS), (Piglin)null);
   }

   public PiglinBarterMenu(int containerId, Inventory playerInventory, Piglin piglin) {
      this(containerId, playerInventory, new SimpleContainer(BARTER_SLOTS), piglin);
   }

   public PiglinBarterMenu(int containerId, Inventory playerInventory, Container barterContainer, Piglin piglin) {
      super(PiglinBarterMenuType.PIGLIN_BARTER_MENU, containerId);
      this.barterContainer = barterContainer;
      this.piglin = piglin;
      this.player = playerInventory.player;
      this.currentPage = 0;
      this.tradeData = new ContainerData() {
         private final int[] values = new int[DATA_COUNT];

         public int get(int index) {
            return index >= 0 && index < DATA_COUNT ? this.values[index] : 0;
         }

         public void set(int index, int value) {
            if (index >= 0 && index < DATA_COUNT) {
               this.values[index] = value;
            }
         }

         public int getCount() {
            return DATA_COUNT;
         }
      };
      this.addDataSlots(this.tradeData);
      this.addSlot(PiglinBarterSlots.goldInput(barterContainer, 0, 53, 65));
      this.addSlot(PiglinBarterSlots.goldInput(barterContainer, 1, 83, 65));
      this.addSlot(PiglinBarterSlots.result(barterContainer, RESULT_SLOT, 149, 65));
      this.addSlot(PiglinBarterSlots.sellInput(barterContainer, SELL_INPUT_SLOT, 68, 65));
      this.addSlot(PiglinBarterSlots.sellOutput(barterContainer, SELL_OUTPUT_SLOT, 136, 65));
      this.addPlayerInventory(playerInventory);
      if (piglin != null) {
         if (!PiglinUtil.hasPiglinGoldProtection(this.player)) {
            return;
         }

         PiglinTrading.start(piglin, this.player);
         this.openedRestockAt = PiglinTrading.getRestockDeadline(piglin);
         this.refreshTradeData();
         this.updateResult();
         this.rollSellCosts();
         this.sendGreeting();
      }

   }

   private void sendGreeting() {
      if (!this.greeted) {
         this.greeted = true;
         if (this.piglin != null && this.player != null) {
            Level var2 = this.piglin.level();
            if (var2 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var2;
               if (!PiglinUtil.hasPiglinGoldProtection(this.player)) {
                  this.tradeData.set(7, (this.hasAnyGoldAvailable() ? PiglinBarterRefuse.ARMOR_REQUIRED : PiglinBarterRefuse.NO_GOLD).ordinal());
                  this.tradeData.set(8, PiglinBarterReaction.REFUSE.ordinal());
                  Player var6 = this.player;
                  if (var6 instanceof ServerPlayer) {
                     ServerPlayer serverPlayer = (ServerPlayer)var6;
                     GameplayTips.fire(serverPlayer, "tip.smartmobs.piglin_gold", "minecraft:piglin");
                  }

               } else {
                  BarterData session = BarterServerLogic.getSession(this.piglin, this.player);
                  PiglinBarterReaction openingDialogue;
                  if (PiglinTrading.isOutOfStock(this.piglin)) {
                     openingDialogue = PiglinBarterReaction.NOTHING_LEFT;
                  } else if (session != null && session.getExtraOfferCount() > 0) {
                     openingDialogue = PiglinBarterReaction.BONUS_PAGES_OPENED;
                  } else if (PiglinTrust.getTrust(level, this.player.getUUID()) >= (double)90.0F) {
                     openingDialogue = PiglinBarterReaction.HIGH_TRUST;
                  } else if (session != null && session.isDiscountActive()) {
                     openingDialogue = PiglinBarterReaction.DISCOUNT;
                  } else {
                     openingDialogue = PiglinBarterReaction.OPEN;
                  }

                  this.tradeData.set(8, openingDialogue.ordinal());
               }
            }
         }
      }
   }

   private void addPlayerInventory(Inventory inventory) {
      for(int row = 0; row < 3; ++row) {
         for(int column = 0; column < 9; ++column) {
            this.addSlot(PiglinBarterSlots.inventory(
                  inventory, column + row * 9 + 9, 30 + column * 18, 167 + row * 18));
         }
      }

      for(int column = 0; column < 9; ++column) {
         this.addSlot(PiglinBarterSlots.hotbar(inventory, column, 30 + column * 18, 225));
      }

   }

   public int getCurrentPage() {
      return this.currentPage;
   }

   public void applyDisplaySnapshot(PiglinBarterGuiSyncS2C.Snapshot snapshot) {
      this.displaySnapshot = snapshot;
      this.currentPage = snapshot.page();
      this.tradeData.set(DATA_HAS_TRADE, snapshot.hasTrade() ? 1 : 0);
      this.tradeData.set(DATA_PRICE, snapshot.price());
      this.tradeData.set(DATA_AMOUNT, snapshot.remaining());
      this.tradeData.set(DATA_LIMIT, snapshot.limit());
      this.tradeData.set(DATA_PURCHASES, Math.max(0, snapshot.limit() - snapshot.remaining()));
      this.tradeData.set(DATA_NEW_PRICE, snapshot.priceRaised() ? snapshot.price() : 0);
      this.tradeData.set(DATA_RAISED, snapshot.priceRaised() ? 1 : 0);
      this.tradeData.set(DATA_REFUSED, snapshot.refusedReason());
      this.tradeData.set(DATA_REACTION, snapshot.reaction());
      this.tradeData.set(DATA_PAGE_COUNT, snapshot.pageCount());
      this.tradeData.set(DATA_BASE_PRICE, snapshot.basePrice());
      this.tradeData.set(DATA_TRUST, snapshot.trustQuarterUnits() < 0 ? 0 : snapshot.trustQuarterUnits() + 1);
      this.tradeData.set(DATA_LIST_PRICE, snapshot.listPrice());
      this.tradeData.set(DATA_INTRO_PENDING, 0);
      this.tradeData.set(DATA_CURRENT_PAGE, snapshot.page());
      this.tradeData.set(DATA_CURRENT_REWARD_UNSEEN, 0);
      this.tradeData.set(DATA_RESTOCK_SECONDS, snapshot.restockSeconds());
      this.tradeData.set(DATA_RARITY, snapshot.rarity());
      for (int slot = 0; slot < CONTAINER_SIZE; slot++) {
         this.barterContainer.setItem(slot, snapshot.stacks().get(slot).copy());
      }
   }

   public boolean displayGoldPickup() {
      return this.displaySnapshot != null && this.displaySnapshot.goldPickup();
   }

   public boolean isCurrentRewardUnseen() {
      return this.tradeData.get(DATA_CURRENT_REWARD_UNSEEN) != 0;
   }

   public void setCurrentPage(int page) {
      if (page < 0) {
         page = 0;
      }

      if (page >= this.getPageCount() && this.getPageCount() > 0) {
         page = this.getPageCount() - 1;
      }

      this.currentPage = page;
   }

   public boolean clickMenuButton(Player player, int id) {
      if (id == 100) {
         if (this.piglin != null) {
            Level var13 = this.piglin.level();
            if (var13 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var13;
               PiglinTradeData.get(level).markOfferCountRevealed(this.piglin.getUUID(), player.getUUID());
               this.refreshTradeData();
               this.updateResult();
            }
         }

         return true;
      } else if (id >= 0 && id < PAGE_COUNT) {
         this.currentPage = id;
         this.refreshTradeData();
         this.updateResult();
         return true;
      } else if (id == MENU_BUTTON_SELL_ON || id == MENU_BUTTON_SELL_OFF) {
         this.setSellMode(id == MENU_BUTTON_SELL_ON);
         return true;
      } else if (id >= MENU_BUTTON_SELL_PAGE_BASE && id < MENU_BUTTON_SELL_PAGE_BASE + SELL_TABLE.size()) {
         this.setSellPage(id - MENU_BUTTON_SELL_PAGE_BASE);
         return true;
      } else {
         return false;
      }
   }

   public void refreshForRestock() {
      this.openedRestockAt = PiglinTrading.getRestockDeadline(this.piglin);
      if (this.piglin.level() instanceof ServerLevel level) {
         this.currentPage = Math.min(this.currentPage, Math.max(0, this.countActiveOffers(level) - 1));
      }
      this.refreshTradeData();
      this.updateResult();
      this.broadcastChanges();
   }

   @Override
   public void broadcastChanges() {
      if (this.piglin != null && this.piglin.level() instanceof ServerLevel level) {
         PiglinTradeData data = PiglinTradeData.get(level);
         this.tradeData.set(DATA_RESTOCK_SECONDS, data.getRestockSecondsRemaining(this.piglin.getUUID(), level.getGameTime()));
      }
      super.broadcastChanges();
      PiglinBarterGuiSyncS2C.publish(this);
   }

   private void refreshTradeData() {
      if (this.piglin == null) {
         this.clearTradeData();
         this.tradeData.set(9, 0);
         this.clearRewardDiscovery();
      } else {
         Level level = this.piglin.level();
         if (level instanceof ServerLevel serverLevel) {
            PiglinTradeData store = PiglinTradeData.get(serverLevel);
            this.tradeData.set(9, this.countActiveOffers(serverLevel));
            this.tradeData.set(DATA_INTRO_PENDING, store.isOfferCountPending(this.piglin.getUUID(), this.player.getUUID()) ? 1 : 0);
            this.tradeData.set(DATA_CURRENT_PAGE, this.currentPage);
            this.tradeData.set(DATA_TRUST, PiglinTrust.getTrustQuarterUnits(serverLevel, this.player.getUUID()) + 1);
            PiglinTradeData.TradeData trade = PiglinTrading.getTrade(this.piglin, this.player, this.currentPage);
            if (trade == null) {
               this.clearTradeData();
               this.clearRewardDiscovery();
            } else {
               String rewardId = trade.getRewardId();
               PiglinTradeReward reward = findReward(rewardId);
               this.tradeData.set(DATA_RARITY, reward == null ? 0 : reward.getRarity().ordinal() + 1);
               if (this.discoveryPage != this.currentPage || !this.discoveryRewardId.equals(rewardId)) {
                  this.currentRewardUnseen = !store.isDiscoveredByPiglin(this.piglin.getUUID(), this.player.getUUID(), rewardId);
                  this.discoveryPage = this.currentPage;
                  this.discoveryRewardId = rewardId;
                  store.markDiscoveredByPiglin(this.piglin.getUUID(), this.player.getUUID(), rewardId);
                  int before = store.getDiscoveredCount(this.player.getUUID());
                  store.markDiscovered(this.player.getUUID(), rewardId);
                  if (store.getDiscoveredCount(this.player.getUUID()) > before && this.player instanceof ServerPlayer serverPlayer) {
                     PiglinDiscoveredS2C.send(serverPlayer, new ArrayList(store.getDiscovered(this.player.getUUID())));
                  }
               }

               this.tradeData.set(DATA_CURRENT_REWARD_UNSEEN, this.currentRewardUnseen ? 1 : 0);
               BarterData session = BarterServerLogic.getSession(this.piglin, this.player);
               int trustQuarterUnits = PiglinTrust.getTrustQuarterUnits(serverLevel, this.player.getUUID());
               boolean discountActive = session != null && session.isDiscountActive();
               this.tradeData.set(0, 1);
               this.tradeData.set(1, getEffectivePriceQuarterUnits(trade, trustQuarterUnits, discountActive));
               this.tradeData.set(10, getDiscountedBasePrice(trade.getBasePrice(), reward, trustQuarterUnits, discountActive));
               this.tradeData.set(DATA_LIST_PRICE, Math.max(0, trade.getBasePrice()));
               this.tradeData.set(2, Math.max(0, trade.getAmount()));
               this.tradeData.set(3, Math.max(0, trade.getPurchaseLimit()));
               this.tradeData.set(4, Math.max(0, trade.getPurchases()));
               this.tradeData.set(5, trade.isRaisePending() && trustQuarterUnits >= 80
                       ? getDiscountedPrice(trade.getRaisedPrice(), trade.getBasePrice(), reward,
                               trustQuarterUnits, discountActive)
                       : 0);
               this.tradeData.set(6, trade.isRaisePending() && trustQuarterUnits >= 80 ? 1 : 0);
               this.tradeData.set(7, trade.getRefusedReason());
               this.tradeData.set(8, trade.getReaction());
            }
         } else {
            this.clearTradeData();
            this.tradeData.set(9, 0);
            this.clearRewardDiscovery();
         }
      }
   }

   private void clearRewardDiscovery() {
      this.currentRewardUnseen = false;
      this.discoveryPage = -1;
      this.discoveryRewardId = "";
      this.tradeData.set(DATA_CURRENT_REWARD_UNSEEN, 0);
   }

   public int getPageCount() {
      return this.tradeData.get(9);
   }

   public int getIntroPending() {
      return this.tradeData.get(DATA_INTRO_PENDING);
   }

   public int getSyncedPage() {
      return this.tradeData.get(DATA_CURRENT_PAGE);
   }

   public int getBaseOfferCount() {
      if (this.piglin != null) {
         Level var2 = this.piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            int count = PiglinTradeData.get(level).getOfferCount(this.piglin.getUUID(), this.player.getUUID());
            return count > 0 ? count : 5;
         }
      }

      return 5;
   }

   public int getTrustHalfUnits() {
      int raw = this.tradeData.get(DATA_TRUST);
      return raw > 0 ? (raw - 1) / 2 : -1;
   }

   public int getTrustQuarterUnits() {
      int raw = this.tradeData.get(DATA_TRUST);
      return raw > 0 ? raw - 1 : -1;
   }

   public int getRestockSeconds() {
      return Math.max(0, this.tradeData.get(DATA_RESTOCK_SECONDS));
   }

   private int countActiveOffers(ServerLevel level) {
      PiglinTradeData data = PiglinTradeData.get(level);
      PiglinTradeData.TradeData[] offers = data.getTrades(this.piglin.getUUID(), this.player.getUUID());
      int count = 0;

      for(int i = 0; i < offers.length; ++i) {
         if (offers[i] != null) {
            ++count;
         }
      }

      return count;
   }

   private boolean isFullySoldOut() {
      if (this.piglin != null && this.player != null) {
         Level var2 = this.piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            PiglinTradeData var6 = PiglinTradeData.get(level);
            boolean anyOffer = false;

            for(int i = 0; i < 7; ++i) {
               PiglinTradeData.TradeData trade = var6.getTrade(this.piglin.getUUID(), this.player.getUUID(), i);
               if (trade != null) {
                  anyOffer = true;
                  if (trade.canPurchase()) {
                     return false;
                  }
               }
            }

            return anyOffer;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void recordSoldOut() {
      if (this.piglin != null) {
         Level var2 = this.piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            PiglinTradeData data = PiglinTradeData.get(level);
            data.markSoldOut(this.piglin.getUUID(), level.getGameTime());
         }
      }
   }

   private void clearTradeData() {
      for(int i = 0; i < 9; ++i) {
         this.tradeData.set(i, 0);
      }

      this.tradeData.set(10, 0);
      this.tradeData.set(DATA_RARITY, 0);
      this.tradeData.set(DATA_LIST_PRICE, 0);
      this.barterContainer.setItem(RESULT_SLOT, ItemStack.EMPTY);
   }

   public boolean hasTrade() {
      return this.tradeData.get(0) != 0;
   }

   public int getPrice() {
      return this.tradeData.get(1);
   }

   public int getBasePrice() {
      return this.tradeData.get(10);
   }

   public int getListPrice() {
      return this.tradeData.get(DATA_LIST_PRICE);
   }

   public int getRarityOrdinal() {
      return this.tradeData.get(DATA_RARITY);
   }

   public int getNewPrice() {
      return this.tradeData.get(5);
   }

   public boolean isPriceRaised() {
      return this.tradeData.get(6) != 0;
   }

   public PiglinBarterRefuse getRefusedReason() {
      return PiglinBarterRefuse.byOrdinal(this.tradeData.get(7));
   }

   public PiglinBarterReaction getReaction() {
      return PiglinBarterReaction.byOrdinal(this.tradeData.get(8));
   }

   public int getPurchaseLimit() {
      return this.tradeData.get(3);
   }

   public int getPurchases() {
      return this.tradeData.get(4);
   }

   public int getRemaining() {
      return Math.max(0, this.getPurchaseLimit() - this.getPurchases());
   }

   private int getGoldCount() {
      return this.getGoldCount(0) + this.getGoldCount(1);
   }

   private boolean hasAnyGoldAvailable() {
      if (this.getGoldCount() > 0) {
         return true;
      } else {
         for(int i = 0; i < this.player.getInventory().getContainerSize(); ++i) {
            ItemStack stack = this.player.getInventory().getItem(i);
            if (stack.is(Items.GOLD_INGOT) && !stack.isEmpty()) {
               return true;
            }
         }

         return false;
      }
   }

   private int getGoldCount(int slot) {
      ItemStack stack = this.barterContainer.getItem(slot);
      return !stack.isEmpty() && stack.is(Items.GOLD_INGOT) ? stack.getCount() : 0;
   }

   public void updateResult() {
      if (this.piglin != null) {
         PiglinTradeData.TradeData trade = PiglinTrading.getTrade(this.piglin, this.player, this.currentPage);
         if (trade != null && trade.canPurchase()) {
            PiglinTradeReward reward = findReward(trade.getRewardId());
            if (reward == null) {
               this.barterContainer.setItem(RESULT_SLOT, ItemStack.EMPTY);
            } else {
               ItemStack result = PiglinTradeItemFactory.createReward((ServerLevel)this.player.level(), reward, trade.getAmount());
               this.barterContainer.setItem(RESULT_SLOT, result);
            }
         } else {
            this.barterContainer.setItem(RESULT_SLOT, ItemStack.EMPTY);
         }
         PiglinBarterAnimationState.updateGui(
               this.piglin,
               this.currentPage,
               this.getPageCount(),
               this.getPrice(),
               this.barterContainer.getItem(RESULT_SLOT)
         );
      }
   }

   public static PiglinTradeReward findReward(String id) {
      if (id != null && !id.isEmpty()) {
         for(PiglinTradeReward reward : PiglinTradeRandomizer.getRewards()) {
            if (reward != null && createRewardId(reward).equals(id)) {
               return reward;
            }
         }

         if (id.equals("silent_blade")) {
            for(PiglinTradeReward reward : PiglinTradeRandomizer.getRewards()) {
               if (reward != null && reward.isSilentBlade()) {
                  return reward;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static String createRewardId(PiglinTradeReward reward) {
      if (reward == null) {
         return "";
      } else if (reward.isSilentBlade()) {
         return "silent_blade|" + reward.getType().name();
      } else if (reward.getItem() == null) {
         return "";
      } else {
         String var10000 = BuiltInRegistries.ITEM.getKey(reward.getItem()).toString();
         return var10000 + "|" + reward.getType().name();
      }
   }

   private void attemptTrade(boolean quickMove) {
      if (this.piglin != null && this.player.containerMenu == this && this.piglin.isAlive()) {
         this.clearRewardDiscovery();
         if (!PiglinUtil.hasPiglinGoldProtection(this.player)) {
            this.refuse(this.hasAnyGoldAvailable() ? PiglinBarterRefuse.ARMOR_REQUIRED : PiglinBarterRefuse.NO_GOLD, (PiglinTradeData.TradeData)null);
         } else if (!PiglinTrading.isRestockCurrent(this.piglin, this.player, this.openedRestockAt)) {
            this.refuse(PiglinBarterRefuse.TRADE_UNAVAILABLE, (PiglinTradeData.TradeData)null);
         } else {
            BarterData session = null;
            boolean discountActive = false;
            Level var6 = this.piglin.level();
            if (var6 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var6;
               session = BarterServerLogic.getSession(this.piglin, this.player);
               if (session != null) {
                  discountActive = session.isDiscountActive();
               }
            }

            PiglinTradeData.TradeData trade = PiglinTrading.getTrade(this.piglin, this.player, this.currentPage);
            if (trade == null) {
               this.refuse(PiglinBarterRefuse.NOTHING_TO_TAKE, trade);
            } else {
               trade.clearUiState();
               this.saveTradeData(trade);
               boolean goldDeal = trade.getBasePrice() == PiglinTrading.GOLD_DEAL_PRICE;
               int price = trade.getBasePrice();
               if (price > 0) {
                  int trustQuarterUnits = PiglinTrust.getTrustQuarterUnits((ServerLevel)this.piglin.level(), this.player.getUUID());
                  PiglinTradeReward tradeReward = findReward(trade.getRewardId());
                  int effectiveBasePrice = getDiscountedBasePrice(price, tradeReward, trustQuarterUnits, discountActive);
                  int effectivePrice = effectiveBasePrice;
                  if (goldDeal) {
                     effectiveBasePrice = PiglinTrading.GOLD_DEAL_PRICE;
                     effectivePrice = PiglinTrading.GOLD_DEAL_PRICE;
                  }
                  if (trade.getSpamCooldown() > 0) {
                     trade.setRefusedReason(PiglinBarterRefuse.SPAM_WAIT.ordinal());
                     this.saveTradeData(trade);
                     this.refreshTradeData();
                     this.updateResult();
                  } else {
                     RandomSource random = this.piglin.level().getRandom();
                     boolean raisedPriceActive = trade.isRaisePending() && trustQuarterUnits >= 80 && !goldDeal;
                     if (raisedPriceActive) {
                        int raised = trade.getRaisedPrice();
                        int effectiveRaised = getDiscountedPrice(
                                raised, trade.getBasePrice(), tradeReward, trustQuarterUnits, discountActive);
                        if (this.getGoldCount() < effectiveRaised) {
                           trade.setSpamCooldown(20);
                           this.saveTradeData(trade);
                           this.refuse(PiglinBarterRefuse.NOT_ENOUGH_GOLD, trade);

                        } else if (!PiglinTrading.canPurchase(this.piglin, this.player, this.currentPage)) {
                           this.refuse(PiglinBarterRefuse.REWARD_CLAIMED, trade);
                        } else {
                           PiglinTradeReward reward = findReward(trade.getRewardId());
                           if (reward == null) {
                              this.refuse(PiglinBarterRefuse.TRADE_UNAVAILABLE, trade);
                           } else if (quickMove) {
                              this.attemptBulkTrade(trade, reward, effectiveRaised, discountActive, discountActive ? 0 : Math.max(0, effectiveRaised - effectivePrice));
                              return;
                           } else {
                              ItemStack result = PiglinTradeItemFactory.createReward((ServerLevel)this.player.level(), reward, trade.getAmount());
                              if (result.isEmpty()) {
                                 this.refuse(PiglinBarterRefuse.SPECIAL_CONDITION, trade);
                              } else {
                                 PiglinBarterRefuse deliveryFailure = this.getDeliveryFailure(result, quickMove);
                                 if (deliveryFailure != PiglinBarterRefuse.NONE) {
                                    this.refuse(deliveryFailure, trade);
                                 } else {
                                    boolean purchased = PiglinTrading.purchase(this.piglin, this.player, this.currentPage);
                                    if (!purchased) {
                                       this.refreshTradeData();
                                       this.updateResult();
                                    } else {
                                       int goldMissing = this.removeGold(effectiveRaised);
                                       if (goldMissing > 0) {
                                          PiglinTrading.rollbackPurchase(this.piglin, this.player, this.currentPage);
                                          int removed = effectiveRaised - goldMissing;
                                          if (removed > 0) {
                                             this.giveReward(new ItemStack(Items.GOLD_INGOT, removed));
                                          }
                                          this.refreshTradeData();
                                          this.updateResult();
                                          this.tradeData.set(8, PiglinBarterReaction.GOLD_RETURNED.ordinal());
                                          trade.clearRaise();
                                          this.saveTradeData(trade);
                                          return;
                                       }
                                       trade.clearRaise();
                                       trade.resetSpam();
                                       trade.setReaction(getSuccessReaction(reward).ordinal());
                                       this.saveTradeData(trade);
                                       this.awardOhShiny();
                                       this.deliverReward(result, quickMove);
                                       PiglinTrading.start(this.piglin, this.player);
                                       if (goldDeal) {
                                          PiglinTrading.revertGoldDeals(this.piglin, this.player, this.currentPage);
                                       }
                                       Level var20 = this.piglin.level();
                                       if (var20 instanceof ServerLevel) {
                                          ServerLevel level = (ServerLevel)var20;
                                          Player var35 = this.player;
                                          if (var35 instanceof ServerPlayer) {
                                             ServerPlayer serverPlayer = (ServerPlayer)var35;
                                             BarterPurchaseHandler.recordBasePurchase(level, serverPlayer, this.piglin, reward, 1, trade.getAmount(), effectiveRaised < raised, Math.max(0, effectiveRaised - effectivePrice), effectiveRaised, this.currentPage >= this.getBaseOfferCount());
                                          }
                                       }

                                       if (this.isFullySoldOut()) {
                                          this.recordSoldOut();
                                          trade.setReaction(PiglinBarterReaction.NOTHING_LEFT.ordinal());
                                          this.saveTradeData(trade);
                                       }

                                       this.refreshTradeData();
                                       this.updateResult();
                                    }
                                 }
                              }
                           }
                        }
                     } else if (!trade.canPurchase()) {
                        this.refuse(PiglinBarterRefuse.REWARD_CLAIMED, trade);
                     } else {
                        PiglinTradeReward reward = findReward(trade.getRewardId());
                        if (reward == null) {
                           this.refuse(PiglinBarterRefuse.TRADE_UNAVAILABLE, trade);
                        } else if (this.getGoldCount() < effectivePrice) {
                           trade.setSpamCooldown(20);
                           this.saveTradeData(trade);
                           this.refuse(PiglinBarterRefuse.NOT_ENOUGH_GOLD, trade);

                        } else if (!quickMove && !discountActive && !goldDeal && trustQuarterUnits >= 80 && random.nextDouble() < 0.05) {
                           int delta = reward.getRarity().getRandomRaise(random, price);
                           trade.setRaisedPrice(price + delta);
                           trade.setReaction(PiglinBarterReaction.PRICE_RAISE.ordinal());
                           this.saveTradeData(trade);
                           this.refreshTradeData();
                           this.updateResult();
                        } else if (quickMove) {
                           this.attemptBulkTrade(trade, reward, effectivePrice, discountActive, 0);
                           return;
                        } else {
                           ItemStack result = PiglinTradeItemFactory.createReward((ServerLevel)this.player.level(), reward, trade.getAmount());
                           if (!result.isEmpty()) {
                              PiglinBarterRefuse deliveryFailure = this.getDeliveryFailure(result, quickMove);
                              if (deliveryFailure != PiglinBarterRefuse.NONE) {
                                 this.refuse(deliveryFailure, trade);
                              } else if (!PiglinTrading.canPurchase(this.piglin, this.player, this.currentPage)) {
                                 this.refuse(PiglinBarterRefuse.REWARD_CLAIMED, trade);
                              } else {
                                 boolean purchased = PiglinTrading.purchase(this.piglin, this.player, this.currentPage);
                                 if (!purchased) {
                                    this.refreshTradeData();
                                    this.updateResult();
                                 } else {
                                    int goldMissing = this.removeGold(effectivePrice);
                                    if (goldMissing > 0) {
                                       PiglinTrading.rollbackPurchase(this.piglin, this.player, this.currentPage);
                                       int removed = effectivePrice - goldMissing;
                                       if (removed > 0) {
                                          this.giveReward(new ItemStack(Items.GOLD_INGOT, removed));
                                       }
                                       this.refreshTradeData();
                                       this.updateResult();
                                       this.tradeData.set(8, PiglinBarterReaction.GOLD_RETURNED.ordinal());
                                       return;
                                    }
                                    trade.resetSpam();
                                    trade.setReaction(getSuccessReaction(reward).ordinal());
                                    this.saveTradeData(trade);
                                    this.awardOhShiny();
                                    this.deliverReward(result, quickMove);
                                    PiglinTrading.start(this.piglin, this.player);
                                    if (goldDeal) {
                                       PiglinTrading.revertGoldDeals(this.piglin, this.player, this.currentPage);
                                    }
                                    Level goldReturned = this.piglin.level();
                                    if (goldReturned instanceof ServerLevel) {
                                       ServerLevel level = (ServerLevel)goldReturned;
                                       Player menuPlayer = this.player;
                                       if (menuPlayer instanceof ServerPlayer) {
                                          ServerPlayer serverPlayer = (ServerPlayer)menuPlayer;
                                          BarterPurchaseHandler.recordBasePurchase(level, serverPlayer, this.piglin, reward, 1, trade.getAmount(), effectivePrice < price, 0, effectivePrice, this.currentPage >= this.getBaseOfferCount());
                                       }
                                    }

                                    if (this.isFullySoldOut()) {
                                       this.recordSoldOut();
                                       trade.setReaction(PiglinBarterReaction.NOTHING_LEFT.ordinal());
                                       this.saveTradeData(trade);
                                    }

                                    this.refreshTradeData();
                                    this.updateResult();
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void attemptBulkTrade(PiglinTradeData.TradeData trade, PiglinTradeReward reward, int unitPrice, boolean discountActive, int raisePaidPerUnit) {
      ItemStack result = PiglinTradeItemFactory.createReward((ServerLevel)this.player.level(), reward, trade.getAmount());
      if (result.isEmpty()) {
         this.refuse(PiglinBarterRefuse.SPECIAL_CONDITION, trade);
         return;
      }
      int capacity = this.getBulkInventoryCapacity(result);
      if (capacity <= 0) {
         this.refuse(PiglinBarterRefuse.INVENTORY_FULL, trade);
         return;
      }
      int quantity = Math.min(trade.getRemaining(), Math.min(capacity, this.getGoldCount() / Math.max(1, unitPrice)));
      if (quantity <= 0) {
         this.refuse(PiglinBarterRefuse.NOT_ENOUGH_GOLD, trade);
         return;
      }
      int totalPrice = unitPrice * quantity;
      if (!PiglinTrading.purchase(this.piglin, this.player, this.currentPage, quantity)) {
         this.refreshTradeData();
         this.updateResult();
         return;
      }
      int goldMissing = this.removeGold(totalPrice);
      if (goldMissing > 0) {
         PiglinTrading.rollbackPurchases(this.piglin, this.player, this.currentPage, quantity);
         this.refundGold(totalPrice - goldMissing);
         this.refreshTradeData();
         this.updateResult();
         this.tradeData.set(8, PiglinBarterReaction.GOLD_RETURNED.ordinal());
         return;
      }

      ItemStack delivery = result.copy();
      delivery.setCount(result.getCount() * quantity);
      ItemStack remainder = delivery.copy();
      this.player.getInventory().add(remainder);
      int deliveredPurchases = (delivery.getCount() - remainder.getCount()) / result.getCount();
      if (deliveredPurchases < quantity) {
         int undelivered = quantity - deliveredPurchases;
         PiglinTrading.rollbackPurchases(this.piglin, this.player, this.currentPage, undelivered);
         this.refundGold(unitPrice * undelivered);
         quantity = deliveredPurchases;
      }
      if (quantity <= 0) {
         this.refuse(PiglinBarterRefuse.INVENTORY_FULL, trade);
         return;
      }

      trade.clearRaise();
      trade.resetSpam();
      trade.setReaction(getSuccessReaction(reward).ordinal());
      this.saveTradeData(trade);
      this.awardOhShiny();
      PiglinTrading.start(this.piglin, this.player);
      if (trade.getBasePrice() == PiglinTrading.GOLD_DEAL_PRICE) {
         PiglinTrading.revertGoldDeals(this.piglin, this.player, this.currentPage);
      }
      if (this.piglin.level() instanceof ServerLevel level && this.player instanceof ServerPlayer serverPlayer) {
         BarterPurchaseHandler.recordBasePurchase(level, serverPlayer, this.piglin, reward, quantity, trade.getAmount(), unitPrice < trade.getBasePrice(), raisePaidPerUnit, unitPrice, this.currentPage >= this.getBaseOfferCount());
      }
      if (this.isFullySoldOut()) {
         this.recordSoldOut();
         trade.setReaction(PiglinBarterReaction.NOTHING_LEFT.ordinal());
         this.saveTradeData(trade);
      }
      this.refreshTradeData();
      this.updateResult();
   }

   private int getBulkInventoryCapacity(ItemStack reward) {
      long capacity = 0L;
      Inventory inventory = this.player.getInventory();
      int stackLimit = Math.min(reward.getMaxStackSize(), inventory.getMaxStackSize());

      for(int i = 0; i < Math.min(36, inventory.getContainerSize()); ++i) {
         ItemStack existing = inventory.getItem(i);
         if (existing.isEmpty()) {
            capacity += stackLimit;
         } else if (ItemStack.isSameItemSameComponents(existing, reward)) {
            capacity += Math.max(0, Math.min(existing.getMaxStackSize(), inventory.getMaxStackSize()) - existing.getCount());
         }
      }

      return (int)Math.min(2147483647L, capacity / Math.max(1, reward.getCount()));
   }

   private void refundGold(int amount) {
      int remaining = amount;
      for(int slot = 0; slot < GOLD_SLOT_COUNT && remaining > 0; ++slot) {
         ItemStack stack = this.barterContainer.getItem(slot);
         if (stack.isEmpty()) {
            stack = new ItemStack(Items.GOLD_INGOT);
            this.barterContainer.setItem(slot, stack);
         }
         int refunded = Math.min(remaining, stack.getMaxStackSize() - stack.getCount());
         stack.grow(refunded);
         remaining -= refunded;
         this.barterContainer.setItem(slot, stack);
      }
      if (remaining > 0) {
         this.giveReward(new ItemStack(Items.GOLD_INGOT, remaining));
      }
   }

   private void refuse(PiglinBarterRefuse reason, PiglinTradeData.TradeData trade) {
      if (trade != null) {
         trade.setRefusedReason(reason.ordinal());
         trade.setReaction(PiglinBarterReaction.REFUSE.ordinal());
         this.saveTradeData(trade);
      }

      this.refreshTradeData();
      this.updateResult();
      this.tradeData.set(7, reason.ordinal());
      this.tradeData.set(8, PiglinBarterReaction.REFUSE.ordinal());
   }

   private void saveTradeData(PiglinTradeData.TradeData trade) {
      if (this.piglin != null) {
         Level var3 = this.piglin.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            PiglinTradeData.get(level).setTrade(this.piglin.getUUID(), this.player.getUUID(), this.currentPage, trade);
         }
      }
   }

   private void clearTransientTradeState() {
      if (this.piglin != null && this.piglin.level() instanceof ServerLevel level) {
         PiglinTradeData data = PiglinTradeData.get(level);
         for(int i = 0; i < PAGE_COUNT; ++i) {
            PiglinTradeData.TradeData trade = data.getTrade(this.piglin.getUUID(), this.player.getUUID(), i);
            if (trade != null) {
               trade.clearRaise();
               trade.resetSpam();
               trade.clearUiState();
               data.setTrade(this.piglin.getUUID(), this.player.getUUID(), i, trade);
            }
         }
      }
   }

   private static volatile AdvancementHolder ohShinyAdvancement;

   private void awardOhShiny() {
      Player var2 = this.player;
      if (var2 instanceof ServerPlayer serverPlayer) {
         AdvancementHolder advancement = ohShinyAdvancement;
         if (advancement == null) {
            advancement = serverPlayer.level().getServer().getAdvancements().get(Identifier.tryBuild("minecraft", "nether/distract_piglin"));
            ohShinyAdvancement = advancement;
         }
         if (advancement != null
                 && !serverPlayer.getAdvancements().getOrStartProgress(advancement).isDone()) {
            serverPlayer.getAdvancements().award(advancement, "distract_piglin_directly");
         }
      }
   }

   private int removeGold(int amount) {
      return this.removeGoldFromSlot(1, this.removeGoldFromSlot(0, amount));
   }

   private int removeGoldFromSlot(int slot, int amount) {
      if (amount <= 0) {
         return 0;
      } else {
         ItemStack stack = this.barterContainer.getItem(slot);
         if (!stack.isEmpty() && stack.is(Items.GOLD_INGOT)) {
            int removed = Math.min(amount, stack.getCount());
            stack.shrink(removed);
            if (stack.isEmpty()) {
               this.barterContainer.setItem(slot, ItemStack.EMPTY);
            }

            return amount - removed;
         } else {
            return amount;
         }
      }
   }

   private boolean giveReward(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else if (this.player.getInventory().add(stack)) {
         return true;
      } else {
         return this.player.drop(stack, false, Prediction.PREDICTED) != null;
      }
   }

   private PiglinBarterRefuse getDeliveryFailure(ItemStack reward, boolean quickMove) {
      if (quickMove) {
         int remaining = reward.getCount();
         Inventory inventory = this.player.getInventory();

         for(int i = 0; i < Math.min(36, inventory.getContainerSize()); ++i) {
            ItemStack existing = inventory.getItem(i);
            if (existing.isEmpty()) {
               remaining -= Math.min(reward.getMaxStackSize(), inventory.getMaxStackSize());
            } else if (ItemStack.isSameItemSameComponents(existing, reward)) {
               remaining -= Math.max(0, Math.min(existing.getMaxStackSize(), inventory.getMaxStackSize()) - existing.getCount());
            }

            if (remaining <= 0) {
               return PiglinBarterRefuse.NONE;
            }
         }

         return PiglinBarterRefuse.INVENTORY_FULL;
      } else {
         ItemStack carried = this.getCarried();
         if (carried.isEmpty()) {
            return PiglinBarterRefuse.NONE;
         } else {
            return ItemStack.isSameItemSameComponents(carried, reward) && carried.getCount() + reward.getCount() <= Math.min(carried.getMaxStackSize(), reward.getMaxStackSize()) ? PiglinBarterRefuse.NONE : PiglinBarterRefuse.CURSOR_BLOCKED;
         }
      }
   }

   private void deliverReward(ItemStack reward, boolean quickMove) {
      if (quickMove) {
         ItemStack remainder = reward.copy();
         if (!this.player.getInventory().add(remainder)) {
            this.player.drop(remainder, false, Prediction.PREDICTED);
         }

      } else {
         ItemStack carried = this.getCarried();
         if (carried.isEmpty()) {
            this.setCarried(reward.copy());
         } else {
            if (ItemStack.isSameItemSameComponents(carried, reward)) {
               carried.grow(reward.getCount());
               this.setCarried(carried);
            }

         }
      }
   }

   public record SellEntry(Item item, String key, int min, int max) {
   }

   public static final List<SellEntry> SELL_TABLE = List.of(
           new SellEntry(Items.COAL, "coal", 4, 6),
           new SellEntry(Items.RAW_COPPER, "copper", 9, 11),
           new SellEntry(Items.RAW_IRON, "iron", 1, 2),
           new SellEntry(Items.LAPIS_LAZULI, "lapis", 5, 7),
           new SellEntry(Items.REDSTONE, "redstone", 9, 11),
           new SellEntry(Items.QUARTZ, "quartz", 14, 18),
           new SellEntry(Items.EMERALD, "emerald", 1, 3),
           new SellEntry(Items.DIAMOND, "diamond", 1, 1)
   );

   public boolean isSellModeActive() {
      return this.tradeData.get(DATA_SELL_MODE) != 0;
   }

   public int getSellPage() {
      int page = this.tradeData.get(DATA_SELL_PAGE);
      if (page < 0 || page >= SELL_TABLE.size()) {
         return 0;
      }
      return page;
   }

   public int getSellCost(int page) {
      page = Math.max(0, Math.min(SELL_TABLE.size() - 1, page));
      SellEntry entry = SELL_TABLE.get(page);
      int cost = this.tradeData.get(DATA_SELL_COST_BASE + page);
      if (cost < entry.min() || cost > entry.max()) {
         return entry.min();
      }
      return cost;
   }

   private void rollSellCosts() {
      if (this.player.level().isClientSide() || this.piglin == null) {
         return;
      }
      if (!(this.player.level() instanceof ServerLevel level)) {
         return;
      }
      PiglinTradeData data = PiglinTradeData.get(level);
      long deadline = data.getRestockDeadline(this.piglin.getUUID());
      long[] stored = deadline > 0L ? data.getSellRoll(this.piglin.getUUID(), deadline) : null;
      int count = SELL_TABLE.size();
      int[] costs = new int[count];
      int[] lefts = new int[count];
      if (stored == null) {
         RandomSource random = this.player.level().getRandom();
         for (int i = 0; i < count; i++) {
            SellEntry entry = SELL_TABLE.get(i);
            costs[i] = entry.min() + random.nextInt(entry.max() - entry.min() + 1);
            lefts[i] = SELL_LIMIT_MIN + random.nextInt(SELL_LIMIT_MAX - SELL_LIMIT_MIN + 1);
         }
         if (deadline > 0L) {
            data.putSellRoll(this.piglin.getUUID(), deadline, costs, lefts);
         }
      } else {
         for (int i = 0; i < count; i++) {
            SellEntry entry = SELL_TABLE.get(i);
            costs[i] = (int) stored[1 + i];
            lefts[i] = (int) stored[9 + i];
            if (costs[i] < entry.min() || costs[i] > entry.max()) {
               costs[i] = entry.min();
            }
            if (lefts[i] < 0 || lefts[i] > SELL_LIMIT_MAX) {
               lefts[i] = 0;
            }
         }
      }
      for (int i = 0; i < count; i++) {
         this.tradeData.set(DATA_SELL_COST_BASE + i, costs[i]);
         this.tradeData.set(DATA_SELL_LEFT_BASE + i, lefts[i]);
      }
   }

   public int getSellLeft(int page) {
      page = Math.max(0, Math.min(SELL_TABLE.size() - 1, page));
      int left = this.tradeData.get(DATA_SELL_LEFT_BASE + page);
      if (left < 0 || left > SELL_LIMIT_MAX) {
         return 0;
      }
      return left;
   }

   public void setSellPage(int page) {
      if (page < 0 || page >= SELL_TABLE.size()) {
         page = 0;
      }
      if (this.tradeData.get(DATA_SELL_PAGE) == page) {
         return;
      }
      this.tradeData.set(DATA_SELL_PAGE, page);
      PiglinBarterSlots.sellInputFilter = SELL_TABLE.get(page).item();
      if (!this.player.level().isClientSide()) {

         this.returnSlot(SELL_INPUT_SLOT, this.player);
         this.updateSellOutput();
         this.broadcastChanges();
      }
   }

   public void setSellMode(boolean sellMode) {
      if (this.isSellModeActive() == sellMode) {
         return;
      }
      this.tradeData.set(DATA_SELL_MODE, sellMode ? 1 : 0);
      if (sellMode) {
         PiglinBarterSlots.sellInputFilter = SELL_TABLE.get(this.getSellPage()).item();
      } else {
         this.returnSlot(SELL_INPUT_SLOT, this.player);
         this.barterContainer.setItem(SELL_OUTPUT_SLOT, ItemStack.EMPTY);
         PiglinBarterSlots.sellInputFilter = null;
      }
      this.broadcastChanges();
   }

   private void updateSellOutput() {
      SellEntry entry = SELL_TABLE.get(this.getSellPage());
      ItemStack input = this.barterContainer.getItem(SELL_INPUT_SLOT);
      if (!input.isEmpty() && input.is(entry.item())
              && input.getCount() >= this.getSellCost(this.getSellPage())
              && this.getSellLeft(this.getSellPage()) > 0
              && !this.player.level().isClientSide()) {
         this.barterContainer.setItem(SELL_OUTPUT_SLOT, new ItemStack(Items.GOLD_INGOT, 1));
      } else {
         this.barterContainer.setItem(SELL_OUTPUT_SLOT, ItemStack.EMPTY);
      }
   }

   private void attemptSellTrade(boolean quickMove) {
      if (this.piglin == null || !this.piglin.isAlive() || this.player.containerMenu != this) {
         return;
      }
      SellEntry entry = SELL_TABLE.get(this.getSellPage());
      ItemStack input = this.barterContainer.getItem(SELL_INPUT_SLOT);
      if (input.isEmpty() || !input.is(entry.item())) {
         return;
      }
      int required = this.getSellCost(this.getSellPage());
      int left = this.getSellLeft(this.getSellPage());
      if (input.getCount() < required) {
         return;
      }
      if (left <= 0) {
         this.tradeData.set(DATA_REFUSED, PiglinBarterRefuse.SELL_LIMIT.ordinal());
         this.broadcastChanges();
         return;
      }

      int deals = 1;
      if (quickMove) {
         deals = Math.min(left, input.getCount() / required);
      }
      if (deals <= 0) {
         return;
      }

      input.shrink(required * deals);
      if (input.isEmpty()) {
         this.barterContainer.setItem(SELL_INPUT_SLOT, ItemStack.EMPTY);
      } else {
         this.barterContainer.setItem(SELL_INPUT_SLOT, input);
      }
      this.tradeData.set(DATA_SELL_LEFT_BASE + this.getSellPage(), left - deals);
      this.tradeData.set(DATA_REFUSED, PiglinBarterRefuse.NONE.ordinal());
      this.updateSellOutput();
      this.awardOhShiny();
      if (this.player instanceof ServerPlayer serverPlayer) {
         boolean goldSaveGranted = PiglinTrust.recordSale(serverPlayer, entry.item(), deals);
         BarterServerLogic.syncTrustChange(serverPlayer,
                 goldSaveGranted ? PiglinBarterReaction.GOLD_SAVE_GRANTED : PiglinBarterReaction.TRUST_CHANGED);
      }
      this.deliverReward(new ItemStack(Items.GOLD_INGOT, deals), quickMove);
      this.broadcastChanges();
   }

   private boolean moveToSellInput(ItemStack source) {
      ItemStack target = this.barterContainer.getItem(SELL_INPUT_SLOT);
      if (target.isEmpty()) {
         ItemStack moved = source.split(Math.min(source.getCount(), source.getMaxStackSize()));
         this.barterContainer.setItem(SELL_INPUT_SLOT, moved);
         this.updateSellOutput();
         return !moved.isEmpty();
      }
      if (!ItemStack.isSameItemSameComponents(target, source)) {
         return false;
      }
      int space = target.getMaxStackSize() - target.getCount();
      int amount = Math.min(source.getCount(), space);
      if (amount <= 0) {
         return false;
      }
      target.grow(amount);
      source.shrink(amount);
      this.barterContainer.setItem(SELL_INPUT_SLOT, target);
      this.updateSellOutput();
      return true;
   }

   public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
      if (slotId == RESULT_SLOT) {
         if (clickType == ContainerInput.PICKUP && button == 0) {
            this.attemptTrade(false);
         }

         if (clickType == ContainerInput.QUICK_MOVE) {
            this.attemptTrade(true);
         }

      } else if (this.isSellModeActive() && slotId == SELL_OUTPUT_SLOT) {
         if (clickType == ContainerInput.PICKUP && button == 0) {
            this.attemptSellTrade(false);
         } else if (clickType == ContainerInput.QUICK_MOVE) {
            this.attemptSellTrade(true);
         }

      } else {
         super.clicked(slotId, button, clickType, player);
         if (this.isSellModeActive() && slotId == SELL_INPUT_SLOT) {
            this.updateSellOutput();
         } else if (slotId < GOLD_SLOT_COUNT) {
            this.updateResult();
         }

      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      if (this.isSellModeActive() && index == SELL_OUTPUT_SLOT) {
         this.attemptSellTrade(true);
         return ItemStack.EMPTY;
      } else if (this.isSellModeActive() && index == SELL_INPUT_SLOT) {
         ItemStack stack = this.barterContainer.getItem(SELL_INPUT_SLOT);
         if (stack.isEmpty()) {
            return ItemStack.EMPTY;
         }
         ItemStack copy = stack.copy();
         if (!player.getInventory().add(stack)) {
            return ItemStack.EMPTY;
         }
         this.barterContainer.setItem(SELL_INPUT_SLOT, ItemStack.EMPTY);
         this.updateSellOutput();
         return copy;
      } else if (index == RESULT_SLOT) {
         this.attemptTrade(true);
         return ItemStack.EMPTY;
      } else if (index < 0 || index >= this.slots.size()) {
         return ItemStack.EMPTY;
      } else if (index < CONTAINER_SIZE) {
         ItemStack stack = this.barterContainer.getItem(index);
         if (stack.isEmpty()) {
            return ItemStack.EMPTY;
         } else {
            ItemStack copy = stack.copy();
            if (!player.getInventory().add(stack)) {
               return ItemStack.EMPTY;
            } else {
               this.barterContainer.setItem(index, ItemStack.EMPTY);
               this.updateResult();
               return copy;
            }
         }
      } else {
         Slot slot = (Slot)this.slots.get(index);
         ItemStack source = slot.getItem();
         if (this.isSellModeActive()) {
            SellEntry entry = SELL_TABLE.get(this.getSellPage());
            if (!source.isEmpty() && source.is(entry.item())) {
               ItemStack original = source.copy();
               return !this.moveToSellInput(source) ? ItemStack.EMPTY : original;
            }
            return ItemStack.EMPTY;
         }
         if (!source.isEmpty() && source.is(Items.GOLD_INGOT)) {
            ItemStack original = source.copy();
            return !this.moveGold(source) ? ItemStack.EMPTY : original;
         } else {
            return ItemStack.EMPTY;
         }
      }
   }

   private boolean moveGold(ItemStack source) {
      if (!source.isEmpty() && source.is(Items.GOLD_INGOT)) {
         if (this.moveGoldToSlot(source, 0) || this.moveGoldToSlot(source, 1)) {
            this.updateResult();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean moveGoldToSlot(ItemStack source, int slot) {
      ItemStack target = this.barterContainer.getItem(slot);
      if (target.isEmpty()) {
         int amount = Math.min(source.getCount(), source.getMaxStackSize());
         ItemStack moved = source.split(amount);
         this.barterContainer.setItem(slot, moved);
         return !moved.isEmpty();
      } else if (!target.is(Items.GOLD_INGOT)) {
         return false;
      } else {
         int space = target.getMaxStackSize() - target.getCount();
         if (space <= 0) {
            return false;
         } else {
            int amount = Math.min(source.getCount(), space);
            target.grow(amount);
            source.shrink(amount);
            this.barterContainer.setItem(slot, target);
            return amount > 0;
         }
      }
   }

   public void removed(Player player) {
      super.removed(player);
      this.returnSlot(0, player);
      this.returnSlot(1, player);
      this.returnSlot(SELL_INPUT_SLOT, player);
      this.barterContainer.setItem(SELL_OUTPUT_SLOT, ItemStack.EMPTY);
      this.barterContainer.setItem(RESULT_SLOT, ItemStack.EMPTY);
      this.clearTransientTradeState();

      if (this.piglin != null) {
         PiglinBarterGuiSyncS2C.close(this.piglin);
         PiglinBarterAnimationState.close(this.piglin);
         PiglinTrading.stop(this.piglin);
         BarterServerLogic.removeSession(this.piglin, player);
      }

   }

   private void returnSlot(int slot, Player player) {
      ItemStack stack = this.barterContainer.getItem(slot);
      if (!stack.isEmpty()) {
         this.barterContainer.setItem(slot, ItemStack.EMPTY);
         if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.PREDICTED);
         }

      }
   }

   static int getPermanentDiscountAmount(PiglinTradeRarity rarity, double trust) {
      if (rarity == null) {
         return 0;
      }
      int wholeTrust = (int)Math.floor(trust);
      return switch (rarity) {
         case COMMON -> 0;
         case UNCOMMON -> wholeTrust >= 120 ? 2 : wholeTrust >= 60 ? 1 : 0;
         case RARE -> wholeTrust >= 140 ? 4 : wholeTrust >= 110 ? 3 : wholeTrust >= 80 ? 2 : wholeTrust >= 50 ? 1 : 0;
         case VERY_RARE -> wholeTrust >= 90 ? 4 : wholeTrust >= 50 ? 2 : 0;
         case SILENT_BLADE -> wholeTrust >= 140 ? 5 : wholeTrust >= 120 ? 4 : wholeTrust >= 90 ? 3 : wholeTrust >= 50 ? 2 : 0;
      };
   }

   static int getPermanentDiscountForOffer(
           int basePrice,
           PiglinTradeRarity rarity,
           double trust,
           boolean permanentDiscountExcluded
   ) {
      if (basePrice < 7 || rarity == null || permanentDiscountExcluded) {
         return 0;
      }
      int discount = getPermanentDiscountAmount(rarity, trust);
      return basePrice <= 9 ? Math.min(1, discount) : discount;
   }

   static boolean isRandomDiscountEligible(int basePrice) {
      return basePrice >= 7;
   }

   static int getDiscountedBasePrice(
           int basePrice,
           PiglinTradeReward reward,
           int trustQuarterUnits,
           boolean discountActive
   ) {
      return getDiscountedPrice(basePrice, basePrice, reward, trustQuarterUnits, discountActive);
   }

   private static int getDiscountedPrice(
           int price,
           int discountEligibilityBasePrice,
           PiglinTradeReward reward,
           int trustQuarterUnits,
           boolean discountActive
   ) {
      if (price <= 0) {
         return 0;
      }
      boolean permanentDiscountExcluded = reward != null
              && (reward.getType() == PiglinTradeReward.RewardType.FIRE_RESISTANCE
              || reward.getType() == PiglinTradeReward.RewardType.SPLASH_FIRE_RESISTANCE
              || reward.getItem() == Items.QUARTZ);
      int permanentDiscount = reward == null ? 0 : getPermanentDiscountForOffer(
              discountEligibilityBasePrice,
              reward.getRarity(),
              trustQuarterUnits / 4.0D,
              permanentDiscountExcluded
      );
      double discountedPrice = price - permanentDiscount;
      if (discountActive && isRandomDiscountEligible(discountEligibilityBasePrice)) {
         discountedPrice *= (100.0D - BarterServerLogic.DISCOUNT_PERCENT_TRUSTED) / 100.0D;
      }
      return Math.max(1, (int)Math.round(discountedPrice));
   }

   private static PiglinBarterReaction getSuccessReaction(PiglinTradeReward reward) {
      if (reward.isSilentBlade()) {
         return PiglinBarterReaction.SILENT_BLADE;
      } else if (reward.getRarity() == PiglinTradeRarity.VERY_RARE) {
         return PiglinBarterReaction.VERY_RARE_REWARD;
      } else {
         return reward.getRarity() == PiglinTradeRarity.RARE ? PiglinBarterReaction.RARE_REWARD : PiglinBarterReaction.SUCCESS;
      }
   }

   static int getEffectivePrice(PiglinTradeData.TradeData trade, int trustHalfUnits, boolean discountActive) {
      return getEffectivePriceQuarterUnits(trade, trustHalfUnits * 2, discountActive);
   }

   static int getEffectivePriceQuarterUnits(PiglinTradeData.TradeData trade, int trustQuarterUnits, boolean discountActive) {
      if (trade.getBasePrice() == PiglinTrading.GOLD_DEAL_PRICE) {
         return PiglinTrading.GOLD_DEAL_PRICE;
      }
      PiglinTradeReward reward = findReward(trade.getRewardId());
      int discountedBase = getDiscountedBasePrice(trade.getBasePrice(), reward, trustQuarterUnits, discountActive);
      return trade.isRaisePending() && trustQuarterUnits >= 80
              ? getDiscountedPrice(
                      trade.getRaisedPrice(), trade.getBasePrice(), reward, trustQuarterUnits, discountActive)
              : discountedBase;
   }

   public double getTrust() {
      if (this.piglin != null) {
         Level var2 = this.piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            return PiglinTrust.getTrust(level, this.player.getUUID());
         }
      }

      return (double)0.0F;
   }

   public int getTrustTier() {
      if (this.piglin != null) {
         Level var2 = this.piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            return PiglinTrust.getTrustTier(PiglinTrust.getTrust(level, this.player.getUUID()));
         }
      }

      return 0;
   }

   public Piglin getPiglin() {
      return this.piglin;
   }

   public void refreshForGlobalTrustChange(PiglinBarterReaction trustChangeReaction) {
      if (this.piglin != null) {
         Level var3 = this.piglin.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            BarterData session = BarterServerLogic.getSession(this.piglin, this.player);
            double trust = PiglinTrust.getTrust(level, this.player.getUUID());
            boolean removedSpecialOffers = PiglinTrading.removeUnavailableSpecialOffers(
                    PiglinTradeData.get(level),
                    this.piglin.getUUID(),
                    this.player.getUUID(),
                    trust
            );
            if (removedSpecialOffers) {
               PiglinTrading.start(this.piglin, this.player);
            }
            boolean discountWasActive = session != null && session.isDiscountActive();
            if (session != null) {
               boolean removedBonusSpecials = BarterServerLogic.filterUnavailableSpecialBonusOffers(
                       session, level, this.piglin, this.player, trust);
               if (removedBonusSpecials) {
                  PiglinTrading.createBonusTrades(level, this.piglin, this.player, session.getBonusRewardIds());
               }
               BarterServerLogic.refreshDiscountForTrust(session, trust);
            }

            this.refreshTradeData();
            this.updateResult();
            if (trustChangeReaction != null) {
               this.tradeData.set(8, session != null && !discountWasActive && session.isDiscountActive() ? PiglinBarterReaction.DISCOUNT_ACTIVATED.ordinal() : trustChangeReaction.ordinal());
            }

            return;
         }
      }

   }

   public boolean isDiscountActive() {
      if (this.displaySnapshot != null) {
         return this.displaySnapshot.discountActive();
      }

      if (this.piglin != null) {
         Level var2 = this.piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            BarterData data = BarterServerLogic.getSession(this.piglin, this.player);
            return data != null && data.isDiscountActive();
         }
      }

      return false;
   }

   public int getDiscountPercent() {
      if (this.displaySnapshot != null) {
         return this.displaySnapshot.discountPercent();
      }

      if (this.piglin != null) {
         Level var2 = this.piglin.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            BarterData data = BarterServerLogic.getSession(this.piglin, this.player);
            return data == null ? 0 : data.getDiscountPercent();
         }
      }

      return 0;
   }

   public boolean stillValid(Player player) {
      if (player.isAlive() && !PiglinTrust.hasPiglinCurse(player)) {
         if (this.piglin == null) {
            return true;
         } else if (!this.piglin.isAlive()) {
            return false;
         } else {
            return this.piglin.distanceToSqr(player) <= (double)64.0F;
         }
      } else {
         return false;
      }
   }
}
