package com.smartanimals.ai;

import com.smartanimals.client.GuiIcons;
import com.smartanimals.client.GuiTextCache;
import com.smartanimals.client.SmoothShapes;
import com.smartanimals.client.ToggleSwitchWidget;
import com.smartanimals.client.ClientContainerScreenCompat;
import com.smartanimals.client.ClientWidgetCompat;
import com.smartanimals.client.gui.BarterClientSession;
import com.smartanimals.client.render.PiglinBarterScreenAccess;
import com.smartanimals.network.MechanicsClient;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

abstract class PiglinBarterScreenBase extends ClientContainerScreenCompat<PiglinBarterMenu>
        implements PiglinBarterScreenAccess {

   private static final int PANEL_CORNER_RADIUS = 7;
   private static final int SLOT_CORNER_RADIUS = 4;
   private static final SpriteId LAVA_SPRITE = new SpriteId(
           TextureAtlas.LOCATION_BLOCKS,
           Identifier.fromNamespaceAndPath("minecraft", "block/lava_still")
   );
   PiglinBarterScreenBase(PiglinBarterMenu menu, Inventory inventory, Component title, int imageWidth, int imageHeight) {
      super(menu, inventory, title, imageWidth, imageHeight);
      this.lastReward = ItemStack.EMPTY;
      this.lastRewardRef = ItemStack.EMPTY;
      this.itemRollPage = -1;
      this.stockColorFrom = -9381767;
      this.stockColorTo = -9381767;
      this.stockKey = Long.MIN_VALUE;
      this.stockLine = "";
      this.lastListPrice = -1;
      this.lastPayPrice = -1;
      this.centeredFit = "";
      this.lastPlainPrice = -1;
      this.plainPriceText = "";
      this.pcOld = -1;
      this.pcNew = -1;
      this.pcOldText = "";
      this.pcNewText = "";
      this.pcDeltaText = "";
      this.infoPanelH = 37;
      this.introStartMs = Long.MIN_VALUE;
      this.pageSpinAt = Long.MIN_VALUE;
      this.lastSeenPage = -1;
      this.introChipKey = Long.MIN_VALUE;
      this.introChipText = "";
      this.introChipW = 40;
      this.titleWidth = -1;
      this.infoKey = Long.MIN_VALUE;
      this.infoTrust = "";
      this.infoPrice = "";
      this.infoDiscount = "";
      this.infoStatus = "";
      this.infoPriceColor = -9864;
      this.infoDiscountColor = -7506327;
      this.infoStatusColor = -9381767;
      this.infoFullTrust = "";
      this.infoFullPrice = "";
      this.infoFullDiscount = "";
      this.infoFullStatus = "";
      this.infoFullRestock = "";
      this.titleLabelX = -1000;
      this.titleLabelY = -1000;
      this.inventoryLabelX = -1000;
      this.inventoryLabelY = -1000;
   }

   protected boolean goldPickupEnabled() {
      return MechanicsClient.goldPickup();
   }

   protected boolean initRequestsSync() {
      return true;
   }

   protected boolean extractSlotHidden(Slot slot) {
      if (this.isSellSlot(slot)) {
         return !this.sellMode;
      }
      return this.sellMode && this.isTradeSlot(slot);
   }

   private boolean isSellSlot(Slot slot) {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      return slot == menu.getSlot(PiglinBarterMenu.SELL_INPUT_SLOT)
              || slot == menu.getSlot(PiglinBarterMenu.SELL_OUTPUT_SLOT);
   }

   private boolean isTradeSlot(Slot slot) {
      return slot == ((PiglinBarterMenu)this.menu).getSlot(0)
              || slot == ((PiglinBarterMenu)this.menu).getSlot(1)
              || slot == ((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT);
   }

   @Override
   public boolean shouldHideRewardSlot(Slot slot) {
      return this.itemRolling && slot == ((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT);
   }

   @Override
   public float rewardRollRotation() {
      long elapsed = Math.max(0L, this.animationNow - this.itemRollAt);
      return (float)(Math.PI * 2D * (double)(elapsed % ITEM_ROLL_MS) / (double)ITEM_ROLL_MS);
   }

   private boolean isPlayerGridSlot(Slot slot) {
      return slot.container instanceof Inventory;
   }

   @Override
   public int slotHighlightSize(Slot slot) {
      return this.isPlayerGridSlot(slot) ? 16 : 18;
   }

   @Override
   public int slotHighlightInset(Slot slot) {
      return this.isPlayerGridSlot(slot) ? 1 : 0;
   }

   @Override
   public int slotHighlightRadius(Slot slot) {
      return SLOT_CORNER_RADIUS;
   }

   @Override
   public boolean isInsideRoundedSlot(Slot slot, double mouseX, double mouseY) {
      if (this.isPlayerGridSlot(slot)) {
         return isInsideRoundedBounds(
                 mouseX,
                 mouseY,
                 this.leftPos + slot.x,
                 this.topPos + slot.y,
                 16,
                 16,
                 SLOT_CORNER_RADIUS
         );
      }
      return isInsideRoundedBounds(
              mouseX,
              mouseY,
              this.leftPos + slot.x - 1,
              this.topPos + slot.y - 1,
              18,
              18,
              SLOT_CORNER_RADIUS
      );
   }

   protected BarterDataSnapshot barterSnapshot() {
      return BarterClientSession.get().getSnapshot();
   }

   protected boolean discountActive(BarterDataSnapshot snapshot) {
      return snapshot != null && snapshot.discountActive;
   }

   protected int discountPercent(BarterDataSnapshot snapshot) {
      return snapshot == null ? 0 : snapshot.discountPercent;
   }

   protected void init() {
      super.init();
      this.previousButton = new PiglinArrowButton(this.leftPos + 25, this.topPos + 47, 6, (button) -> this.changePage(-1));
      this.nextButton = new PiglinArrowButton(this.leftPos + 220 - 45, this.topPos + 47, 8, (button) -> this.changePage(1));
      this.addRenderableWidget(this.previousButton);
      this.addRenderableWidget(this.nextButton);
      this.sellMode = ((PiglinBarterMenu)this.menu).isSellModeActive();
      this.sellScroll = 0;
      this.sellSelAnim = ((PiglinBarterMenu)this.menu).getSellPage();
      this.sellSelVel = 0.0F;
      this.sellScrollAnim = this.sellScroll;
      this.sellOpenAt = System.currentTimeMillis();
      this.sellLastSelected = (int)this.sellSelAnim;
      this.sellAnimLastMs = System.currentTimeMillis();
      this.sellSelChangedAt = 0L;
      PiglinBarterSlots.hideTradeSlots = this.sellMode;
      PiglinBarterSlots.sellSlotsActive = this.sellMode;
      PiglinBarterSlots.sellInputFilter = this.sellMode
              ? PiglinBarterMenu.SELL_TABLE.get(((PiglinBarterMenu)this.menu).getSellPage()).item()
              : null;
      this.sellModeButton = new PiglinModeButton(
              this.leftPos + 168, this.topPos + 11,
              Component.translatable("gui.smartanimals.piglin_barter.sell"),
              (button) -> this.setSellMode(true));
      this.buyModeButton = new PiglinModeButton(
              this.leftPos + 12, this.topPos + 11,
              Component.translatable("gui.smartanimals.piglin_barter.buy"),
              (button) -> this.setSellMode(false));
      this.addRenderableWidget(this.sellModeButton);
      this.addRenderableWidget(this.buyModeButton);
      this.updateTradeModeButtons();
      this.goldPickupSwitch = new ToggleSwitchWidget(this.leftPos + 166, this.topPos + 152, Component.translatable("gui.smartanimals.piglin_gold_pickup"), this::goldPickupEnabled, () -> MechanicsClient.setGoldPickup(true, !this.goldPickupEnabled()));
      this.goldPickupSwitch.setTooltip(Tooltip.create(Component.translatable("gui.smartanimals.piglin_gold_pickup_hint")));
      this.addRenderableWidget(this.goldPickupSwitch);
      if (this.initRequestsSync()) {
         MechanicsClient.request();
      }

      this.introStartMs = System.currentTimeMillis();
      this.pageSpinAt = Long.MIN_VALUE;
      this.lastSeenPage = -1;
      this.requestedPage = -1;
      this.introWasActive = false;
      this.introAcked = false;
      this.itemRollAt = this.introStartMs;
      this.itemRollPage = -1;
      this.itemRolling = false;
      this.revealAt = 0L;
      this.updateButtons();
   }

   protected void extractSlot(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY) {
      if (this.extractSlotHidden(slot)) {
         return;
      }

      if (slot != ((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT)) {
         this.extractParentSlot(g, slot, mouseX, mouseY);
      } else if (this.itemRolling) {
         this.renderRollingQuestionMark(g, slot);
      } else {
         float t = this.revealAt == 0L ? 1.0F : clamp01((float)(this.animationNow - this.revealAt) / 240.0F);
         if (t < 1.0F && !slot.getItem().isEmpty()) {
            float scale = 0.72F + 0.28F * easeOutBack(t);
            g.pose().pushMatrix();
            g.pose().translate((float)slot.x + 8.0F, (float)slot.y + 8.0F);
            g.pose().scale(scale, scale);
            g.pose().translate((float)(-slot.x) - 8.0F, (float)(-slot.y) - 8.0F);
            this.extractParentSlot(g, slot, mouseX, mouseY);
            g.pose().popMatrix();
         } else {
            this.extractParentSlot(g, slot, mouseX, mouseY);
         }

      }
   }

   void renderGoldPickupRow(GuiGraphicsExtractor g) {
      boolean covered = this.statsVis > 0.02F || this.statsOpen;
      ClientWidgetCompat.setVisible(this.goldPickupSwitch, !covered);
      this.goldPickupSwitch.active = !covered && MechanicsClient.canEdit();
      if (!covered) {
         int x = this.leftPos + 24;
         int y = this.topPos + 152;
         int width = 172;
         int height = 14;
         boolean hovered = this.goldPickupRowHit((double)this.lastMouseX, (double)this.lastMouseY);
         boolean enabled = this.goldPickupEnabled();
         SmoothShapes.roundedRect(g, x, y, width, height, 3, hovered ? -13622501 : -15594482);
         SmoothShapes.roundedOutline(g, x, y, width, height, 3, true, true, 1, 0xA34C4248);
         int textX = x + 5;
         int room = this.goldPickupSwitch.getX() - 5 - textX;
         Objects.requireNonNull(this.font);
         int textY = y + (height - 9) / 2;
         String label = GuiTextCache.localized("gui.smartanimals.piglin_gold_pickup");
         int labelColor = scaleAlpha(enabled ? -858414 : -9419491, 0.82F);
         g.text(this.font, this.fitLine(label, room), textX, textY, labelColor, false);
      }
   }

   void renderBarterInfo(GuiGraphicsExtractor g) {
      BarterDataSnapshot snapshot = this.barterSnapshot();
      int panelX = this.leftPos + 10;
      int panelY = this.topPos + 113;
      int panelWidth = 200;
      int baseHeight = 37;
      Objects.requireNonNull(this.font);
      int fullHeight = 5 * 9 + 7;
      long nowMs = System.currentTimeMillis();
      float dt = Math.min(0.05F, Math.max(0.0F, (float)(nowMs - this.statsLastMs) / 1000.0F));
      this.statsLastMs = nowMs;
      this.statsVis += ((this.statsOpen ? 1.0F : 0.0F) - this.statsVis) * Math.min(1.0F, dt * 10.0F);
      if (this.statsVis < 0.004F) {
         this.statsVis = this.statsOpen ? 0.004F : 0.0F;
      }

      int panelHeight = baseHeight + Math.round((float)(fullHeight - baseHeight) * this.statsVis);
      this.infoPanelH = panelHeight;
      boolean hovered = this.infoPanelHit((double)this.lastMouseX, (double)this.lastMouseY);
      float liftTarget = this.infoPanelPressed ? 2.0F : (hovered ? 0.8F : 0.0F);
      this.infoPanelLift += (liftTarget - this.infoPanelLift) * Math.min(1.0F, dt * 16.0F);
      int py = panelY - Math.round(this.infoPanelLift);
      SmoothShapes.dropShadow(g, panelX, panelY, panelWidth, panelHeight, 5, 3, 2, 0, 110);
      SmoothShapes.roundedRect(g, panelX, py, panelWidth, panelHeight, 5, 0xB817111A);
      this.drawPanelFrame(g, panelX, py, panelWidth, panelHeight);
      this.refreshInfoText(snapshot, panelWidth);
      int leftCol = panelX + 6;
      int rightCol = panelX + panelWidth - 6;
      int rowY = py + 5;
      int summaryAlpha = Math.round((1.0F - this.statsVis) * 255.0F);
      if (summaryAlpha > 3 && this.statsVis <= 0.02F) {
         int sa = summaryAlpha << 24;
         g.text(this.font, this.infoTrust, leftCol, rowY, sa | 16767352, false);
         g.text(this.font, this.infoPrice, leftCol, rowY + 10, sa | this.infoPriceColor & 16777215, false);
         g.text(this.font, this.infoDiscount, rightCol - this.infoWDiscount, rowY + 10, sa | this.infoDiscountColor & 16777215, false);
         g.text(this.font, this.infoStatus, leftCol, rowY + 20, sa | this.infoStatusColor & 16777215, false);
      }

      if (this.statsVis > 0.02F) {
         int fa = Math.round(this.statsVis * 0.78F * 255.0F) << 24;
         int fx = panelX + 8;
         int fy = py + 4;
         Objects.requireNonNull(this.font);
         int pitch = 9;
         int maxW = panelWidth - 16;
         g.enableScissor(panelX + 1, py + 1, panelX + panelWidth - 1, py + panelHeight - 1);
         g.text(this.font, this.fitLine(this.infoFullTrust, maxW), fx, fy, fa | 16767352, false);
         fy += pitch;
         g.text(this.font, this.fitLine(this.infoFullPrice, maxW), fx, fy, fa | this.infoPriceColor & 16777215, false);
         fy += pitch;
         g.text(this.font, this.fitLine(this.infoFullDiscount, maxW), fx, fy, fa | this.infoDiscountColor & 16777215, false);
         fy += pitch;
         g.text(this.font, this.fitLine(this.infoFullStatus, maxW), fx, fy, fa | this.infoStatusColor & 16777215, false);
         fy += pitch;
         g.text(this.font, this.fitLine(this.infoFullRestock, maxW), fx, fy, fa | 9270889, false);
         g.disableScissor();
      }

   }

   private void refreshInfoText(BarterDataSnapshot snapshot, int panelWidth) {
      int trustQuarter = ((PiglinBarterMenu)this.menu).getTrustQuarterUnits();
      double trustValue = trustQuarter >= 0 ? (double)trustQuarter / (double)4.0F : (snapshot != null ? snapshot.trust : (double)20.0F);
      int listPrice = ((PiglinBarterMenu)this.menu).getListPrice();
      boolean discountActive = this.discountActive(snapshot)
              && PiglinBarterMenu.isRandomDiscountEligible(listPrice);
      int discountPercent = discountActive ? this.discountPercent(snapshot) : 0;
      int rarityOrdinal = ((PiglinBarterMenu)this.menu).getRarityOrdinal();
      ItemStack rewardStack = ((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT).getItem();
      boolean permanentDiscountExcluded = !rewardStack.isEmpty()
              && (rewardStack.getItem() == Items.POTION
              || rewardStack.getItem() == Items.SPLASH_POTION
              || rewardStack.getItem() == Items.QUARTZ);
      int permanentDiscount = rarityOrdinal > 0
              && rarityOrdinal <= PiglinTradeRarity.values().length
              ? PiglinBarterMenu.getPermanentDiscountForOffer(
                      listPrice,
                      PiglinTradeRarity.values()[rarityOrdinal - 1],
                      trustValue,
                      permanentDiscountExcluded
              )
              : 0;
      boolean raised = ((PiglinBarterMenu)this.menu).isPriceRaised();
      boolean hasTrade = ((PiglinBarterMenu)this.menu).hasTrade();
      int priceMarkup = raised && hasTrade
              ? Math.max(0, ((PiglinBarterMenu)this.menu).getPrice() - ((PiglinBarterMenu)this.menu).getBasePrice())
              : 0;
      int remaining = ((PiglinBarterMenu)this.menu).getRemaining();
      int pageCount = ((PiglinBarterMenu)this.menu).getPageCount();
      int page = Math.min(((PiglinBarterMenu)this.menu).getCurrentPage() + 1, Math.max(1, pageCount));
      long bits = Double.doubleToLongBits(trustValue);
      long key = (long)trustQuarter * 131071L + (bits ^ bits >>> 32);
      key = key * 8191L + (long)(discountActive ? 1 : 0);
      key = key * 8191L + (long)discountPercent;
      key = key * 8191L + (long)permanentDiscount;
      key = key * 8191L + (long)rarityOrdinal;
      key = key * 8191L + (long)(raised ? 1 : 0);
      key = key * 8191L + (long)priceMarkup;
      key = key * 8191L + (long)(hasTrade ? 1 : 0);
      key = key * 8191L + (long)remaining;
      key = key * 8191L + (long)pageCount * 64L + (long)page;
      int restockSeconds = ((PiglinBarterMenu)this.menu).getRestockSeconds();
      key = key * 8191L + (long)restockSeconds;
      if (key != this.infoKey) {
         this.infoKey = key;
         int inner = panelWidth - 12;
         int leftRoom = inner * 45 / 100;
         int rightRoom = inner - leftRoom;
         String trust = BigDecimal.valueOf(trustValue).stripTrailingZeros().toPlainString();
         Component priceLine;
         if (raised && hasTrade) {
            priceLine = Component.translatable("screen.smartanimals.barter_info.price_markup", new Object[]{priceMarkup});
         } else if (permanentDiscount > 0) {
            priceLine = Component.translatable("screen.smartanimals.barter_info.price_down_gold", new Object[]{permanentDiscount});
         } else {
            priceLine = Component.translatable("screen.smartanimals.barter_info.price_same");
         }

         this.infoPriceColor = raised ? -23749 : (permanentDiscount > 0 ? -9381767 : -7506327);
         Component discountText = Component.translatable("screen.smartanimals.barter_info.discount_compact", new Object[]{discountActive ? discountPercent + "%" : NO_TRADE_DISCOUNT});
         this.infoDiscountColor = discountActive ? -9864 : -7506327;
         Component status;
         int statusColor;
         if (discountActive) {
            status = Component.translatable("screen.smartanimals.barter_info.status_discount");
            statusColor = -9864;
         } else if (raised) {
            status = Component.translatable("screen.smartanimals.barter_info.status_raised");
            statusColor = -23749;
         } else if (hasTrade && remaining > 0) {
            if (hasTrade) {
               status = Component.translatable("screen.smartanimals.barter_info.status_normal");
               statusColor = -9381767;
            } else {
               status = Component.translatable("screen.smartanimals.barter_info.status_unavailable");
               statusColor = -7506327;
            }
         } else {
            status = Component.translatable("screen.smartanimals.barter_info.status_sold_out");
            statusColor = -2076078;
         }

         if (rarityOrdinal > 0 && rarityOrdinal <= PiglinTradeRarity.values().length) {
            String rarityKey = switch (PiglinTradeRarity.values()[rarityOrdinal - 1]) {
               case COMMON -> "common";
               case UNCOMMON -> "uncommon";
               case RARE -> "rare";
               case VERY_RARE -> "very_rare";
               case SILENT_BLADE -> "silent_blade";
            };
            Component rarity = Component.translatable("screen.smartanimals.barter_rarity." + rarityKey);
            status = Component.translatable("screen.smartanimals.barter_info.status_with_rarity", rarity, status);
         }

         this.infoStatusColor = statusColor;
         Component trustLine = Component.translatable("screen.smartanimals.barter_info.trust_current", new Object[]{trust});
         String countdown = restockSeconds / 60 + ":" + String.format("%02d", restockSeconds % 60);
         Component restockLine = Component.translatable("screen.smartanimals.barter_info.restock", new Object[]{countdown});
         this.infoFullTrust = trustLine.getString();
         this.infoFullPrice = priceLine.getString();
         this.infoFullDiscount = discountText.getString();
         this.infoFullStatus = status.getString();
         this.infoFullRestock = restockLine.getString();
         this.infoTrust = this.clip(trustLine, leftRoom);
         this.infoPrice = this.clip(priceLine, leftRoom);
         this.infoStatus = this.clip(status, leftRoom);
         this.infoDiscount = this.clip(discountText, rightRoom);
         this.infoWTrust = this.font.width(this.infoTrust);
         this.infoWPrice = this.font.width(this.infoPrice);
         this.infoWDiscount = this.font.width(this.infoDiscount);
      }
   }

static final int SLOT_RECESS = 0xFF101218;

static final int GOLD = -3569091;

static final int GRID_DARK = 0xFF27282F;

static final int RED = -2076078;

Button previousButton;

Button nextButton;

Button sellModeButton;

Button buyModeButton;

boolean sellMode;

int sellScroll;

boolean sellScrollbarDrag;

float sellSelAnim;

float sellSelVel;

float sellScrollAnim;

long sellOpenAt;

int sellLastSelected = -1;

long sellAnimLastMs;

long sellSelChangedAt;

static final int SELL_LIST_ROWS = 8;
static final int SELL_LIST_X = 22;
static final int SELL_LIST_Y = 49;
static final int SELL_ROW_HEIGHT = 16;
static final int SELL_LIST_HEIGHT = SELL_LIST_ROWS * SELL_ROW_HEIGHT;

ToggleSwitchWidget goldPickupSwitch;

Component bubbleText;

List<FormattedCharSequence> bubbleLines = List.of();

int bubbleLayoutWidth = -1;

int bubbleWidth;

int bubbleHeight;

long bubbleShownAt;

long bubbleHideAt;

int lastReactionOrd = -2;

int lastRefusedOrd = -2;

long revealAt;

ItemStack lastReward;

ItemStack lastRewardRef;

static final long ITEM_ROLL_MS = 200L;

long itemRollAt;

int itemRollPage;

boolean itemRolling;

long animationNow;

long stockColorAt;

int stockColorFrom;

int stockColorTo;

long stockKey;

String stockLine;

int stockWidth;

long priceRowAt;

int lastListPrice;

int lastPayPrice;

boolean infoPanelPressed;

float infoPanelLift;

long infoPanelLastMs;

int lastMouseX;

int lastMouseY;

Component centeredSource;

String centeredFit;

int lastPlainPrice;

String plainPriceText;

int plainPriceW;

int pcOld;

int pcNew;

int pcDelta;

String pcOldText;

String pcNewText;

String pcDeltaText;

boolean statsOpen;

float statsVis;

long statsLastMs;

int infoPanelH;

long introStartMs;

long pageSpinAt;

int lastSeenPage;

int requestedPage = -1;

long pageRequestAt;

long introChipKey;

String introChipText;

int introChipW;

boolean introWasActive;

boolean introAcked;

static final Component TITLE_TEXT = Component.translatable("screen.smartanimals.piglin_barter");

static final Component NO_TRADE_TEXT = Component.translatable("screen.smartanimals.no_trade");

static final Component CONFIRM_TEXT = Component.translatable("screen.smartanimals.piglin_confirm");

static final Component NO_TRADE_DISCOUNT = Component.translatable("screen.smartanimals.barter_info.none");

int titleWidth;

long infoKey;

String infoTrust;

String infoPrice;

String infoDiscount;

String infoStatus;

int infoWTrust;

int infoWPrice;

int infoWDiscount;

int infoPriceColor;

int infoDiscountColor;

int infoStatusColor;

String infoFullTrust;

String infoFullPrice;

String infoFullDiscount;

String infoFullStatus;

String infoFullRestock;

boolean introActive() {
      if (this.introStartMs == Long.MIN_VALUE) {
         return false;
      } else {
         long elapsed = System.currentTimeMillis() - this.introStartMs;
         if (this.menu != null && ((PiglinBarterMenu)this.menu).getIntroPending() == 1) {
            boolean dataReady = ((PiglinBarterMenu)this.menu).getPageCount() > 0;
            return elapsed < 1000L || !dataReady && elapsed < 4000L;
         } else {
            return false;
         }
      }
   }

void changePage(int direction) {
      if (!this.introActive()) {
         if (this.sellMode) {
            this.scrollSellList(direction);
            return;
         }

         PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
         int page = menu.getCurrentPage() + direction;
         if (page >= 0 && page < menu.getPageCount()) {
            this.selectPage(page);
         }
      }
   }

void scrollSellList(int direction) {
      int maxScroll = Math.max(0, PiglinBarterMenu.SELL_TABLE.size() - SELL_LIST_ROWS);
      this.sellScroll = Math.max(0, Math.min(maxScroll, this.sellScroll + direction));
   }

void scrollSellListTo(int firstRow) {
      int maxScroll = Math.max(0, PiglinBarterMenu.SELL_TABLE.size() - SELL_LIST_ROWS);
      this.sellScroll = Math.max(0, Math.min(maxScroll, firstRow));
   }

private boolean sellScrollbarHit(double mx, double my) {
      return mx >= (double)(this.leftPos - 12)
              && mx <= (double)(this.leftPos - 4)
              && my >= (double)(this.topPos + SELL_LIST_Y)
              && my <= (double)(this.topPos + SELL_LIST_Y + SELL_LIST_HEIGHT);
   }

void selectSellPage(int page) {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      if (page < 0 || page >= PiglinBarterMenu.SELL_TABLE.size() || page == menu.getSellPage()) {
         return;
      }

      if (this.minecraft.getConnection() != null) {
         this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(
                 menu.containerId, PiglinBarterMenu.MENU_BUTTON_SELL_PAGE_BASE + page));
      }

      menu.setSellPage(page);
      if (page < this.sellScroll) {
         this.sellScroll = page;
      }
      if (page >= this.sellScroll + SELL_LIST_ROWS) {
         this.sellScroll = page - SELL_LIST_ROWS + 1;
      }
      this.updateButtons();
   }

void selectPage(int page) {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      if (page < 0 || page >= menu.getPageCount() || page == menu.getCurrentPage()) {
         return;
      }

      if (this.minecraft.getConnection() != null) {
         this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(menu.containerId, page));
         this.requestedPage = page;
         this.pageRequestAt = System.currentTimeMillis();
      }

      menu.setCurrentPage(page);
      this.updateButtons();
   }

void sendIntroAck() {
      if (Minecraft.getInstance().getConnection() != null) {
         Minecraft.getInstance().getConnection().send(new ServerboundContainerButtonClickPacket(((PiglinBarterMenu)this.menu).containerId, 100));
      }

   }

void jumpToRandomPage() {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      int pageCount = menu.getPageCount();
      if (pageCount > 1) {
         int target = new Random().nextInt(pageCount);
         if (target != menu.getCurrentPage()) {
            this.selectPage(target);
            this.lastSeenPage = target;
            this.updateButtons();
         }
      }
   }

void syncPageFromServer() {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      int syncedPage = menu.getSyncedPage();
      if (this.requestedPage >= 0) {
         if (syncedPage == this.requestedPage) {
            this.requestedPage = -1;
         } else if (System.currentTimeMillis() - this.pageRequestAt > 1000L) {
            menu.setCurrentPage(syncedPage);
            this.requestedPage = -1;
         }
      } else if (syncedPage != menu.getCurrentPage()) {
         menu.setCurrentPage(syncedPage);
      }
   }

void updateButtons() {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      boolean locked = this.introActive();
      if (this.sellMode) {
         int sellPage = menu.getSellPage();
         if (this.previousButton != null) {
            this.previousButton.active = !locked && sellPage > 0;
         }

         if (this.nextButton != null) {
            this.nextButton.active = !locked && sellPage < PiglinBarterMenu.SELL_TABLE.size() - 1;
         }
         return;
      }

      if (this.previousButton != null) {
         this.previousButton.active = !locked && menu.getCurrentPage() > 0;
      }

      if (this.nextButton != null) {
         this.nextButton.active = !locked && menu.getCurrentPage() < menu.getPageCount() - 1;
      }
   }

void setSellMode(boolean sellMode) {
      if (this.sellMode != sellMode) {
         this.sellMode = sellMode;
         PiglinBarterSlots.hideTradeSlots = sellMode;
         PiglinBarterSlots.sellSlotsActive = sellMode;
         if (sellMode) {
            this.sellOpenAt = System.currentTimeMillis();
         }
         PiglinBarterSlots.sellInputFilter = sellMode
                 ? PiglinBarterMenu.SELL_TABLE.get(((PiglinBarterMenu)this.menu).getSellPage()).item()
                 : null;
         if (this.minecraft != null && this.minecraft.getConnection() != null) {
            this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(
                    ((PiglinBarterMenu)this.menu).containerId,
                    sellMode ? PiglinBarterMenu.MENU_BUTTON_SELL_ON : PiglinBarterMenu.MENU_BUTTON_SELL_OFF));
         }
         this.updateTradeModeButtons();
      }
   }

void updateTradeModeButtons() {
      if (this.sellModeButton != null && this.buyModeButton != null) {
         ClientWidgetCompat.setVisible(this.sellModeButton, !this.sellMode);
         ClientWidgetCompat.setVisible(this.buyModeButton, this.sellMode);
      }

      if (this.previousButton != null && this.nextButton != null) {
         ClientWidgetCompat.setVisible(this.previousButton, !this.sellMode);
         ClientWidgetCompat.setVisible(this.nextButton, !this.sellMode);
      }
   }

public boolean mouseScrolled(double mouseX, double mouseY, double scrollDeltaX, double scrollDeltaY) {
      if (this.sellMode) {
         if (scrollDeltaY > (double)0.0F) {
            this.scrollSellList(-1);
         } else if (scrollDeltaY < (double)0.0F) {
            this.scrollSellList(1);
         }
         return true;
      }

      if (this.statsOpen || this.statsVis > 0.02F) {
         return true;
      }

      int left = this.leftPos;
      int top = this.topPos;
      if (mouseX >= (double)(left + 20) && mouseX <= (double)(left + 220 - 20) && mouseY >= (double)(top + 45) && mouseY <= (double)(top + 151)) {
         if (scrollDeltaY > (double)0.0F) {
            this.changePage(-1);
            return true;
         }

         if (scrollDeltaY < (double)0.0F) {
            this.changePage(1);
            return true;
         }

         if (mouseY < (double)(top + 112)) {
            return this.sellMode;
         }
      }

      return super.mouseScrolled(mouseX, mouseY, scrollDeltaX, scrollDeltaY);
   }

public void extractRenderState(GuiGraphicsExtractor g) {
   this.extractRenderState(
           g,
           ClientWidgetCompat.mouseX(),
           ClientWidgetCompat.mouseY(),
           0.0F
   );
}

public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      this.lastMouseX = mouseX;
      this.lastMouseY = mouseY;
      this.animationNow = System.currentTimeMillis();
      this.syncPageFromServer();
      this.updateRewardAnimation();
      this.configureContainerSlots(
              this::extractSlotHidden,
              null
      );
      this.updateButtons();
      float winT = this.introStartMs == Long.MIN_VALUE ? 1.0F : clamp01((float)(System.currentTimeMillis() - this.introStartMs) / 260.0F);
      float winDy = (1.0F - easeOutBack(winT)) * 12.0F;
      boolean winShifted = Math.abs(winDy) > 0.001F;
      if (winShifted) {
         g.pose().pushMatrix();
         g.pose().translate(0.0F, winDy);
      }

      this.extractParentState(g, mouseX, mouseY, partialTick);
      this.renderHeader(g);
      if (!this.sellMode) {
         this.renderTradeInformation(g);
         this.renderRewardReveal(g);
      }
      this.renderTradeOverlay(g);
      this.renderDecorations(g);
      if (!this.sellMode) {
         this.renderIntro(g);
      }
      if (winShifted) {
         g.pose().popMatrix();
      }

   }

private void renderRollingQuestionMark(GuiGraphicsExtractor g, Slot slot) {
   g.pose().pushMatrix();
   g.pose().translate((float)slot.x + 8.0F, (float)slot.y + 8.0F);
   g.pose().rotate(this.rewardRollRotation());
   g.text(this.font, "?", -this.font.width("?") / 2, -4, -3569091, false);
   g.pose().popMatrix();
}

public void extractContents(GuiGraphicsExtractor g) {
   this.extractContents(
           g,
           ClientWidgetCompat.mouseX(),
           ClientWidgetCompat.mouseY(),
           0.0F
   );
}

public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
   this.configureContainerSlots(
           this::extractSlotHidden,
           null
   );
      int left = this.leftPos;
      int top = this.topPos;
      SmoothShapes.dropShadow(g, left, top, 220, 253, 6, 3, 0, 132);
      SmoothShapes.roundedRect(g, left, top, 220, 253, PANEL_CORNER_RADIUS, -16054263);
      SmoothShapes.roundedRect(g, left + 4, top + 4, 212, 245, 5, 0xFF17131D);
      g.enableScissor(left + 8, top + 8, left + 212, top + 245);
      this.drawNetherBackdrop(g, left, top);
      g.disableScissor();
      SmoothShapes.roundedRect(g, left + 10, top + 9, 200, 28, 5, 0xD216111A);
      this.drawPanelFrame(g, left + 10, top + 9, 200, 28);
      SmoothShapes.roundedRect(g, left + 20, top + 45, 180, 67, 8, 0xC817121A);
      SmoothShapes.roundedOutline(g, left + 20, top + 45, 180, 67, 8,
              true, true, 1, 0xA34C4248);
      SmoothShapes.roundedRect(g, left + 20, top + 151, 180, 97, 5, 0xB817151B);
      this.drawInventoryPanelFrame(g, left + 20, top + 151, 180, 97);
      if (this.sellMode) {
         this.drawSellPanelContents(g, left, top);
      } else {
         this.drawTradeSlotGrid(g, left + 52, top + 64);
         this.drawTradeSlotGrid(g, left + 82, top + 64);
         this.drawTradeSlotGrid(g, left + 148, top + 64);
      }
      int inventoryX = left + 29;
      int inventoryY = top + 166;
      this.drawInventoryGridBlock(g, inventoryX, inventoryY, 9, 3);
      int hotbarY = top + 224;
      this.drawInventoryGridBlock(g, inventoryX, hotbarY, 9, 1);
      this.drawMainFrame(g, left, top);
      if (!this.sellMode) {
         this.renderBarterInfo(g);
      }
      this.renderGoldPickupRow(g);
      this.extractParentContents(g, mouseX, mouseY, partialTick);
   }

void drawTradeSlotGrid(GuiGraphicsExtractor g, int x, int y) {
   SmoothShapes.roundedRect(g, x, y, 18, 18, SLOT_CORNER_RADIUS, 0xEE0E1016);
   SmoothShapes.roundedOutline(g, x, y, 18, 18, SLOT_CORNER_RADIUS,
           true, true, 1, 0xB35C5B63);
   }

void drawSellPanelContents(GuiGraphicsExtractor g, int left, int top) {
      long now = System.currentTimeMillis();
      float dt = Math.min(0.05F, Math.max(0.0F, (float)(now - this.sellAnimLastMs) / 1000.0F));
      this.sellAnimLastMs = now;

      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      int selected = menu.getSellPage();
      if (selected != this.sellLastSelected) {
         this.sellSelChangedAt = now;
         this.sellLastSelected = selected;
      }
      if (selected < this.sellScroll) {
         this.sellScroll = selected;
      }
      if (selected >= this.sellScroll + SELL_LIST_ROWS) {
         this.sellScroll = selected - SELL_LIST_ROWS + 1;
      }

      this.sellSelVel += (float)(selected - this.sellSelAnim) * 200.0F * dt;
      this.sellSelVel *= (float)Math.exp(-14.0F * dt);
      this.sellSelAnim += this.sellSelVel * dt;
      if (Math.abs(selected - this.sellSelAnim) < 0.002F && Math.abs(this.sellSelVel) < 0.02F) {
         this.sellSelAnim = selected;
         this.sellSelVel = 0.0F;
      }

      this.sellScrollAnim += (float)(this.sellScroll - this.sellScrollAnim) * Math.min(1.0F, dt * 12.0F);
      if (Math.abs(this.sellScroll - this.sellScrollAnim) < 0.002F) {
         this.sellScrollAnim = this.sellScroll;
      }

      float openT = Math.min(1.0F, Math.max(0.0F, (now - this.sellOpenAt) / 280.0F));
      openT = 1.0F - (1.0F - openT) * (1.0F - openT) * (1.0F - openT);
      int listOffX = Math.round(-(1.0F - openT) * 20.0F);

      int center = left + 110;
      Component title = Component.translatable("gui.smartanimals.piglin_barter.sell");
      g.text(this.font, title, center - this.font.width(title) / 2, top + 49, -9864, false);

      int listLeft = Math.max(2, left - 74) + listOffX;

      SmoothShapes.roundedRect(g, listLeft, top + 45, 70, SELL_LIST_HEIGHT + 8, 6, 0xEE0E1016);
      SmoothShapes.roundedOutline(g, listLeft, top + 45, 70, SELL_LIST_HEIGHT + 8, 6,
              true, true, 1, 0xB35C5B63);

      g.enableScissor(listLeft + 2, top + SELL_LIST_Y - 2, listLeft + 60, top + SELL_LIST_Y + SELL_LIST_HEIGHT + 2);

      int hiY = top + SELL_LIST_Y + Math.round((this.sellSelAnim - this.sellScrollAnim) * SELL_ROW_HEIGHT);
      SmoothShapes.roundedRect(g, listLeft + 2, hiY, 56, SELL_ROW_HEIGHT, 4, 0x40F7E7C3);

      int hoverRow = -1;
      if (this.lastMouseX >= listLeft + 2 && this.lastMouseX <= listLeft + 58
              && this.lastMouseY >= top + SELL_LIST_Y
              && this.lastMouseY < top + SELL_LIST_Y + SELL_LIST_HEIGHT) {
         hoverRow = (int)((this.lastMouseY - (top + SELL_LIST_Y)) / SELL_ROW_HEIGHT) + this.sellScroll;
         if (hoverRow < 0 || hoverRow >= PiglinBarterMenu.SELL_TABLE.size()) {
            hoverRow = -1;
         }
      }

      for (int i = 0; i < PiglinBarterMenu.SELL_TABLE.size(); i++) {
         int y = top + SELL_LIST_Y + Math.round((i - this.sellScrollAnim) * SELL_ROW_HEIGHT);
         if (y + SELL_ROW_HEIGHT <= top + SELL_LIST_Y || y >= top + SELL_LIST_Y + SELL_LIST_HEIGHT) {
            continue;
         }

         float rowT = Math.min(1.0F, Math.max(0.0F, (now - this.sellOpenAt - i * 30.0F) / 200.0F));
         if (rowT <= 0.0F) {
            continue;
         }
         float rowEase = 1.0F - rowT;
         rowEase = 1.0F - rowEase * rowEase * rowEase;
         int rowOffY = Math.round((1.0F - rowEase) * 10.0F);
         float rowFade = 0.3F + 0.7F * rowEase;

         PiglinBarterMenu.SellEntry entry = PiglinBarterMenu.SELL_TABLE.get(i);
         if (i == hoverRow && i != selected) {
            SmoothShapes.roundedRect(g, listLeft + 2, y + rowOffY, 56, SELL_ROW_HEIGHT, 4, 0x14FFFFFF);
         }
         g.item(new ItemStack(entry.item()), listLeft + 5, y + rowOffY);
         int dealsLeft = menu.getSellLeft(i);
         float dim = dealsLeft <= 0 ? 0.45F : 1.0F;
         g.text(this.font, String.valueOf(menu.getSellCost(i)), listLeft + 24, y + 4 + rowOffY,
                 scaleAlpha(i == selected ? -9864 : 0xFF8E8894, rowFade * dim), false);
         String leftText = String.valueOf(dealsLeft);
         g.text(this.font, leftText, listLeft + 56 - this.font.width(leftText), y + 4 + rowOffY,
                 scaleAlpha(dealsLeft <= 0 ? -2076078 : 0xFF8E8894, rowFade), false);
      }

      g.disableScissor();

      int total = PiglinBarterMenu.SELL_TABLE.size();
      int maxScroll = Math.max(0, total - SELL_LIST_ROWS);
      if (maxScroll > 0) {
         int trackHeight = SELL_LIST_HEIGHT - 4;
         int handleHeight = Math.max(8, trackHeight * SELL_LIST_ROWS / total);
         float scrollF = Math.min(1.0F, Math.max(0.0F, this.sellScrollAnim / maxScroll));
         int handleY = top + SELL_LIST_Y + 2
                 + Math.round((trackHeight - handleHeight) * scrollF);
         SmoothShapes.roundedRect(g, listLeft + 62, handleY, 2, handleHeight, 1,
                 0xFF8E8894);
      }

      String counter = (selected + 1) + " / " + total;
      g.text(this.font, counter, left + 198 - this.font.width(counter), top + 49, 0xFF8E8894, false);

      this.drawTradeSlotGrid(g, left + 67, top + 64);
      this.drawTradeSlotGrid(g, left + 135, top + 64);

      boolean ready = !menu.getSlot(PiglinBarterMenu.SELL_OUTPUT_SLOT).getItem().isEmpty();
      int arrowColor = ready
              ? scaleAlpha(0xFFF7E7C3, 0.65F + 0.35F * (float)Math.abs(Math.sin(now / 160.0)))
              : 0xFFF7E7C3;
      GuiIcons.draw(g, 8, left + 104, top + 67, arrowColor);

      if (ready) {
         int pulse = scaleAlpha(0xFFF7E7C3, 0.30F + 0.30F * (float)Math.abs(Math.sin(now / 300.0)));
         SmoothShapes.roundedOutline(g, left + 135, top + 64, 18, 18, SLOT_CORNER_RADIUS,
                 true, true, 1, pulse);
      }

      float changeFade = Math.min(1.0F, Math.max(0.0F, (now - this.sellSelChangedAt) / 180.0F));
      float eased = 1.0F - changeFade;
      eased = 1.0F - eased * eased * eased;
      int slide = Math.round((1.0F - eased) * 5.0F);
      int nameColor = scaleAlpha(-9864, 0.35F + 0.65F * eased);
      int dealColor = scaleAlpha(0xFF8E8894, 0.35F + 0.65F * eased);

      PiglinBarterMenu.SellEntry entry = PiglinBarterMenu.SELL_TABLE.get(selected);
      Component name = Component.translatable("gui.smartanimals.piglin_barter.sell." + entry.key());
      g.text(this.font, name, center - this.font.width(name) / 2, top + 88 + slide, nameColor, false);

      Component deal = Component.translatable("gui.smartanimals.piglin_barter.sell_per_gold",
              String.valueOf(menu.getSellCost(selected)));
      g.text(this.font, deal, center - this.font.width(deal) / 2, top + 100 + slide, dealColor, false);

      int sellLeft = menu.getSellLeft(selected);
      Component leftLine = Component.translatable("gui.smartanimals.piglin_barter.sell_left",
              String.valueOf(sellLeft));
      int leftColor = sellLeft <= 0 ? -2076078 : scaleAlpha(0xFF8E8894, 0.35F + 0.65F * eased);
      g.text(this.font, leftLine, center - this.font.width(leftLine) / 2, top + 111 + slide, leftColor, false);

      int trustQuarter = menu.getTrustQuarterUnits();
      double trustValue = trustQuarter >= 0 ? (double) trustQuarter / 4.0D : 20.0D;
      String trustText = BigDecimal.valueOf(trustValue).stripTrailingZeros().toPlainString();
      Component trustLine = Component.translatable("screen.smartanimals.barter_info.trust_current", trustText);
      g.text(this.font, trustLine, center - this.font.width(trustLine) / 2, top + 124, 0xFF8E8894, false);

      float ghostFade = changeFade;
      if (ghostFade > 0.05F && menu.getSellLeft(selected) > 0) {
         if (menu.getSlot(PiglinBarterMenu.SELL_INPUT_SLOT).getItem().isEmpty()) {
            ItemStack ghost = new ItemStack(entry.item(), menu.getSellCost(selected));
            g.item(ghost, left + 68, top + 65);
            SmoothShapes.roundedRect(g, left + 67, top + 64, 18, 18, SLOT_CORNER_RADIUS,
                    scaleAlpha(0x990E1016, ghostFade));
         }
         if (menu.getSlot(PiglinBarterMenu.SELL_OUTPUT_SLOT).getItem().isEmpty()) {
            ItemStack goldGhost = new ItemStack(Items.GOLD_INGOT, 1);
            g.item(goldGhost, left + 136, top + 65);
            SmoothShapes.roundedRect(g, left + 135, top + 64, 18, 18, SLOT_CORNER_RADIUS,
                    scaleAlpha(0x990E1016, ghostFade));
         }
      }
   }

private void drawNetherBackdrop(GuiGraphicsExtractor g, int left, int top) {
      PiglinBarterBackdrop.render(g, left, top);
   }

   private static void drawLavaTexturedRail(GuiGraphicsExtractor g, TextureAtlasSprite lava,
                                            int x, int y, int length, boolean horizontal,
                                            int thickness) {
      drawLavaTexturedRail(g, lava, x, y, length, horizontal, thickness,
              System.currentTimeMillis() / 90L);
   }

   private static void drawLavaTexturedRail(GuiGraphicsExtractor g, TextureAtlasSprite lava,
                                            int x, int y, int length, boolean horizontal,
                                            int thickness, long phase) {
      if (lava == null || length <= 0 || thickness <= 0) {
         return;
      }
      float scale = SmoothShapes.scale(g);
      int left = Math.round(x * scale);
      int top = Math.round(y * scale);
      int lengthPx = Math.max(1, Math.round(length * scale));
      int thicknessPx = Math.max(1, Math.round(thickness * scale));

      g.pose().pushMatrix();
      g.pose().scale(1.0F / scale, 1.0F / scale);
      if (horizontal) {
         drawLavaDeviceHorizontalRail(g, lava, left, top, lengthPx,
                 thicknessPx, 0, 0, phase);
      } else {
         drawLavaDeviceVerticalRail(g, lava, left, top, lengthPx,
                 thicknessPx, 0, 0, phase);
      }
      g.pose().popMatrix();
   }

   private static void drawLavaFrame(GuiGraphicsExtractor g, int x, int y,
                                    int width, int height, int radius, int thickness) {
      if (width <= 0 || height <= 0) {
         return;
      }

      TextureAtlasSprite lava = g.getSprite(LAVA_SPRITE);
      if (lava == null) {
         return;
      }

      float scale = SmoothShapes.scale(g);
      int left = Math.round(x * scale);
      int top = Math.round(y * scale);
      int deviceWidth = Math.max(1, Math.round(width * scale));
      int deviceHeight = Math.max(1, Math.round(height * scale));
      int radiusPx = Math.max(1, Math.min(Math.round(radius * scale),
              Math.min(deviceWidth, deviceHeight) / 2));
      int thicknessPx = Math.max(1, Math.round(thickness * scale));
      long phase = System.currentTimeMillis() / 90L;

      g.pose().pushMatrix();
      g.pose().scale(1.0F / scale, 1.0F / scale);
      drawLavaDeviceHorizontalRail(g, lava, left + radiusPx - thicknessPx, top,
              deviceWidth - 2 * (radiusPx - thicknessPx), thicknessPx,
              radiusPx - thicknessPx, 0, phase);
      drawLavaDeviceHorizontalRail(g, lava, left + radiusPx - thicknessPx,
              top + deviceHeight - thicknessPx,
              deviceWidth - 2 * (radiusPx - thicknessPx), thicknessPx,
              radiusPx - thicknessPx, deviceHeight - thicknessPx, phase);
      drawLavaDeviceVerticalRail(g, lava, left, top + radiusPx,
              deviceHeight - 2 * radiusPx, thicknessPx, 0, radiusPx, phase);
      drawLavaDeviceVerticalRail(g, lava, left + deviceWidth - thicknessPx,
              top + radiusPx, deviceHeight - 2 * radiusPx, thicknessPx,
              deviceWidth - thicknessPx, radiusPx, phase);
      drawLavaDeviceCorners(g, lava, left, top, deviceWidth, deviceHeight,
              radiusPx, thicknessPx, phase);
      g.pose().popMatrix();
   }

   private static void drawLavaDeviceHorizontalRail(
           GuiGraphicsExtractor g, TextureAtlasSprite lava,
           int x, int y, int length, int thickness,
           int localX, int localY, long phase) {
      int textureWidth = Math.max(1, lava.contents().width());
      int textureHeight = Math.max(1, lava.contents().height());
      int bandHeight = Math.min(thickness, textureHeight);
      int sampleRow = Math.floorMod((int) (phase + localY), textureHeight - bandHeight + 1);
      int offset = 0;
      while (offset < length) {
         int textureOffset = (int) Math.floorMod(phase + localX + offset, textureWidth);
         int segment = Math.min(length - offset, textureWidth - textureOffset);
         g.blit(lava.atlasLocation(), x + offset, y, x + offset + segment, y + thickness,
                 lava.getU((float) textureOffset / textureWidth),
                 lava.getU((float) (textureOffset + segment) / textureWidth),
                 lava.getV((float) sampleRow / textureHeight),
                 lava.getV((float) (sampleRow + bandHeight) / textureHeight));
         offset += segment;
      }
   }

   private static void drawLavaDeviceVerticalRail(
           GuiGraphicsExtractor g, TextureAtlasSprite lava,
           int x, int y, int length, int thickness,
           int localX, int localY, long phase) {
      int textureWidth = Math.max(1, lava.contents().width());
      int textureHeight = Math.max(1, lava.contents().height());
      int bandWidth = Math.min(thickness, textureWidth);
      int sampleColumn = Math.floorMod((int) (phase + localX), textureWidth - bandWidth + 1);
      int offset = 0;
      while (offset < length) {
         int textureOffset = (int) Math.floorMod(phase + localY + offset, textureHeight);
         int segment = Math.min(length - offset, textureHeight - textureOffset);
         g.blit(lava.atlasLocation(), x, y + offset, x + thickness, y + offset + segment,
                 lava.getU((float) sampleColumn / textureWidth),
                 lava.getU((float) (sampleColumn + bandWidth) / textureWidth),
                 lava.getV((float) textureOffset / textureHeight),
                 lava.getV((float) (textureOffset + segment) / textureHeight));
         offset += segment;
      }
   }

   private static void drawLavaDeviceSpan(
           GuiGraphicsExtractor g, TextureAtlasSprite lava,
           int x, int y, int length, int localX, int localY, long phase) {
      int textureWidth = Math.max(1, lava.contents().width());
      int textureHeight = Math.max(1, lava.contents().height());
      int textureY = (int) Math.floorMod(phase + localY, textureHeight);
      int offset = 0;
      while (offset < length) {
         int textureX = (int) Math.floorMod(phase + localX + offset, textureWidth);
         int segment = Math.min(length - offset, textureWidth - textureX);
         g.blit(lava.atlasLocation(), x + offset, y, x + offset + segment, y + 1,
                 lava.getU((float) textureX / textureWidth),
                 lava.getU((float) (textureX + segment) / textureWidth),
                 lava.getV((float) textureY / textureHeight),
                 lava.getV((float) (textureY + 1) / textureHeight));
         offset += segment;
      }
   }

   private static void drawLavaDeviceCorners(
           GuiGraphicsExtractor g, TextureAtlasSprite lava,
           int x, int y, int width, int height, int radius, int thickness, long phase) {
      int innerRadius = radius - thickness;
      for (int row = 0; row < radius; row++) {
         int outerInset = (int) Math.floor(SmoothShapes.arcInset(row + 1.0, radius));
         int leftEnd = row < thickness
                 ? radius - thickness
                 : Math.min(radius, thickness + (int) Math.ceil(
                         SmoothShapes.arcInset(row - thickness, innerRadius)));
         int spanLength = Math.max(0, leftEnd - outerInset);

         int topY = y + row;
         int bottomY = y + height - 1 - row;
         drawLavaDeviceSpan(g, lava, x + outerInset, topY, spanLength,
                 outerInset, row, phase);
         drawLavaDeviceSpan(g, lava, x + width - leftEnd, topY, spanLength,
                 width - leftEnd, row, phase);
         drawLavaDeviceSpan(g, lava, x + outerInset, bottomY, spanLength,
                 outerInset, height - 1 - row, phase);
         drawLavaDeviceSpan(g, lava, x + width - leftEnd, bottomY, spanLength,
                 width - leftEnd, height - 1 - row, phase);
      }
   }

void drawInventoryGridBlock(GuiGraphicsExtractor g, int x, int y, int cols, int rows) {
      int w = cols * 18;
      int h = rows * 18;
      int cornerRadius = 5;
      SmoothShapes.roundedRect(g, x - 1, y - 1, w + 2, h + 2,
              cornerRadius + 1, GRID_DARK);
      SmoothShapes.roundedOutline(g, x, y, w, h, cornerRadius,
              true, true, 1, 0xB34B4B53);

      for (int row = 0; row < rows; row++) {
         for (int column = 0; column < cols; column++) {
            int slotX = x + column * 18 + 1;
            int slotY = y + row * 18 + 1;
            SmoothShapes.roundedRect(g, slotX, slotY, 16, 16,
                    SLOT_CORNER_RADIUS, SLOT_RECESS);
            SmoothShapes.roundedOutline(g, slotX, slotY, 16, 16,
                    SLOT_CORNER_RADIUS, true, true, 1, 0xFF42434B);
         }
      }

   }

void drawPanelFrame(GuiGraphicsExtractor g, int x, int y, int width, int height) {
      SmoothShapes.roundedOutline(g, x, y, width, height, 5, true, true, 1, 0xA34C4248);
   }

void drawInventoryPanelFrame(GuiGraphicsExtractor g, int x, int y, int width, int height) {
      SmoothShapes.roundedOutline(g, x, y, width, height, 5, true, true, 1, 0xB34C4248);
   }

void drawMainFrame(GuiGraphicsExtractor g, int left, int top) {
      drawLavaFrame(g, left + 2, top + 2, 216, 249, 6, 1);
   }

void renderHeader(GuiGraphicsExtractor g) {
      if (this.titleWidth < 0) {
         this.titleWidth = this.font.width(TITLE_TEXT);
      }

      int center = this.leftPos + 110;
      g.text(this.font, TITLE_TEXT, center - this.titleWidth / 2, this.topPos + 13, -9864, false);
      int railX = this.leftPos + 50;
      drawLavaTexturedRail(g, g.getSprite(LAVA_SPRITE), railX,
              this.topPos + 26, 120, true, 1);
   }

void renderTradeInformation(GuiGraphicsExtractor g) {
      int center = this.leftPos + 110;
      if (!((PiglinBarterMenu)this.menu).hasTrade()) {
         this.drawCentered(g, NO_TRADE_TEXT, center, this.topPos + 82, -2076078);
      } else {
         int payPrice = ((PiglinBarterMenu)this.menu).getPrice();
         int listPrice = ((PiglinBarterMenu)this.menu).getListPrice() > 0 ? ((PiglinBarterMenu)this.menu).getListPrice() : payPrice;
         int delta = payPrice - listPrice;
         if (delta != 0) {
            this.drawPriceChange(g, center, this.topPos + 48, listPrice, payPrice, delta);
         } else {
            this.priceRowAt = 0L;
            this.lastListPrice = listPrice;
            this.lastPayPrice = payPrice;
            if (payPrice != this.lastPlainPrice) {
               this.lastPlainPrice = payPrice;
               this.plainPriceText = String.valueOf(payPrice);
               this.plainPriceW = this.font.width(this.plainPriceText);
            }

            g.text(this.font, this.plainPriceText, center - this.plainPriceW / 2, this.topPos + 48, -9864);
         }

         if (((PiglinBarterMenu)this.menu).isPriceRaised()) {
            this.drawCentered(g, CONFIRM_TEXT, center, this.topPos + 85, -7506327);
         }

         if (!this.introActive()) {
            this.renderStockCounter(g, this.leftPos + 176);
         }

      }
   }

void drawPriceChange(GuiGraphicsExtractor g, int center, int y, int listPrice, int payPrice, int delta) {
      long now = System.currentTimeMillis();
      if (listPrice != this.lastListPrice || payPrice != this.lastPayPrice) {
         this.lastListPrice = listPrice;
         this.lastPayPrice = payPrice;
         this.priceRowAt = now;
      }

      float t = clamp01((float)(now - this.priceRowAt) / 260.0F);
      float ease = 1.0F - (1.0F - t) * (1.0F - t);
      if (listPrice != this.pcOld || payPrice != this.pcNew || delta != this.pcDelta) {
         this.pcOld = listPrice;
         this.pcNew = payPrice;
         this.pcDelta = delta;
         this.pcOldText = Integer.toString(listPrice);
         this.pcNewText = Integer.toString(payPrice);
         int pct = listPrice > 0 ? (int)Math.round((double)delta * (double)100.0F / (double)listPrice) : delta;
         this.pcDeltaText = (pct > 0 ? "+" : "") + pct + "%";
      }

      String oldText = this.pcOldText;
      String newText = this.pcNewText;
      int oldW = this.font.width(oldText);
      int newW = this.font.width(newText);
      int gap = 4;
      int arrowW = 12;
      int x = center - (oldW + gap + arrowW + gap + newW) / 2;
      g.text(this.font, oldText, x, y, -7506327);
      double var10001 = (double)((float)x - 1.5F);
      Objects.requireNonNull(this.font);
      SmoothShapes.line(g, var10001, (double)((float)(y + 9) - 2.0F), (double)((float)x - 1.5F + ((float)oldW + 3.0F) * ease), (double)((float)y + 1.5F), (double)1.0F, (int)(255.0F - 60.0F * ease) << 24 | 14701138);
      x += oldW + gap;
      int arrowAlpha = (int)(255.0F - 120.0F * (1.0F - ease));
      Objects.requireNonNull(this.font);
      GuiIcons.draw(g, 8, x, y + (9 - 12) / 2, arrowAlpha << 24 | mixRgb(-7506327, -9864, ease) & 16777215);
      x += arrowW + gap;
      int paidAlpha = (int)(ease * 255.0F);
      g.text(this.font, newText, x, y, paidAlpha << 24 | 16767352);
   }

void renderStockCounter(GuiGraphicsExtractor g, int center) {
      int remaining = ((PiglinBarterMenu)this.menu).getRemaining();
      int limit = ((PiglinBarterMenu)this.menu).getPurchaseLimit();
      int targetColor;
      if (remaining <= 0) {
         targetColor = -2076078;
      } else if (remaining < limit) {
         targetColor = -23749;
      } else {
         targetColor = -9381767;
      }

      long now = System.currentTimeMillis();
      if (targetColor != this.stockColorTo) {
         this.stockColorFrom = this.mixedStockColor(now);
         this.stockColorTo = targetColor;
         this.stockColorAt = now;
      }

      long key = (long)remaining * 1000003L + (long)limit;
      if (key != this.stockKey) {
         this.stockKey = key;
         this.stockLine = remaining + " / " + limit;
         this.stockWidth = this.font.width(this.stockLine);
      }

      g.text(this.font, this.stockLine, center - this.stockWidth / 2, this.topPos + 97, this.mixedStockColor(now), false);
   }

int mixedStockColor(long now) {
      return mixRgb(this.stockColorFrom, this.stockColorTo, clamp01((float)(now - this.stockColorAt) / 240.0F));
   }

void updateRewardAnimation() {
      ItemStack stack = ((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT).getItem();
      boolean changed;
      if (stack == this.lastRewardRef) {
         changed = false;
      } else {
         this.lastRewardRef = stack;
         changed = stack.isEmpty() != this.lastReward.isEmpty() || !ItemStack.isSameItemSameComponents(stack, this.lastReward) || stack.getCount() != this.lastReward.getCount();
      }

      int page = ((PiglinBarterMenu)this.menu).getSyncedPage();
      boolean pageChanged = page != this.itemRollPage;
      boolean itemChanged = changed && !stack.isEmpty() && (this.lastReward.isEmpty() || !ItemStack.isSameItemSameComponents(stack, this.lastReward));
      boolean unseen = !stack.isEmpty() && ((PiglinBarterMenu)this.menu).isCurrentRewardUnseen();
      if (unseen && (pageChanged || itemChanged)) {
         this.itemRollAt = this.animationNow;
         this.revealAt = 0L;
      }

      this.itemRollPage = page;
      if (changed) {
         this.lastReward = stack.copy();
      }

      boolean rolling = unseen && this.animationNow - this.itemRollAt < ITEM_ROLL_MS;
      if (this.itemRolling && !rolling && unseen) {
         this.revealAt = this.animationNow;
      }

      if (!unseen) {
         this.revealAt = 0L;
      }

      this.itemRolling = rolling;
   }

protected boolean allowContainerSlotClick(Slot slot) {
   return !this.statsOpen && this.statsVis <= 0.02F
           && (!this.itemRolling || slot != ((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT));
   }

protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
   if (!this.itemRolling
        || !this.isContainerSlotHovered(((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT))) {
      if (!this.isRoundedSlotCorner(mouseX, mouseY)) {
         this.extractParentTooltip(g, mouseX, mouseY);
      }
   }
}

void renderRewardReveal(GuiGraphicsExtractor g) {
      ItemStack stack = ((PiglinBarterMenu)this.menu).getSlot(PiglinBarterMenu.RESULT_SLOT).getItem();
      if (!this.itemRolling && !stack.isEmpty() && this.revealAt != 0L) {
         float p = clamp01((float)(System.currentTimeMillis() - this.revealAt) / 220.0F);
         if (!(p >= 1.0F)) {
            float eased = easeOutCubic(p);
            int sx = this.leftPos + 149;
            int sy = this.topPos + 65;
            float cx = (float)sx + 8.0F;
            float cy = (float)sy + 8.0F;
            int lead = Math.round((1.0F - eased) * 70.0F);
            if (lead > 0) {
               SmoothShapes.ring(g, (double)cx, (double)cy, (double)(8.0F + 4.5F * eased), (double)1.1F, lead << 24 | 13208125);
            }

            int trail = Math.round((1.0F - eased) * 55.0F);
            if (trail > 0) {
               SmoothShapes.ring(g, (double)cx, (double)cy, (double)(6.0F + 3.5F * eased), (double)0.9F, trail << 24 | 13208125);
            }

         }
      }
   }

void renderDecorations(GuiGraphicsExtractor g) {
      drawLavaTexturedRail(g, g.getSprite(LAVA_SPRITE), this.leftPos + 28,
              this.topPos + 220, 164, true, 1);
   }

boolean goldPickupRowHit(double x, double y) {
      return this.statsVis <= 0.02F && !this.statsOpen && x >= (double)(this.leftPos + 24) && x < (double)(this.leftPos + 196) && y >= (double)(this.topPos + 152) && y < (double)(this.topPos + 166);
   }

void renderTradeOverlay(GuiGraphicsExtractor g) {
      int reactionOrd = ((PiglinBarterMenu)this.menu).getReaction().ordinal();
      int refusedOrd = ((PiglinBarterMenu)this.menu).getRefusedReason().ordinal();
      if (reactionOrd != this.lastReactionOrd || refusedOrd != this.lastRefusedOrd) {
         this.lastReactionOrd = reactionOrd;
         this.lastRefusedOrd = refusedOrd;
         this.bubbleLayoutWidth = -1;
         Component next;
         if (refusedOrd != 0) {
            next = Component.translatable(((PiglinBarterMenu)this.menu).getRefusedReason().getPrimaryLangKey());
         } else if (reactionOrd != 0) {
            next = ((PiglinBarterMenu)this.menu).getReaction().getComponent();
         } else {
            next = null;
         }

         long changedAt = System.currentTimeMillis();
         if (next == null && this.bubbleText != null) {
            this.bubbleHideAt = changedAt;
         } else {
            this.bubbleText = next;
            this.bubbleShownAt = changedAt;
            this.bubbleHideAt = next == null ? 0L : changedAt + 4200L;
         }
      }

      if (this.bubbleText != null) {
         long now = System.currentTimeMillis();
         if (this.bubbleHideAt != 0L && now >= this.bubbleHideAt + 240L) {
            this.bubbleText = null;
            this.bubbleLines = List.of();
            this.bubbleLayoutWidth = -1;
         } else {
            float in = clamp01((float)(now - this.bubbleShownAt) / 240.0F);
            float out = this.bubbleHideAt == 0L ? 1.0F : 1.0F - clamp01((float)(now - this.bubbleHideAt) / 240.0F);
            this.renderPiglinSpeechCloud(g, this.bubbleText, this.leftPos + 220 + 18, Math.min(in, out));
         }
      }
   }

   private static final int CLOUD_W = 156;
   private static final int CLOUD_H = 114;

   private static final double CLOUD_ANCHOR_X = 82.5;
   private static final double CLOUD_ANCHOR_Y = 42.5;
   private static final double CLOUD_BODY_HALF_W = 71.5;
   private static final double CLOUD_BODY_HALF_H = 42.5;

   private static final double CLOUD_MAX_SCALE = 96.0D;

   private static final int CLOUD_WRAP_WIDTH = 96;

   private static final int CLOUD_WRAP_MIN_WIDTH = 40;

   private static final String CLOUD_MASK_B64 =
         "VAAAATAAAWAAAYCAAaBgAcBAAdAwAeAgAdAwAbBQAZBwAWAAASAAjAAAAUAAAZBwAeAgDv8AAdAwAYAAASAAhQAAARAAAXAAAdAw"
         + "FP8AAcBAAUAAgQAAARAAAXAAAdAwGP8AAcBAAVAAagAAASAAAWAAAXAAAZBwAbBQBcBAAbBQAYCAAVAAASAABgAAAVAAAdAwHP8A"
         + "AaBgATAAZQAAARAAAXAAAcBADv8AAcBAAXAAARAAAgAAAaBgIP8AAYAAYgAAASAAAcBAIP8AAcBAAYCAASDgCAD/ASDgAXCQAdAw"
         + "Cv8AAcBAXwAAARAAAbBQH/8AAaBgATDQEAD/AWCgAcBACP8AAdAwASAAXAAAAXAAH/8AAbBQATDQFAD/ATDQAcBAB/8AAdAwASAA"
         + "WQAAASAAAbBQCv8AAfAQAdAwAaBgAYCAAXCQAYCAApBwAcBAAeAgCv8AAdAwAVCwGAD/AWCgAeAgBv8AAcBAARAAVwAAATAAAdAw"
         + "Cf8AAbBQAUDAATDQARDwBwD/ARDwAUDAAaBgB/8AAaBgARDwGgD/ATDQAdAwBv8AAbBQBAAABRAATQAAAUAAAfAQB/8AAfAQAYCA"
         + "ASDgDgD/ASDgAYCABP8AAYCAHQD/ASDgAcBABv8AAbBQAYCAAbBQAdAwAvAQA+AgAdAwAcBAAZBwAWAAATAAARAARgAAATAACP8A"
         + "AYCAFAD/AWCgAZBwATDQIAD/AdAwFP8AAcBAAYCAARAAQwAAB/8AAeAgARDwOQD/AfAQFv8AAbBQATAAQAAAAbBQBv8AAZBwOwD/"
         + "ATDQGP8AAdAwAUAAPQAAAYAABv8AAZBwPQD/AYCAGf8AAbBQATAAOgAAAUAABv8AAaBgPgD/ARDwAbBQBP8AAdAwAaBgAZBwAYCA"
         + "AXCQAYCAApBwAbBQAeAgC/8AAfAQAVAAOQAAAcBABf8AAcBAARDwQAD/AWCgAXCQAVCwASDgCgD/ATDQAXCQAbBQCv8AAYAANwAA"
         + "AXAABf8AAfAQATDQUgD/ASDgAXCQAdAwCP8AAcBAARAALwAAARAAATAAAVAAAnAAAaBgBv8AAWCgVgD/AXCQAeAgB/8AAbBQLAAA"
         + "ASAAAWAAAbBQAfAQCv8AAcBAWQD/AZBwB/8AAZBwKQAAAVAAAcBADv8AAUDAWgD/ATDQAeAgBv8AAVAAJgAAAUAAAdAwD/8AAeAg"
         + "XAD/ATDQB/8AASAAIwAAAUAAAeAgEf8AAUDAXQD/ASDgAeAgBf8AAbBQIgAAAZBwDf8ABOAgAcBAAXCQXwD/ATDQBv8AAUAAIAAA"
         + "AZBwCf8AAeAgAZBwAVCwATDQASDgBBDwYgD/AYCABf8AAbBQHwAAAaBgCP8AAcBAAWCgARDwawD/AeAgBf8AASAAHQAAAaBgB/8A"
         + "AeAgASDgbgD/AXCQBf8AAWAAHAAAAaBgB/8AAZBwcQD/AfAQBP8AAcBAGwAAAYCABv8AAeAgAUDAcgD/AbBQBf8AGgAAAVAABv8A"
         + "AcBAASDgcwD/AYCABf8AGQAAARAAAeAgBf8AAeAgASDgdAD/AWCgBf8AAWAAGAAAAZBwBv8AAUDAdQD/AUDABf8AAfAQAVAAFgAA"
         + "ASAABv8AAWCgdgD/AUDAB/8AAZBwFQAAAYCABf8AAbBQdwD/ATDQCP8AAcBAASAAEwAAAfAQBf8AATDQeAD/AcBACP8AAfAQASAA"
         + "EQAAAVAABf8AAZBwegD/AXCQAdAwB/8AAfAQEQAAAaBgBf8AATDQfAD/AUDAAeAgBv8AAbBQEAAABf8AAcBAfwD/AbBQBv8AAVAA"
         + "DgAAARAABf8AAYCAgAD/AcBABf8AAeAgDgAAAVAABf8AAUDAgAD/ARDwAeAgBf8AAXAADQAAAYCABP8AAfAQARDwgQD/ATDQBf8A"
         + "AdAwDQAAAbBQBP8AAdAwgwD/AaBgBf8AAUAADAAAAeAgBP8AAcBAgwD/ATDQAfAQBP8AAZBwDAAAAeAgBP8AAcBAhAD/AcBABP8A"
         + "AbBQDAAAAdAwBP8AAbBQhAD/AZBwBP8AAdAwARAACwAAAcBABP8AAcBAhAD/AXCQBP8AAeAgARAACwAAAbBQBP8AAdAwhAD/AWCg"
         + "BP8AAfAQARAACwAAAZBwBP8AAfAQhAD/AXCQBP8AAfAQARAACwAAAWAABf8AATDQgwD/AYCABP8AAeAgARAACwAAASAABf8AAWCg"
         + "gwD/AbBQBP8AAcBADQAABf8AAZBwggD/ARDwAdAwBP8AAaBgDQAAAcBABf8AARDwgQD/AXCQBf8AAVAADQAAAWAABf8AAXCQgAD/"
         + "ARDwAfAQBP8AAeAgATAADgAABv8AgAD/AaBgBf8AAZBwDwAAAZBwBf8AAXCQfgD/AYCABv8AATAADwAAASAABv8AASDgfAD/AWCg"
         + "Bv8AAbBQEQAAAaBgBf8AAeAgARDwegD/AZBwB/8AEgAAARAAAfAQBf8AAdAweAD/AXCQCP8AATAAEwAAAWAABv8AAcBAdQD/AUDA"
         + "Cf8AAUAAFQAAAaBgBv8AAcBAASDgcgD/ARDwAeAgCP8AAWAAFgAAARAAAaBgBv8AAfAQAVCwcQD/AUDAB/8AAcBAAUAAGAAAARAA"
         + "AeAgB/8AAaBgARDwbwD/AUDABv8AAaBgASAAGgAAATAAAfAQB/8AAeAgAZBwAUDAbQD/AVCwBf8AAYAAHgAAAdAwCf8AAdAwAXCQ"
         + "ATDQCAD/ASDgAVCwAWCgATDQXgD/AXCQBf8AIAAAAZBwDP8AAdAwAbBQA6BgAcBAAeAgBP8AAZBwXQD/AaBgBf8AIQAAAVAAAfAQ"
         + "Ff8AAfAQASDgWwD/ARDwAfAQBP8AAcBAIwAAAYAAFf8AAVCwWwD/AXCQBf8AAVAAJAAAASAAAZBwE/8AAaBgWgD/ARDwAfAQBf8A"
         + "ARAAJgAAATAAAXAAAbBQAeAgEP8AATDQWQD/AcBABf8AAZBwKwAAATAAAWAAAZBwAaBgAbBQAsBAAbBQAaBgAZBwAcBABf8AAdAw"
         + "ARDwVwD/AYCABv8AARAANQAAARAAAfAQBf8AAaBgVgD/AZBwBv8AAYAANwAAAXAABv8AAaBgUwD/ARDwAZBwBv8AAdAwOQAAAeAg"
         + "Bv8AAZBwNwD/ARDwATDQGAD/ATDQAdAwB/8AATAAOQAAATAAB/8AAeAgAUDANAD/AbBQAv8AAfAQAYCAFAD/ASDgAdAwCP8AAUAA"
         + "KQAAAUAAAcBABf8AAeAgAXAACQAAAVAACf8AAbBQMAD/AWCgAfAQBv8AAeAgAWCgDgD/ASDgAXCQCf8AAeAgATAAKAAAAXAAAeAg"
         + "Cv8AAZBwARAABwAAAVAAAfAQCf8AAeAgAaBgAXCQAUDABCDgAVCwAWCgAVCwASDgIQD/ATDQAaBgC/8AAdAwAZBwAWCgAUDAATDQ"
         + "AiDgAjDQAUDAAWCgAaBgAeAgCv8AAeAgATAAJwAAATAAAcBADf8AAeAgAVAABwAAAUAAAcBAE/8AAeAgAYCAASDgHQD/ATDQAYCA"
         + "I/8AAYAAARAAJwAAAVAAAeAgEP8AAWAABwAAARAAAZBwFP8AAfAQAbBQAWCgASDgFwD/ASDgAVCwAaBgI/8AAeAgAUAAKAAAATAA"
         + "AfAQEv8AAUAACAAAAVAAAfAQFf8AAeAgAZBwAWCgAUDAARDwEAD/ATDQAXCQAbBQAfAQI/8AAfAQAXAAKgAAAeAgCP8AAeAgAcBA"
         + "AdAwCf8AARAACQAAAUAAAdAwGP8AAfAQAcBAAZBwAXCQAVCwAkDAAjDQAUDAAVCwAYCAAaBgAcBAAeAgDv8AAYAAAgAAAYCAFP8A"
         + "AeAgAVAAKwAAAYCABv8AAeAgARDwBQD/ARDwAZBwBv8AAdAwDAAAAUAAAcBAAeAgL/8AAZBwBgAAASAAAWAAAbBQAfAQCv8AAfAQ"
         + "AcBAAYCAAVAALQAAASAABv8AAaBgCQD/AWCgAfAQBf8AAUAADwAAASAAAUAABFAAASAAAUAAAZBwAeAgIf8AAfAQAYCAASAADAAA"
         + "ARAAATAAAVAAAWAAAlAAAUAAASAAMgAAAXAABf8AAaBgCwD/AXCQBf8AAbBQGAAAARAAAVAAAaBgAfAQG/8AAfAQAaBgAWAAARAA"
         + "SAAAAbBQBP8AAfAQASDgDAD/AcBABf8AARAAGgAAASAAAWAAAZBwAeAgFf8AAdAwAaBgAWAAATAASgAAARAAAfAQBP8AAaBgDQD/"
         + "AXCQBf8AAUAAHQAAARAAATAAAVAAAYCAAbBQAeAgAfAQCf8AAfAQAeAgAcBAAYCAAWAAATAATgAAATAABf8AAVCwDQD/ATDQBf8A"
         + "AWAAJAAAARAAASAABTAAASAAVQAAAUAABf8AASDgDQD/ARDwAeAgBP8AAZBwgQAAAUAABf8AAUDADgD/AdAwBP8AAaBggQAAATAA"
         + "Bf8AAVCwDQD/ATDQBf8AAYAAgQAAARAABf8AAZBwDQD/AWCgBf8AAVAAggAAAcBABP8AAfAQARDwDAD/AcBABf8AASAAggAAAWAA"
         + "Bf8AAaBgCwD/AYCABf8AAbBQgwAAARAABv8AAaBgCQD/AWCgBv8AAUAAhAAAAXAABv8AAbBQASDgBQD/ASDgAaBgBv8AAcBAeQAA"
         + "ASAAAVAAAXAAAWAAAVAAARAABwAACP8AAbBQAYCAAXCQAYCAAaBgCP8AASAAdwAAAWAAAcBABv8AAZBwATAABQAAARAAE/8AAXAA"
         + "dwAAAbBQCv8AAZBwBQAAAUAAEf8AAZBwdwAAAcBADP8AAbBQBQAAATAAAcBADf8AAeAgAWAAdwAAAYAADv8AAXAABQAAARAAAYAA"
         + "AeAgCf8AAfAQAZBwASAAdwAAATAAAfAQDv8AAfAQBwAAARAAAUAAAZBwAbBQAdAwAvAQAdAwAZBwAVAAASAAeQAAAYAABf8AAeAg"
         + "AWCgARDwASDgAXCQAfAQBf8AAVAAigAAAcBABP8AAfAQATDQBAD/AUDABf8AAaBgiQAAARAAAeAgBP8AAYCABgD/AbBQBP8AAdAw"
         + "iQAAARAAAfAQBP8AAXCQBgD/AZBwBP8AAfAQiQAAARAAAfAQBP8AAaBgBgD/AcBABP8AAdAwigAAAcBABP8AAfAQAVCwBAD/AWCg"
         + "Bf8AAZBwigAAAXAABf8AAfAQAYCAAjDQAYCABv8AAUAAigAAASAAAeAgDv8AAeAgjAAAAYCADv8AAXAAjQAAAaBgDP8AAYCAjwAA"
         + "AbBQCv8AAXAAkQAAAVAAAbBQBf8AAfAQAZBwASAAlAAAARAAAUAAAnAAAVAAkAAA";

   private static volatile byte[][] CLOUD_MASK_LAYERS;

   private static volatile int[] CLOUD_MASK_BOUNDS;

void renderPiglinSpeechCloud(GuiGraphicsExtractor g, Component text, int x, float visibility) {
      int sideX = this.leftPos + 220 + 18;
      boolean sidePlacement = this.width - sideX - 4 >= 72;
      boolean alternatePlacement = !sidePlacement;
      int availableWidth = sidePlacement ? this.width - sideX - 24 : Math.min(this.width - 8, 150) - 20;
      availableWidth = Math.max(1, availableWidth);
      int padX = 9;
      int padY = 7;
      Objects.requireNonNull(this.font);
      int linePitch = 9 + 1;
      int maxTextWidth = Math.min(Math.max(8, availableWidth - padX * 2), CLOUD_WRAP_WIDTH);
      if (this.bubbleLayoutWidth != maxTextWidth) {
         this.bubbleLayoutWidth = maxTextWidth;

         List<FormattedCharSequence> bestLines = List.of();
         int bestWidth = 38;
         int bestHeight = 26;
         double bestScale = Double.MAX_VALUE;
         for (int wrap = maxTextWidth; wrap >= CLOUD_WRAP_MIN_WIDTH; wrap -= 8) {
            List<FormattedCharSequence> lines = this.font.split(text, wrap);
            int maxLineWidth = 0;

            for (FormattedCharSequence line : lines) {
               maxLineWidth = Math.max(maxLineWidth, this.font.width(line));
            }

            int plateWidth = Math.min(availableWidth, Math.max(38, maxLineWidth + padX * 2));
            int plateHeight = Math.max(26, lines.size() * linePitch + padY * 2);
            double neededScale = cloudScaleFor(plateWidth, plateHeight);
            if (neededScale < bestScale) {
               bestScale = neededScale;
               bestLines = lines;
               bestWidth = plateWidth;
               bestHeight = plateHeight;
            }

            if (lines.size() <= 3) {
               break;
            }
         }

         this.bubbleLines = bestLines;
         this.bubbleWidth = bestWidth;
         this.bubbleHeight = bestHeight;
      }

      boolean placementBelow = false;
      int bubbleX;
      int preferredY;
      if (sidePlacement) {
         bubbleX = sideX;
         preferredY = this.topPos + 58;
      } else {
         bubbleX = Math.max(4, Math.min(
               Math.max(4, this.width - this.bubbleWidth - 4),
               this.leftPos + 110 - this.bubbleWidth / 2));
         int belowY = this.topPos + 253 + 24;
         int aboveY = this.topPos - this.bubbleHeight - 24;
         if (belowY + this.bubbleHeight <= this.height - 24) {
            preferredY = belowY;
            placementBelow = true;
         } else {
            preferredY = aboveY;
         }
      }

      int edgeMargin = 24;
      int bubbleY = Math.max(edgeMargin, Math.min(
            Math.max(edgeMargin, this.height - this.bubbleHeight - edgeMargin), preferredY));
      float eVis = easeOutCubic(visibility);
      int slide = Math.round((1.0F - eVis) * 8.0F);
      if (!alternatePlacement) {
         bubbleX -= slide;
      } else if (placementBelow) {
         bubbleY = Math.min(this.height - this.bubbleHeight - edgeMargin, bubbleY + slide);
      } else {
         bubbleY = Math.max(edgeMargin, bubbleY - slide);
      }

      int inkAlpha = Math.round(visibility * 255.0F);
      int outline = inkAlpha << 24 | 0x8A6A3C;
      int fill = inkAlpha << 24 | 0x2E2118;
      int textColor = inkAlpha << 24 | 0xF7E7C3;
      long now = System.currentTimeMillis();

      int width = this.bubbleWidth;
      int height = this.bubbleHeight;
      float bob = (float) Math.sin(now / 900.0D) * 1.2F;
      int bodyY = bubbleY + Math.round(bob);
      double cx = bubbleX + width * 0.5D;
      double cy = bodyY + height * 0.5D;

      double sx = Math.min(cloudScaleFor(width, height), CLOUD_MAX_SCALE);

      double minX = alternatePlacement ? 4.0D : (double) this.leftPos + 222.0D;
      double maxX = (double) this.width - 4.0D;
      int[] bounds = cloudMaskBounds();
      sx = Math.min(sx, (maxX - minX) * CLOUD_BODY_HALF_W
              / (double) (bounds[1] - bounds[0] + 1));
      double cloudScale = sx / CLOUD_BODY_HALF_W;
      double leftExtent = (CLOUD_ANCHOR_X - bounds[0]) * cloudScale;
      double rightExtent = (bounds[1] + 1 - CLOUD_ANCHOR_X) * cloudScale;
      double targetCx = Math.min(Math.max(cx, minX + leftExtent), maxX - rightExtent);
      if (targetCx != cx) {
         bubbleX += (int) Math.round(targetCx - cx);
         cx = targetCx;
      }
      drawCloudMask(g, cx, cy, cloudScale, inkAlpha, outline, fill);

      int textY = bodyY + padY;

      for(FormattedCharSequence line : this.bubbleLines) {
         g.text(this.font, line, bubbleX + padX, textY, textColor, false);
         textY += linePitch;
      }

   }

   private static byte[][] cloudMaskLayers() {
      byte[][] layers = CLOUD_MASK_LAYERS;
      if (layers == null) {
         byte[] raw = java.util.Base64.getDecoder().decode(CLOUD_MASK_B64);
         byte[] inkLayer = new byte[CLOUD_W * CLOUD_H];
         byte[] bodyLayer = new byte[CLOUD_W * CLOUD_H];
         int at = 0;
         int p = 0;
         while (p + 2 < raw.length && at < inkLayer.length) {
            int count = raw[p++] & 0xFF;
            byte ink = raw[p++];
            byte body = raw[p++];
            for (int j = 0; j < count && at < inkLayer.length; j++) {
               inkLayer[at] = ink;
               bodyLayer[at] = body;
               at++;
            }
         }

         int minX = CLOUD_W;
         int maxX = -1;
         int minY = CLOUD_H;
         int maxY = -1;
         for (int i = 0; i < inkLayer.length; i++) {
            int coverage = Math.max(inkLayer[i], bodyLayer[i]) & 0xFF;
            if (coverage > 32) {
               int mx = i % CLOUD_W;
               int my = i / CLOUD_W;
               if (mx < minX) minX = mx;
               if (mx > maxX) maxX = mx;
               if (my < minY) minY = my;
               if (my > maxY) maxY = my;
            }
         }

         CLOUD_MASK_BOUNDS = new int[]{minX, maxX, minY, maxY};
         layers = new byte[][]{inkLayer, bodyLayer};
         CLOUD_MASK_LAYERS = layers;
      }

      return layers;
   }

   private static int[] cloudMaskBounds() {
      int[] bounds = CLOUD_MASK_BOUNDS;
      if (bounds == null) {
         cloudMaskLayers();
         bounds = CLOUD_MASK_BOUNDS;
      }

      return bounds;
   }

   private static double sampleMaskLayer(byte[] layer, double u, double v) {
      double x = u - 0.5D;
      double y = v - 0.5D;
      int x0 = (int) Math.floor(x);
      int y0 = (int) Math.floor(y);
      double fx = x - x0;
      double fy = y - y0;
      int xa = Math.max(0, Math.min(CLOUD_W - 1, x0));
      int xb = Math.max(0, Math.min(CLOUD_W - 1, x0 + 1));
      int ya = Math.max(0, Math.min(CLOUD_H - 1, y0));
      int yb = Math.max(0, Math.min(CLOUD_H - 1, y0 + 1));
      double top = (layer[ya * CLOUD_W + xa] & 0xFF) * (1.0D - fx)
            + (layer[ya * CLOUD_W + xb] & 0xFF) * fx;
      double bottom = (layer[yb * CLOUD_W + xa] & 0xFF) * (1.0D - fx)
            + (layer[yb * CLOUD_W + xb] & 0xFF) * fx;
      return top * (1.0D - fy) + bottom * fy;
   }

   private static double cloudScaleFor(int textW, int textH) {
      double sx = textW * 0.5D + 2.0D;
      double max = textW * 0.5D + 56.0D;
      while (sx < max && !cloudFits(sx, textW, textH)) {
         sx += 0.5D;
      }

      return sx;
   }

   private static boolean cloudFits(double sx, int textW, int textH) {
      double sy = sx * (CLOUD_BODY_HALF_H / CLOUD_BODY_HALF_W);
      double tx = (textW * 0.5D - 9.0D) / sx;
      double ty = (textH * 0.5D - 7.0D) / sy;
      double[][] probes = {{tx, ty}, {-tx, ty}, {tx, -ty}, {-tx, -ty},
            {0.0D, ty}, {0.0D, -ty}, {tx, 0.0D}, {-tx, 0.0D}};
      byte[] body = cloudMaskLayers()[1];
      for (double[] probe : probes) {
         double u = CLOUD_ANCHOR_X + probe[0] * CLOUD_BODY_HALF_W;
         double v = CLOUD_ANCHOR_Y + probe[1] * CLOUD_BODY_HALF_H;
         if (sampleMaskLayer(body, u, v) < 240.0D) {
            return false;
         }
      }

      return true;
   }

   private static void drawCloudMask(GuiGraphicsExtractor g, double cx, double cy,
                                     double guiPerPx, int alpha, int outline, int fill) {
      if (alpha == 0 || guiPerPx <= 0.0D) {
         return;
      }

      byte[][] layers = cloudMaskLayers();
      byte[] ink = layers[0];
      byte[] body = layers[1];
      float s = SmoothShapes.scale(g);
      double k = guiPerPx * s;
      double x0 = (cx - CLOUD_ANCHOR_X * guiPerPx) * s;
      double y0 = (cy - CLOUD_ANCHOR_Y * guiPerPx) * s;
      int first = (int) Math.floor(y0);
      int last = (int) Math.ceil(y0 + CLOUD_H * k);
      int left = (int) Math.floor(x0);
      int right = (int) Math.ceil(x0 + CLOUD_W * k);
      int rgbO = outline & 0xFFFFFF;
      int rgbF = fill & 0xFFFFFF;
      int oR = rgbO >> 16 & 0xFF;
      int oG = rgbO >> 8 & 0xFF;
      int oB = rgbO & 0xFF;
      int fR = rgbF >> 16 & 0xFF;
      int fG = rgbF >> 8 & 0xFF;
      int fB = rgbF & 0xFF;
      g.pose().pushMatrix();
      g.pose().scale(1.0F / s, 1.0F / s);
      SmoothShapes.beginSpans(g);
      for (int row = first; row <= last; row++) {
         double v = (row + 0.5D - y0) / k;
         if (v < -1.0D || v > CLOUD_H) {
            continue;
         }

         int runStart = -1;
         int runColor = 0;
         for (int col = left; col <= right; col++) {
            int argb = 0;
            double u = (col + 0.5D - x0) / k;
            double v2 = (row + 0.5D - y0) / k;
            if (u >= -1.0D && u <= CLOUD_W && v >= -1.0D && v <= CLOUD_H) {
               double oCov = sampleMaskLayer(ink, u, v) / 255.0D;
               double bCov = sampleMaskLayer(body, u, v) / 255.0D;
               double aO = oCov * alpha;
               double aF = bCov * alpha * (1.0D - oCov);
               double outA = aO + aF;
               if (outA >= 6.0D) {
                  double wO = aO / outA;
                  int aq = (int) Math.round(outA / 8.0D) * 8;
                  if (aq > alpha) {
                     aq = alpha;
                  }

                  int rq = ((int) Math.round((fR + (oR - fR) * wO) / 16.0D)) * 16;
                  int gq = ((int) Math.round((fG + (oG - fG) * wO) / 16.0D)) * 16;
                  int bq = ((int) Math.round((fB + (oB - fB) * wO) / 16.0D)) * 16;
                  argb = aq << 24 | rq << 16 | gq << 8 | bq;
               }
            }

            if (argb != runColor) {
               if (runColor != 0) {
                  SmoothShapes.deviceFill(g, runStart, row, col, row + 1, runColor);
               }

               runStart = col;
               runColor = argb;
            }
         }

         if (runColor != 0) {
            SmoothShapes.deviceFill(g, runStart, row, right + 1, row + 1, runColor);
         }
      }

      SmoothShapes.endSpans(g);
      g.pose().popMatrix();
   }

protected void containerTick() {
      super.containerTick();
      this.syncPageFromServer();
      if (this.previousButton != null && this.nextButton != null) {
         this.updateButtons();
      }

   }

public void removed() {
      super.removed();
      this.bubbleText = null;
      this.bubbleLines = List.of();
      this.bubbleLayoutWidth = -1;
      this.bubbleShownAt = 0L;
      this.bubbleHideAt = 0L;
      this.lastReactionOrd = -2;
      this.lastRefusedOrd = -2;
      this.revealAt = 0L;
      this.lastReward = ItemStack.EMPTY;
      this.lastRewardRef = ItemStack.EMPTY;
      this.stockColorAt = 0L;
      this.stockColorFrom = -9381767;
      this.stockColorTo = -9381767;
      this.statsOpen = false;
      this.statsVis = 0.0F;
      this.infoPanelH = 37;
      this.introStartMs = Long.MIN_VALUE;
      this.pageSpinAt = Long.MIN_VALUE;
      this.lastSeenPage = -1;
      this.requestedPage = -1;
      this.introWasActive = false;
      this.introAcked = false;
      BarterClientSession.get().reset();
   }

static float clamp01(float value) {
      return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
   }

static float easeOutCubic(float value) {
      float inverse = 1.0F - value;
      return 1.0F - inverse * inverse * inverse;
   }

static float easeOutBack(float value) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float t = clamp01(value) - 1.0F;
      return 1.0F + c3 * t * t * t + c1 * t * t;
   }

static int mixRgb(int from, int to, float amount) {
      float keep = 1.0F - amount;
      int alpha = (int)((float)(from >> 24 & 255) * keep + (float)(to >> 24 & 255) * amount + 0.5F);
      int red = (int)((float)(from >> 16 & 255) * keep + (float)(to >> 16 & 255) * amount + 0.5F);
      int green = (int)((float)(from >> 8 & 255) * keep + (float)(to >> 8 & 255) * amount + 0.5F);
      int blue = (int)((float)(from & 255) * keep + (float)(to & 255) * amount + 0.5F);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

static int scaleAlpha(int color, float amount) {
      int alpha = Math.round((float)(color >> 24 & 255) * clamp01(amount));
      return alpha << 24 | color & 16777215;
   }

void drawCentered(GuiGraphicsExtractor g, Component text, int x, int y, int color) {
      if (text != this.centeredSource) {
         this.centeredSource = text;
         this.centeredFit = this.font.plainSubstrByWidth(text.getString(), 184);
      }

      String seq = this.centeredFit;
      int width = this.font.width(seq);
      g.text(this.font, seq, x - width / 2, y, color, false);
   }

public boolean keyPressed(KeyEvent event) {
      if (this.statsOpen || this.statsVis > 0.02F) {
         if (event.key() == 256) {
            this.statsOpen = false;
         }
         return true;
      }
      if (event.key() == 263) {
         this.changePage(-1);
         return true;
      } else if (event.key() == 262) {
         this.changePage(1);
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

boolean infoPanelHit(double mx, double my) {
      return mx >= (double)(this.leftPos + 8)
              && mx <= (double)(this.leftPos + 212)
              && my >= (double)(this.topPos + 111)
              && my <= (double)(this.topPos + 115 + this.infoPanelH);
   }

boolean tradePanelHit(double mx, double my) {
      return mx >= (double)(this.leftPos + 20)
              && mx < (double)(this.leftPos + 200)
              && my >= (double)(this.topPos + 45)
              && my < (double)(this.topPos + 112);
   }

public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
      double mx = event.x();
      double my = event.y();
      if (this.sellMode) {
         if (this.sellScrollbarHit(mx, my)) {
            this.sellScrollbarDrag = true;
            this.scrollSellListTo((int)((my - (this.topPos + SELL_LIST_Y)) / SELL_ROW_HEIGHT) + this.sellScroll);
            return true;
         }

         if (this.sellListHit(mx, my)) {
            int row = (int)((my - (this.topPos + SELL_LIST_Y)) / SELL_ROW_HEIGHT) + this.sellScroll;
            this.selectSellPage(row);
            return true;
         }
      }

      if (mx >= this.leftPos
              && mx < this.leftPos + this.imageWidth
              && my >= this.topPos
              && my < this.topPos + this.imageHeight
              && !isInsideRoundedBounds(
                      mx, my, this.leftPos, this.topPos, this.imageWidth, this.imageHeight,
                      PANEL_CORNER_RADIUS
              )) {
         this.statsOpen = false;
         return true;
      }

      if (this.statsOpen || this.statsVis > 0.02F) {
         if (this.infoPanelHit(mx, my)) {
            this.infoPanelPressed = true;
            this.statsOpen = !this.statsOpen;
            this.statsLastMs = System.currentTimeMillis();
         } else {
            this.statsOpen = false;
         }
         return true;
      }

      if (event.button() == 0 && MechanicsClient.canEdit() && this.goldPickupRowHit(mx, my)) {
         this.goldPickupSwitch.onClick(event, isDoubleClick);
         this.goldPickupSwitch.playDownSound(this.minecraft.getSoundManager());
         this.setFocused(this.goldPickupSwitch);
         return true;
      } else {
         if (this.infoPanelHit(mx, my)) {
            this.infoPanelPressed = true;
            this.statsOpen = !this.statsOpen;
            this.statsLastMs = System.currentTimeMillis();
            return true;
         }

         if (this.sellMode && this.sellSlotHit(mx, my)) {
            return super.mouseClicked(event, isDoubleClick);
         }

         if (this.isRoundedSlotCorner(mx, my)) {
            return true;
         }

         if (this.sellMode && this.tradePanelHit(mx, my)) {
            return true;
         }

         return super.mouseClicked(event, isDoubleClick);
      }
   }

private boolean sellListHit(double mx, double my) {
      return mx >= (double)Math.max(2, this.leftPos - 74)
              && mx < (double)Math.max(2, this.leftPos - 4)
              && my >= (double)(this.topPos + SELL_LIST_Y)
              && my < (double)(this.topPos + SELL_LIST_Y + SELL_LIST_HEIGHT);
   }

private boolean sellSlotHit(double mx, double my) {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      int[] sellSlots = {PiglinBarterMenu.SELL_INPUT_SLOT, PiglinBarterMenu.SELL_OUTPUT_SLOT};
      for (int index : sellSlots) {
         Slot slot = menu.getSlot(index);
         double x = this.leftPos + slot.x - 1.0D;
         double y = this.topPos + slot.y - 1.0D;
         if (mx >= x && mx < x + 18.0D && my >= y && my < y + 18.0D) {
            return true;
         }
      }
      return false;
   }

private boolean isRoundedSlotCorner(double mouseX, double mouseY) {
      for (Slot slot : this.menu.slots) {
         if (this.extractSlotHidden(slot)) {
            continue;
         }
         double x = this.leftPos + slot.x - 1.0D;
         double y = this.topPos + slot.y - 1.0D;
         if (mouseX >= x && mouseX < x + 18.0D
                 && mouseY >= y && mouseY < y + 18.0D
                 && !this.isInsideRoundedSlot(slot, mouseX, mouseY)) {
            return true;
         }
      }
      return false;
   }

static boolean isInsideRoundedBounds(
        double px, double py, double x, double y, double width, double height, double radius
) {
   if (!Double.isFinite(px) || !Double.isFinite(py)
           || !Double.isFinite(x) || !Double.isFinite(y)
           || !Double.isFinite(width) || !Double.isFinite(height)
           || !Double.isFinite(radius)
           || width <= 0.0D || height <= 0.0D
           || px < x || px >= x + width || py < y || py >= y + height) {
      return false;
   }

   double clampedRadius = Math.max(0.0D, Math.min(radius, Math.min(width, height) / 2.0D));
   double nearestX = Math.max(x + clampedRadius, Math.min(px, x + width - clampedRadius));
   double nearestY = Math.max(y + clampedRadius, Math.min(py, y + height - clampedRadius));
   double dx = px - nearestX;
   double dy = py - nearestY;
   return dx * dx + dy * dy <= clampedRadius * clampedRadius;
}

public boolean mouseReleased(MouseButtonEvent event) {
      this.infoPanelPressed = false;
      this.sellScrollbarDrag = false;
      if (this.isRoundedSlotCorner(event.x(), event.y())) {
         return true;
      }
      return super.mouseReleased(event);
   }

public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      if (this.sellScrollbarDrag) {
         double my = event.y();
         if (my >= (double)(this.topPos + SELL_LIST_Y)
                 && my <= (double)(this.topPos + SELL_LIST_Y + SELL_LIST_HEIGHT)) {
            this.scrollSellListTo((int)((my - (this.topPos + SELL_LIST_Y)) / SELL_ROW_HEIGHT) + this.sellScroll);
         }
         return true;
      }
      return super.mouseDragged(event, dragX, dragY);
   }

void renderIntro(GuiGraphicsExtractor g) {
      long now = System.currentTimeMillis();
      if (this.introStartMs == Long.MIN_VALUE) {
         this.introStartMs = now;
      }

      int currentPage = ((PiglinBarterMenu)this.menu).getCurrentPage();
      if (currentPage != this.lastSeenPage) {
         this.lastSeenPage = currentPage;
         if (this.introStartMs != Long.MIN_VALUE && now - this.introStartMs >= 1000L) {
            this.pageSpinAt = now;
         }
      }

      boolean intro = this.introActive();
      long pageSpinElapsed = this.pageSpinAt == Long.MIN_VALUE ? Long.MAX_VALUE : now - this.pageSpinAt;
      boolean pageSpin = pageSpinElapsed < 550L;
      int offers = Math.max(1, ((PiglinBarterMenu)this.menu).getPageCount());
      int page = Math.min(currentPage + 1, offers);
      int shownPage = page;
      int shownOffers = offers;
      if (intro) {
         float t = (float)(now - this.introStartMs) / 1000.0F;
         float eased = 1.0F - (1.0F - t) * (1.0F - t);
         int steps = 7;
         int idx = Math.min(steps - 1, (int)(eased * (float)steps));
         shownOffers = idx < 6 ? 2 + idx : offers;
         shownPage = 1 + idx % Math.max(1, offers);
      } else if (pageSpin) {
         int idx = (int)(pageSpinElapsed * 14L / 550L);
         shownPage = 1 + idx % offers;
      }

      boolean settled = !intro && !pageSpin;
      if (settled && this.introWasActive && !this.introAcked) {
         this.introAcked = true;
         this.sendIntroAck();
         this.jumpToRandomPage();
      }

      this.introWasActive = intro;
      long cacheKey = (long)page * 64L + (long)offers;
      if (cacheKey != this.introChipKey) {
         this.introChipKey = cacheKey;
         this.introChipText = page + " / " + offers;
         this.introChipW = Math.max(40, this.font.width(this.introChipText) + 18);
      }

      int chipW = this.introChipW;
      int chipH = 16;
      int cx = this.leftPos + 110;
      int x = cx - chipW / 2;
      int y = this.topPos + 93;
      int pageColor = numberHeat(shownPage, settled);
      int offersColor = numberHeat(shownOffers, settled);
      int dimColor = settled ? -3569091 : scaleAlpha(-3569091, 0.7F);
      String pageText = Integer.toString(shownPage);
      String offersText = Integer.toString(shownOffers);
      String sepText = " / ";
      int wp = this.font.width(pageText);
      int ws = this.font.width(sepText);
      int wo = this.font.width(offersText);
      int totalW = wp + ws + wo;
      int drawX = cx - totalW / 2;
      int textY = y + 4;
      SmoothShapes.roundedRect(g, x, y, chipW, chipH, 3, -653128690);
      SmoothShapes.roundedRect(g, x + 1, y + chipH - 4, chipW - 2, 3, 1, 1426063360);
      SmoothShapes.roundedOutline(g, x, y, chipW, chipH, 3, true, true, 1, 0xA34C4248);
      g.text(this.font, pageText, drawX, textY, pageColor, false);
      g.text(this.font, sepText, drawX + wp, textY, dimColor, false);
      g.text(this.font, offersText, drawX + wp + ws, textY, offersColor, false);
   }

static int numberHeat(int value, boolean settled) {
      float t = Math.min(1.0F, Math.max(0.0F, (float)(value - 1) / 6.0F));
      if (settled) {
         t = 0.55F + t * 0.45F;
      } else {
         t *= 0.85F;
      }

      int r = Math.round(201.0F + 54.0F * t);
      int gg = Math.round(138.0F + 79.0F * t);
      int b = Math.round(61.0F + 59.0F * t);
      return -16777216 | r << 16 | gg << 8 | b;
   }

String fitLine(String line, int maxWidth) {
      return GuiTextCache.fit(this.font, line, maxWidth, "...");
   }

String clip(Component text, int maxWidth) {
      return GuiTextCache.fit(this.font, text.getString(), maxWidth, "...");
   }

@Environment(EnvType.CLIENT)
   class PiglinModeButton extends Button {
      float hover;
      long lastFrameMs = System.currentTimeMillis();

      PiglinModeButton(int x, int y, Component message, Button.OnPress onPress) {
         super(x, y, 40, 12, message, onPress, Button.DEFAULT_NARRATION);
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
         this.extractModeContents(g);
      }

      protected void extractContents(GuiGraphicsExtractor g) {
         this.extractModeContents(g);
      }

      private void extractModeContents(GuiGraphicsExtractor g) {
         long now = System.currentTimeMillis();
         float delta = Math.min(0.05F, Math.max(0.0F, (float)(now - this.lastFrameMs) / 1000.0F));
         this.lastFrameMs = now;
         float follow = 1.0F - (float)Math.exp((double)(-delta * 18.0F));
         float hoverTarget = this.active && (this.isHovered() || this.isFocused()) ? 1.0F : 0.0F;
         this.hover += (hoverTarget - this.hover) * follow;
         int x = this.getX();
         int y = this.getY();
         int width = this.getWidth();
         int height = this.getHeight();
         int background = mixRgb(0xB817151B, 0xCC231F23, this.hover * 0.35F);
         SmoothShapes.roundedRect(g, x, y, width, height, 4, background);
         int outline = mixRgb(0x704C4248, 0xAA66594E, this.hover * 0.35F);
         SmoothShapes.roundedOutline(g, x, y, width, height, 4, true, true, 1, outline);
         int color = mixRgb(0xFFBBA891, 0xFFE0D2C0, this.hover * 0.35F);
         int textWidth = PiglinBarterScreenBase.this.font.width(this.getMessage());
         float centerX = x + width / 2.0F;
         float centerY = y + height / 2.0F;
         g.pose().pushMatrix();
         g.pose().translate(centerX, centerY);
         g.pose().scale(0.9F, 0.9F);
         g.pose().translate(-centerX, -centerY);
         g.text(PiglinBarterScreenBase.this.font, this.getMessage(),
                 x + (width - textWidth) / 2, y + 2, color, false);
         g.pose().popMatrix();
      }
   }

@Environment(EnvType.CLIENT)
   class PiglinArrowButton extends Button {
      final int icon;
      float hover;
      float presence = 1.0F;
      long pressedAtMs;
      long lastFrameMs = System.currentTimeMillis();

      public PiglinArrowButton(int x, int y, int icon, Button.OnPress onPress) {
         super(x, y, 20, 16, Component.empty(), onPress, Button.DEFAULT_NARRATION);
         this.icon = icon;
      }

      public void onClick(MouseButtonEvent event, boolean isDoubleClick) {
         super.onClick(event, isDoubleClick);
         if (this.active) {
            this.pressedAtMs = System.currentTimeMillis();
         }

      }

      protected void extractContents(
              GuiGraphicsExtractor g,
              int mouseX,
              int mouseY,
              float partialTick
      ) {
         this.extractArrowContents(g);
      }

      protected void extractContents(GuiGraphicsExtractor g) {
         this.extractArrowContents(g);
      }

      private void extractArrowContents(GuiGraphicsExtractor g) {
         long now = System.currentTimeMillis();
         float delta = Math.min(0.05F, Math.max(0.0F, (float)(now - this.lastFrameMs) / 1000.0F));
         this.lastFrameMs = now;
         float follow = 1.0F - (float)Math.exp((double)(-delta * 18.0F));
         float hoverTarget = this.active && (this.isHovered() || this.isFocused()) ? 1.0F : 0.0F;
         this.hover += (hoverTarget - this.hover) * follow;
         float presenceTarget = this.active ? 1.0F : 0.34F;
         this.presence += (presenceTarget - this.presence) * Math.min(1.0F, delta * 9.0F);
         float dip = 1.0F - PiglinBarterScreen.easeOutCubic(PiglinBarterScreen.clamp01((float)(now - this.pressedAtMs) / 150.0F));
         int x = this.getX();
         int y = this.getY();
         int width = this.getWidth();
         int height = this.getHeight();
         float lift = 1.4F * this.hover - 2.0F * dip;
         g.pose().pushMatrix();
         g.pose().translate(0.0F, -lift);
         int arrowColor = PiglinBarterScreen.mixRgb(PiglinBarterScreen.mixRgb(-3569091, -9864, this.hover), -12964830, 1.0F - this.presence);
         PiglinBarterScreenBase.drawLavaFrame(g, x, y, width, height, 4, 1);
         g.pose().pushMatrix();
         g.pose().translate((this.icon == 8 ? 1.0F : -1.0F) * this.hover * 0.8F, 0.0F);
         GuiIcons.drawCentered(g, this.icon, x, y, width, height, arrowColor);
         g.pose().popMatrix();
         g.pose().popMatrix();
      }
   }

}
