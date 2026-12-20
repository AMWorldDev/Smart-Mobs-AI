package com.smartanimals.client.history;

import com.smartanimals.client.GuiCacheCore;
import com.smartanimals.client.GuiIcons;
import com.smartanimals.client.GuiTextCache;
import com.smartanimals.client.SmoothShapes;
import com.smartanimals.network.PiglinFavoritesClient;
import com.smartanimals.util.MessageSource;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import static org.lwjgl.sdl.SDLMouse.SDL_BUTTON_LEFT;
import static org.lwjgl.sdl.SDLMouse.SDL_BUTTON_MIDDLE;

@Environment(EnvType.CLIENT)
public class MessageHistoryScreen extends MessageHistoryScreenBase {

   private static final int NAV_W = 94;

   private static final long VIEW_SLIDE_MS = 220L;
   private static final float VIEW_SLIDE_PX = 7.0F;

   private static final long STAGGER_STEP_MS = 22L;

   private static final int[] TAB_ICONS = new int[]{
           GuiIcons.GLOBE, GuiIcons.CRATE, GuiIcons.BUBBLE, GuiIcons.BOOK};

   private static final Component LABEL_TIP_DETAIL;
   private static final Component LABEL_STUDY_DETAIL;
   private static final Component LABEL_SECTION_TIP;
   private static final Component LABEL_SECTION_STUDY;

   private int[] filterWidths = new int[3];
   private boolean filterLabelsCompact;

   private boolean sortLabelShort;

   private float pfBtnHover;

   private boolean compactLayout;
   private int navWidth;
   private int navButtonX;
   private int navButtonY;
   private int navButtonW;
   private int navButtonH;
   private int navItemsX;
   private int navItemsY;
   private final SpringValue tabYInd = new SpringValue(-1.0F);
   private boolean tabYInitialized;
   private float viewContentA = 1.0F;
   private long viewContentEnterMs;
   private int viewContentDirection = 1;

   public MessageHistoryScreen() {
      super(Component.translatable("gui.smartanimals.history.title"));
      String here = MessageHistoryManager.get().currentArchiveId();
      if (here != null) {
         this.showWorlds = false;
         this.selectedArchiveId = here;
         this.selectedEntries = MessageHistoryManager.get().entriesFor(here);
      }

   }

   int cardX() {
      return 22;
   }

   int cardY() {
      return 14 + Math.round(this.cardLift);
   }

   int cardW() {
      return Math.max(140, this.width - 44);
   }

   int cardH() {
      return Math.max(140, this.height - 28);
   }

   private int navW() {
      return this.compactLayout ? Math.min(NAV_W, Math.max(56, this.cardW() / 4)) : this.navWidth;
   }

   private boolean verticalTabs() {
      return this.compactLayout;
   }

   int listLeft() {
      return this.cardX() + 12 + (this.verticalTabs() ? this.navW() : 0);
   }

   int tabY() {
      return this.headY() + (this.verticalTabs() ? 32 : 16 + 5);
   }

   int searchY() {
      return this.verticalTabs() ? this.tabY() : this.tabY() + 20 + 5;
   }

   int rowPitch() {
      return !this.showTips && !this.showStudy ? 22 : 46;
   }

   int tabW() {
      int vc = this.visibleTabCount();
      return (this.listRight() - this.listLeft() - (vc - 1) * 6) / vc;
   }

   int tabX(int slot) {
      return this.listLeft() + slot * (this.tabW() + 6);
   }

   private int navTabX(int slot) {
      return this.navItemsX;
   }

   private int navTabY(int slot) {
      return this.navItemsY + slot * 25;
   }

   private int navTabW() {
      return this.navW();
   }

   private int navTabH() {
      return 21;
   }

   private int contentWidth() {
      return this.listRight() - this.listLeft();
   }

   private int filterChipGap() {
      return this.verticalTabs() ? 5 : 6;
   }

   private boolean filtersBesideSearch() {
      if (!this.verticalTabs() || !this.showFilterRow()) {
         return false;
      }
      int sortRoom = this.sortOnSearchRow() ? this.sortButtonWidth() + 6 : 0;
      return this.filtersWidth() + 6 + 72 + sortRoom <= this.contentWidth();
   }

   private boolean sortOnSearchRow() {
      return this.verticalTabs() || !this.showFilterRow();
   }

   private int sortLabelMode() {
      if (this.contentWidth() < 160) {
         return 0;
      }
      if (!this.verticalTabs() || this.contentWidth() >= 480) {
         return 2;
      }
      return this.contentWidth() >= 300 ? 1 : 0;
   }

   private String sortLabelKey() {
      int mode = this.sortLabelMode();
      String order = this.sortAscending ? "oldest" : "newest";
      return "gui.smartanimals.history.sort_" + order + (mode == 2 ? "" : "_short");
   }

   private int sortButtonWidth() {
      int mode = this.sortLabelMode();
      if (mode == 0) {
         return 20;
      }
      String suffix = mode == 2 ? "" : "_short";
      int newest = GuiTextCache.width(this.font,
              tr("gui.smartanimals.history.sort_newest" + suffix));
      int oldest = GuiTextCache.width(this.font,
              tr("gui.smartanimals.history.sort_oldest" + suffix));
      return Math.max(newest, oldest) + 22;
   }

   private void ensureFilterLabels() {
      long epoch = GuiCacheCore.get().epoch();
      boolean compact = this.verticalTabs();
      if (!this.filterLabelsValid || this.filterLabelsEpoch != epoch
              || this.filterLabelsCompact != compact) {
         this.filterLabels[0] = tr("gui.smartanimals.history.filter_all");
         this.filterLabels[1] = tr("gui.smartanimals.history.filter_mob");
         this.filterLabels[2] = tr(compact
                 ? "gui.smartanimals.history.filter_system_short"
                 : "gui.smartanimals.history.filter_system");
         for (int i = 0; i < 3; ++i) {
            this.filterWidths[i] = Math.max(compact ? 38 : 44,
                    GuiTextCache.width(this.font, this.filterLabels[i]) + (compact ? 22 : 24));
         }
         this.filterLabelsCompact = compact;
         this.filterLabelsValid = true;
         this.filterLabelsEpoch = epoch;
      }
   }

   private int filtersWidth() {
      if (!this.showFilterRow()) {
         return 0;
      }
      this.ensureFilterLabels();
      return this.filterWidths[0] + this.filterWidths[1] + this.filterWidths[2]
              + this.filterChipGap() * 2;
   }

   private int searchLeft() {
      return this.listLeft() + (this.filtersBesideSearch() ? this.filtersWidth() + 6 : 0);
   }

   private int searchRight() {
      return this.listRight() - (this.sortOnSearchRow() ? this.sortButtonWidth() + 6 : 0);
   }

   boolean worldsTabVisible() {
      return !this.inWorld();
   }

   private void layoutSearchBox() {
      if (this.searchBox == null) {
         return;
      }
      int textInset = 18;
      int fieldX = this.searchLeft();
      int fieldW = Math.max(28, this.searchRight() - fieldX);
      this.searchBox.setX(fieldX + textInset);
      this.searchBox.setY(this.searchY() + 3);
      this.searchBox.setWidth(Math.max(12, fieldW - textInset - 18));
   }

   private boolean searchFocused() {
      return this.searchBox != null
              && this.getFocused() == this.searchBox
              && this.searchBox.isFocused();
   }

   private boolean overSearchPlate(double x, double y) {
      if (this.searchBox == null) {
         return false;
      }
      int left = this.searchLeft();
      int width = Math.max(28, this.searchRight() - left);
      return contains((int)x, (int)y, left, this.searchY(), width, SEARCH_H);
   }

   private long worldActivity(MessageHistoryManager.WorldIndex world) {
      synchronized (MessageHistoryManager.get()) {
         return world.latestActivity();
      }
   }

   private void resolveSelectedArchive() {
      if (this.showWorlds || this.selectedArchiveId != null
              || MessageHistoryManager.get().isLoadingAllWorlds()) {
         return;
      }
      String id = this.preferredArchiveId();
      if (id != null) {
         this.selectedArchiveId = id;
         this.selectedEntries = MessageHistoryManager.get().entriesFor(id);
         this.markRowsDirty();
      }
   }

   private void beginViewTransition() {
      this.viewContentEnterMs = System.currentTimeMillis();
      this.viewContentA = 0.0F;
      this.viewContentDirection = -this.viewContentDirection;
      this.viewOff = VIEW_SLIDE_PX * this.viewContentDirection;
   }

   private void drawHeaderTitle(GuiGraphicsExtractor g, int x, int y, int color, int maxW) {
      if (maxW >= 20) {
         String key = this.showStudy ? "gui.smartanimals.history.study_title"
                 : this.showTips ? "gui.smartanimals.history.chat_tips"
                 : this.showWorlds ? TAB_KEYS[0]
                 : "gui.smartanimals.history.title";
         String label = this.ellipsis(GuiTextCache.localized(key), maxW);
         g.text(this.font, label, x, y, color);
      }
   }

   public void extractRenderState(GuiGraphicsExtractor g) {
      this.extractRenderState(
              g,
              com.smartanimals.client.ClientWidgetCompat.mouseX(),
              com.smartanimals.client.ClientWidgetCompat.mouseY(),
              0.0F
      );
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      this.extractParentState(g, mouseX, mouseY, partialTick);
      int overlayMouseX = mouseX;
      int overlayMouseY = mouseY;
      if (this.piglinFavoritesOpen) {
         mouseX = -1;
         mouseY = -1;
      }

      long ms = System.currentTimeMillis();
      if (this.lastMs == 0L) {
         this.lastMs = ms;
      }

      this.frameDt = clamp((float)(ms - this.lastMs) / 16.6667F, 0.25F, 3.0F);
      this.lastMs = ms;
      this.rowRefCount = 0;
      float cardIn = easeOutExpo(clamp01((float)(ms - this.openTime) / 420.0F));
      this.cardLift = (1.0F - cardIn) * 10.0F;
      this.layoutSearchBox();
      this.drawCardBackdrop(g, cardIn);
      float head = easeOutExpo(clamp01((float)(ms - this.openTime - 60L) / 420.0F));
      int headA = (int)(head * 255.0F);
      int hy = this.headY();
      Objects.requireNonNull(this.font);
      int textY = hy + (16 - 9) / 2;
      this.backVisible = this.worldsTabVisible() && !this.showWorlds && this.selectedArchiveId != null;
      int titleX = this.listLeft();
      if (this.backVisible) {
         String backLabel = GuiTextCache.localized("gui.smartanimals.history.back");
         int bw = 18 + GuiTextCache.width(this.font, backLabel);
         int bx = this.listLeft() - 4;
         boolean bHover = !this.detailOpen && contains(mouseX, mouseY, bx, hy, bw, 16);
         this.backHover = spring(this.backHover, bHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
         float bh = this.backHover;
         if (bh > 0.02F) {
            softShadow(g, bx, hy, bw, 16, 6, (int)((float)headA * (0.1F + 0.24F * bh)));
         }

         fillRounded(g, bx, hy, bw, 16, 6, argb(headA, mix(2822685, 4069414, bh)));
         this.drawBorder(g, bx, hy, bw, 16, argb(headA, mix(5907506, 16731469, bh)));
         GuiIcons.draw(g, 6, bx + 3, hy + 2, argb(headA, mix(11570838, 16756912, bh)));
         g.text(this.font, backLabel, bx + 15, textY, argb(headA, mix(15588317, 16777215, bh)));
         this.backX0 = bx;
         this.backY0 = hy;
         this.backX1 = bx + bw;
         this.backY1 = hy + 16;
         titleX = Math.max(this.listLeft(), bx + bw + 6);
      } else {
         this.backHover = spring(this.backHover, 0.0F, 0.35F, this.frameDt);
      }

      this.drawTabs(g, mouseX, mouseY, headA);
      if (this.searchBox != null) {
         int sy = this.searchY();
         int sx = this.searchLeft();
         int sx1 = this.searchRight();
         int sw = Math.max(28, sx1 - sx);
         this.searchGlow = spring(this.searchGlow, this.searchFocused() ? 1.0F : 0.0F, 0.32F, this.frameDt);
         float sg = this.searchGlow;
         if (sg > 0.02F) {
            softShadow(g, sx, sy, sw, 18, 6,
                    (int)((float)headA * (0.22F + 0.24F * sg)));
         }

         fillRounded(g, sx, sy, sw, 18, 6, argb((int)((float)headA * 0.72F), mix(1444369, 2034452, sg)));
         SmoothShapes.fadedVeil(g, sx + 6, sy + 1, sw - 12, 16, 197126, (int)((float)headA * 0.16F), true);
         this.drawBorder(g, sx, sy, sw, 18, argb((int)((float)headA * (0.55F + 0.4F * sg)), 16731469));
         GuiIcons.draw(g, 4, sx + 3, sy + 3, argb(headA, mix(11570838, 16756912, sg)));
         com.smartanimals.client.ClientWidgetCompat.extractRenderState(
                 this.searchBox, g, mouseX, mouseY, partialTick);
         this.searchClearValid = false;
         if (!this.filter.isEmpty()) {
            int cx = sx + sw - 15;
            int cy = sy + 4;
            boolean scHover = !this.detailOpen
                    && contains(mouseX, mouseY, cx - 1, cy - 1, 12, 12);
            fillRounded(g, cx - 1, cy - 1, 12, 12, 4,
                    argb((int)((float)headA * (scHover ? 0.5F : 0.26F)), 4069414));
            GuiIcons.drawCentered(g, 5, cx - 1, cy - 1, 12, 12,
                    argb(headA, scHover ? 16777215 : 11570838));
            this.searchClearX0 = cx - 1;
            this.searchClearY0 = cy - 1;
            this.searchClearX1 = cx + 11;
            this.searchClearY1 = cy + 11;
            this.searchClearValid = true;
         }
      }

      this.sortValid = false;
      this.drawFilterRow(g, mouseX, mouseY, headA);

      List<Row> rows = this.getRows();
      int viewportH = this.listBottom() - this.listTop();
      int sOff = this.syncScrollState(rows.size(), viewportH);

      int favCount = PiglinFavoritesClient.getCount();
      String favCountText = favCount > 0 ? String.valueOf(favCount) : "";
      int favButtonW = 26 + (favCount > 0 ? GuiTextCache.width(this.font, favCountText) + 3 : 0);
      int favButtonH = 16;
      long pfEpoch = GuiCacheCore.get().epoch();
      if (this.pfHeaderLabel == null || this.pfHeaderLabelCount != favCount || this.pfHeaderLabelEpoch != pfEpoch) {
         this.pfHeaderLabelEpoch = pfEpoch;
         this.pfHeaderLabelCount = favCount;
         this.pfHeaderLabel = tr("gui.smartanimals.history.pf_title")
                 + (favCount > 0 ? " (" + favCount + ")" : "");
      }
      int controlsLeft = this.drawHeaderControls(g, mouseX, mouseY, rows.size(), headA, hy,
              this.verticalTabs() ? 0 : favButtonW);
      if (this.verticalTabs()) {
         this.drawHistoryNavigation(g, mouseX, mouseY, headA, ms);
      } else {
         this.drawFavoritesButton(g, mouseX, mouseY, headA, hy, favButtonW, favButtonH);
      }
      this.drawHeaderTitle(g, titleX, textY, argb(headA, 16777215),
              Math.max(0, controlsLeft - 10 - titleX));

      this.viewOff = (1.0F - easeOutQuint(clamp01(
              (float)(ms - this.viewContentEnterMs) / VIEW_SLIDE_MS))) * VIEW_SLIDE_PX
              * this.viewContentDirection;
      this.viewContentA = easeOutExpo(clamp01(
              (float)(ms - this.viewContentEnterMs) / VIEW_SLIDE_MS));
      int rowOffset = (int)Math.floor((double)this.viewOff);
      float subY = this.viewOff - (float)rowOffset - (this.scrollPos - (float)sOff);
      if (this.showTips || this.showStudy) {
         this.drawTipsBackdrop(g, cardIn);
      }

      g.enableScissor(this.listLeft(), this.listTop(), this.listRight(), this.listBottom());
      g.pose().pushMatrix();
      g.pose().translate(0.0F, subY);
      int rowPitch = this.rowPitch();
      int firstRow = Math.max(0, Math.floorDiv(sOff, rowPitch) - 1);
      int lastRow = Math.min(rows.size() - 1, (sOff + viewportH + rowPitch) / rowPitch);

      for(int i = firstRow; i <= lastRow; ++i) {
         this.drawRow(g, (Row)rows.get(i), i, this.listTop() + i * rowPitch - sOff + rowOffset, mouseX, mouseY, ms, subY);
      }

      g.pose().popMatrix();
      g.disableScissor();
      this.drawListVeils(g, viewportH, cardIn);
      if (rows.isEmpty()) {
         float ea = easeOutExpo(clamp01((float)(ms - this.viewContentEnterMs - 120L) / 360.0F));
         this.drawEmptyState(g, ea);
      }

      this.drawScrollBar(g, rows.size(), viewportH, mouseX, mouseY, cardIn);
      this.drawActionFlash(g, ms, cardIn);
      this.drawFooterPills(g, mouseX, mouseY, ms, rows.isEmpty());
      if (this.footerActive) {
         String selectLabel = GuiTextCache.localized(this.showStudy
                 ? "gui.smartanimals.history.hint_study"
                 : "gui.smartanimals.history.hint_select");
         String browseLabel = GuiTextCache.localized("gui.smartanimals.history.hint_scroll");
         int w1 = GuiTextCache.width(this.font, selectLabel);
         int w2 = GuiTextCache.width(this.font, browseLabel);
         int mid = (this.listLeft() + this.listRight()) / 2;
         boolean hasButtons = this.footerClearVisible || this.footerRestoreVisible || this.footerClnVisible;
         boolean both = !hasButtons || w1 + 9 + w2 <= this.footerEdge - 10 - this.listLeft();
         int startX = hasButtons ? this.listLeft() : mid - (w1 + 9 + (both ? w2 : 0)) / 2;
         int room = Math.max(0, (hasButtons ? this.footerEdge - 10 : this.listRight() - 6) - startX);
         String selectText = room > 0 ? this.ellipsis(selectLabel, room) : "";
         w1 = GuiTextCache.width(this.font, selectText);
         String browseText = both && room - w1 - 9 > 0
                 ? this.ellipsis(browseLabel, room - w1 - 9) : "";
         int faint = argb((int)(this.footerFootA * 218.0F), 11570838);
         if (!selectText.isEmpty()) {
            g.text(this.font, selectText, startX, this.footerFootY, faint);
         }
         if (both && !browseText.isEmpty()) {
            int var81 = startX + w1 + 4;
            Objects.requireNonNull(this.font);
            drawDot(g, var81, this.footerFootY + 9 / 2, argb((int)(this.footerFootA * 90.0F), 16731469));
            g.text(this.font, browseText, startX + w1 + 9, this.footerFootY, faint);
         }
      }

      this.drawScreenOverlays(g, mouseX, mouseY, ms, cardIn, overlayMouseX, overlayMouseY);
   }

   private void drawFilterRow(GuiGraphicsExtractor g, int mouseX, int mouseY, int headA) {
      long ms = System.currentTimeMillis();
      boolean besideSearch = this.filtersBesideSearch();
      int chipH = 16;
      int chipY = besideSearch ? this.searchY() + 1 : this.filterY() + 1;
      if (this.showFilterRow()) {
         this.ensureFilterLabels();
         int x = this.listLeft();
         String[] labels = this.filterLabels;
         for (int i = 0; i < 3; ++i) {
            int w = this.filterWidths[i];
            boolean hov = !this.detailOpen && contains(mouseX, mouseY, x, chipY, w, chipH);
            this.chipHover[i] = spring(this.chipHover[i], hov ? 1.0F : 0.0F, 0.35F, this.frameDt);
            this.chipActive[i] = spring(this.chipActive[i], this.sourceFilter == i ? 1.0F : 0.0F, 0.3F, this.frameDt);
            float act = this.chipActive[i];
            float hv = Math.max(this.chipHover[i], act * 0.85F);
            if (act > 0.02F) {
               softShadow(g, x, chipY, w, chipH, 6,
                       (int)((float)headA * (0.18F + 0.24F * act)));
            }
            fillRounded(g, x, chipY, w, chipH, 6,
                    argb((int)((float)headA * 0.90F), mix(2822685, 4069414, hv)));
            this.drawBorder(g, x, chipY, w, chipH,
                    argb((int)((float)headA * (0.50F + 0.42F * hv)), mix(5907506, 16756912, hv)));
            if (act > 0.02F) {
               SmoothShapes.circle(g, x + 6.5F, chipY + chipH / 2.0F,
                       1.0F + 0.5F * act, argb((int)((float)headA * 0.95F * act), 16756912));
            }
            int textX = x + 12;
            int textW = Math.max(6, x + w - 6 - textX);
            g.text(this.font, this.ellipsis(labels[i], textW), textX,
                    chipY + (chipH - 9) / 2,
                    argb((int)((float)headA * (0.94F + 0.06F * act)),
                            mix(16643059, 16777215, Math.max(hv, act * 0.35F))), false);
            this.filterChipBounds[i][0] = x;
            this.filterChipBounds[i][1] = chipY;
            this.filterChipBounds[i][2] = x + w;
            this.filterChipBounds[i][3] = chipY + chipH;
            x += w + this.filterChipGap();
         }
      }

      int mode = this.sortLabelMode();
      boolean shortLabel = mode != 2;
      long sortEpoch = GuiCacheCore.get().epoch();
      if (!this.sortLabelValid || this.sortLabelEpoch != sortEpoch
              || this.sortLabelShort != shortLabel) {
         this.sortLabel = tr(this.sortLabelKey());
         this.sortLabelValid = true;
         this.sortLabelEpoch = sortEpoch;
         this.sortLabelShort = shortLabel;
      }
      int sortW = this.sortButtonWidth();
      int sortX = this.listRight() - sortW;
      int sortY = this.sortOnSearchRow() ? this.searchY() : chipY;
      int sortH = this.sortOnSearchRow() ? SEARCH_H : chipH;
      this.sortX0 = sortX;
      this.sortX1 = sortX + sortW;
      this.sortY0 = sortY;
      this.sortY1 = sortY + sortH;
      this.sortValid = true;
      boolean hov = !this.detailOpen && contains(mouseX, mouseY, sortX, sortY, sortW, sortH);
      this.sortHover = spring(this.sortHover, hov ? 1.0F : 0.0F, 0.34F, this.frameDt);
      fillRounded(g, sortX, sortY, sortW, sortH, mode == 0 ? 5 : 6,
              argb(headA, mix(2822685, 4069414, this.sortHover)));
      this.drawBorder(g, sortX, sortY, sortW, sortH,
              argb(headA, mix(5907506, 16756912, this.sortHover)));
      int iconX = mode == 0 ? sortX + (sortW - 12) / 2 : sortX + 4;
      int iconY = sortY + (sortH - 12) / 2;
      GuiIcons.draw(g, this.sortAscending ? 6 : 8, iconX, iconY,
              argb(headA, mix(11570838, 16756912, this.sortHover)));
      if (mode != 0) {
         int textX = sortX + 19;
         g.text(this.font, this.ellipsis(this.sortLabel, Math.max(6, sortW - 23)),
                 textX, sortY + (sortH - 9) / 2,
                 argb(headA, mix(16643059, 16777215, this.sortHover)), false);
      }
      if (hov) {
         g.setTooltipForNextFrame(Component.translatable("gui.smartanimals.history.sort_tip"), mouseX, mouseY);
      }
   }

   private void drawHistoryNavigation(GuiGraphicsExtractor g, int mouseX, int mouseY, int headA, long ms) {
      int navTop = this.headY() + 24;
      int navH = Math.max(0, this.listBottom() - navTop);
      fillRounded(g, this.cardX() + 5, navTop, this.navW() + 10, navH, 7,
              argb((int)(headA * 0.19F), 1186602));

      this.navButtonX = this.cardX() + 10;
      this.navButtonY = navTop;
      this.navButtonW = this.navW();
      this.navButtonH = 16;
      this.navItemsX = this.navButtonX;
      this.navItemsY = this.navButtonY + this.navButtonH + 12;
      int favCount = PiglinFavoritesClient.getCount();
      String label = tr("gui.smartanimals.history.pf_short")
              + (favCount > 0 ? "  " + favCount : "");
      boolean hover = !this.detailOpen && contains(mouseX, mouseY,
              this.navButtonX, this.navButtonY, this.navButtonW, this.navButtonH);
      this.pfBtnHover = spring(this.pfBtnHover, hover ? 1.0F : 0.0F, 0.34F, this.frameDt);
      float lift = this.pfBtnHover;
      int y = this.navButtonY - Math.round(lift);
      if (lift > 0.02F) {
         softShadow(g, this.navButtonX, y, this.navButtonW, this.navButtonH, 5,
                 (int)(headA * (18.0F + 40.0F * lift)));
      }
      fillRounded(g, this.navButtonX, y, this.navButtonW, this.navButtonH, 5,
              argb(headA, mix(1712947, 3050292, lift)));
      this.drawBorder(g, this.navButtonX, y, this.navButtonW, this.navButtonH,
              argb(headA, mix(0x5A2432, 0xFFB0B0, lift)));
      GuiIcons.drawSized(g, GuiIcons.STAR, this.navButtonX + 5, y + 1, 14,
              argb(headA, mix(0xFFB0B0, 16777215, lift)));
      g.text(this.font, this.ellipsis(label, this.navButtonW - 27),
              this.navButtonX + 22, y + 4,
              argb(headA, mix(0xFFB0B0, 16777215, lift)), false);
      this.pfBtnX0 = this.navButtonX;
      this.pfBtnY0 = this.navButtonY;
      this.pfBtnX1 = this.navButtonX + this.navButtonW;
      this.pfBtnY1 = this.navButtonY + this.navButtonH;
      this.pfBtnValid = true;
      if (hover) {
         g.setTooltipForNextFrame(Component.literal(this.pfHeaderLabel), mouseX, mouseY);
      }

      int active = this.activeTab();
      int indicatorSlot = this.slotForLogical(active);
      float targetY = (float)this.navTabY(indicatorSlot);
      if (!this.tabYInitialized) {
         this.tabYInd.set(targetY);
         this.tabYInitialized = true;
      }
      this.tabYInd.update(targetY, 0.31F, 0.76F, this.frameDt);
      float indicatorY = this.tabYInd.value;
      int iy = (int)Math.floor(indicatorY);
      float sub = indicatorY - iy;
      g.pose().pushMatrix();
      g.pose().translate(0.0F, sub);
      fillRounded(g, this.navItemsX, iy, this.navTabW(), this.navTabH(), 5,
              argb((int)(headA * 0.92F), 1929669));
      this.drawBorder(g, this.navItemsX, iy, this.navTabW(), this.navTabH(),
              argb((int)(headA * 0.82F), 16731469));
      fillRounded(g, this.navItemsX, iy + 4, 2, this.navTabH() - 8, 1,
              argb(headA, 16756912));
      g.pose().popMatrix();

      int slots = this.visibleTabCount();
      for (int slot = 0; slot < slots; ++slot) {
         int t = this.logicalForSlot(slot);
         boolean selected = t == active;
         boolean hv = !this.detailOpen && contains(mouseX, mouseY,
                 this.navTabX(slot), this.navTabY(slot), this.navTabW(), this.navTabH());
         this.tabHover[t] = spring(this.tabHover[t], hv ? 1.0F : 0.0F, 0.34F, this.frameDt);
         this.tabActive[t] = spring(this.tabActive[t], selected ? 1.0F : 0.0F, 0.3F, this.frameDt);
         float enter = easeOutExpo(clamp01((float)(ms - this.openTime - 70L - (long)t * 42L) / 360.0F));
         float alpha = 0.4F + 0.6F * enter;
         float tabLift = this.tabHover[t];
         int y0 = this.navTabY(slot) - Math.round(tabLift * 0.6F);
         int color = mix(mix(15588317, 16777215, this.tabHover[t]), 16777215, this.tabActive[t]);
         GuiIcons.drawSized(g, TAB_ICONS[t], this.navTabX(slot) + 6, y0 + 3, 14,
                 argb((int)(headA * alpha), color));
         String labelText = this.ellipsis(GuiTextCache.localized(TAB_KEYS[t]),
                 this.navTabW() - 31);
         g.text(this.font, labelText, this.navTabX(slot) + 25, y0 + 6,
                 argb((int)(headA * alpha), color), false);
         this.tabBounds[t][0] = this.navTabX(slot);
         this.tabBounds[t][1] = this.navTabY(slot);
         this.tabBounds[t][2] = this.navTabX(slot) + this.navTabW();
         this.tabBounds[t][3] = this.navTabY(slot) + this.navTabH();
      }
   }

   private void drawFavoritesButton(GuiGraphicsExtractor g, int mouseX, int mouseY,
                                    int headA, int y, int w, int h) {
      int x = this.gearX0 - 8 - w;
      this.pfBtnX0 = x;
      this.pfBtnY0 = y;
      this.pfBtnX1 = x + w;
      this.pfBtnY1 = y + h;
      this.pfBtnValid = true;
      boolean hover = !this.detailOpen && contains(mouseX, mouseY, x, y, w, h);
      this.pfBtnHover = spring(this.pfBtnHover, hover ? 1.0F : 0.0F, 0.35F, this.frameDt);
      float lift = this.pfBtnHover;
      int py = y - Math.round(lift);
      if (lift > 0.02F) {
         softShadow(g, x, py, w, h, 6, (int)(headA * (0.1F + 0.24F * lift)));
      }
      fillRounded(g, x, py, w, h, 4, argb(headA, mix(1712947, 4069414, lift)));
      this.drawBorder(g, x, py, w, h, argb(headA, mix(0x5A2432, 0xFFB0B0, lift)));
      GuiIcons.drawSized(g, GuiIcons.STAR, x + 5, py + 1, 14,
              argb(headA, mix(0xFFB0B0, 16777215, lift)));
      int favCount = PiglinFavoritesClient.getCount();
      if (favCount > 0) {
         String count = String.valueOf(favCount);
         g.text(this.font, count, x + 20, py + (h - 9) / 2,
                 argb(headA, mix(0xFFB0B0, 16777215, lift)), false);
      }
      if (hover) {
         g.setTooltipForNextFrame(Component.literal(this.pfHeaderLabel), mouseX, mouseY);
      }
   }

   private void drawRow(GuiGraphicsExtractor g, Row r, int index, int y, int mouseX, int mouseY, long ms, float renderOffsetY) {
      float raw = clamp01((float)(ms - this.viewContentEnterMs - 28L
              - (long)Math.min(index, STAGGER_MAX_STEPS) * STAGGER_STEP_MS) / 380.0F);
      float ap = easeOutQuint(raw) * this.viewContentA;
      if (!(ap <= 0.001F)) {
         int x0 = this.listLeft();
         int x1 = this.listRight();
         int y0 = y + 1;
         int y1 = y + this.rowPitch() - 3;
         int risePx = Math.round((1.0F - easeOutBack(raw)) * 5.0F);
         int ry0 = y0 + risePx;
         int ry1 = y1 + risePx;
         int renderedY0 = ry0 + Math.round(renderOffsetY);
         int renderedY1 = ry1 + Math.round(renderOffsetY);
         boolean hovered = !this.detailOpen && contains(mouseX, mouseY, x0, renderedY0, x1 - x0, renderedY1 - renderedY0);
         boolean sel = this.detailOpen && index == this.selectedRowIndex;
         this.rowHover[index] = spring(this.rowHover[index], hovered ? 1.0F : 0.0F, 0.38F, this.frameDt);
         float hv = this.rowHover[index];
         this.rowSelect[index] = spring(this.rowSelect[index], sel ? 1.0F : 0.0F, 0.3F, this.frameDt);
         float sv = this.rowSelect[index];
         float dx = (1.0F - ap) * -6.0F + hv * 2.0F;
         float lit = Math.max(hv, sv);
         if (r.kind != MessageHistoryScreen.RowKind.TIP && r.kind != MessageHistoryScreen.RowKind.STUDY) {
            int baseBg = index % 2 == 0 ? 0x172438 : 0x111C2E;
            int bg = mix(mix(baseBg, 0x253A55, hv), 0x1D3A5C, sv);
            int rowA = (int)(ap * 255.0F * 0.66F);
            if (lit > 0.02F) {
               softShadow(g, x0, ry0, x1 - x0, ry1 - ry0, 4,
                       (int)(ap * (30.0F + 74.0F * lit)));
            }

            int hoverLift = Math.round(hv * 0.8F);
            ry0 -= hoverLift;
            ry1 -= hoverLift;
            renderedY0 -= hoverLift;
            renderedY1 -= hoverLift;
            fillRounded(g, x0, ry0, x1 - x0, ry1 - ry0, 4, argb(rowA, bg));
            if (sv > 0.02F) {
               fillRounded(g, x0, ry0, x1 - x0, ry1 - ry0, 4,
                       argb((int)(rowA * 0.35F * sv), 16731469));
            }
            fillRoundedOutline(g, x0, ry0, x1 - x0, ry1 - ry0, 4, true, true, 1,
                    argb((int)((float)rowA * (0.34F + 0.66F * lit)),
                            mix(2767956, 16756912, lit * (0.55F + 0.45F * sv))));

            int textX = x0 + 8 + (int)dx;
            boolean hasIcon = r.icon != null && !r.icon.isEmpty();
            if (hasIcon && ap > 0.05F) {
               fillRounded(g, textX - 2, ry0 + 1, 20, ry1 - ry0 - 2, 4, argb((int)(ap * (26.0F + 46.0F * hv)), 16731469));
               g.item(r.icon, textX, ry0 + (ry1 - ry0 - 16) / 2);
               textX += 24;
            } else {
               textX += 2;
            }

            int settledX = x0 + 8 + (hasIcon && ap > 0.05F ? 24 : 2);
            boolean worldRow = r.kind == MessageHistoryScreen.RowKind.WORLD;
            int subRight = x1 - (worldRow ? 28 : 8);
            String sub = this.ellipsis(r.sub, Math.max(12, subRight - settledX - 20));
            int subW = GuiTextCache.width(this.font, sub);
            int maxTextW = subRight - textX - (subW + 16);
            String title = this.ellipsis(r.title, Math.max(20, maxTextW));
            int var10001 = ry1 - ry0;
            Objects.requireNonNull(this.font);
            int titleY = ry0 + (var10001 - 9) / 2;
            int effectiveTitleColor = argb((int)(ap * 255.0F), mix(16643059, 16777215, lit * 0.3F));
            g.text(this.font, title, textX, titleY, effectiveTitleColor);
            if (!r.sub.isEmpty()) {
               int subColor = argb((int)(ap * (215.0F + 40.0F * hv)), mix(mix(11570838, 15916254, hv), 16756912, sv * 0.75F));
               Font var46 = this.font;
               int var10003 = subRight - subW;
               int var10005 = ry1 - ry0;
               Objects.requireNonNull(this.font);
               g.text(var46, sub, var10003, ry0 + (var10005 - 9) / 2, subColor);
            }

            if (worldRow) {
               int badge = 14;
               int ax = x1 - 6 - badge;
               int ay = ry0 + (ry1 - ry0 - badge) / 2;
               SmoothShapes.circle(g, (double)(ax + badge / 2), (double)(ay + badge / 2), 7.0,
                       argb((int)(ap * (30.0F + 46.0F * hv)), mix(16731469, 16756912, hv)));
               GuiIcons.drawSized(g, 8, ax + 3, ay + 3, 8,
                       argb((int)(ap * (190.0F + 65.0F * hv)), mix(15916254, 16777215, hv)));
            }

            this.registerRowRef(index, r, renderedY0, renderedY1);
         } else {
            this.drawTipCard(g, r, x0, x1, ry0, ry1, ap, hv, sv, ms, dx);
            this.registerRowRef(index, r, renderedY0, renderedY1);
         }
      }
   }

   void softShadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int peak) {
      if (w > 0 && h > 0 && peak > 0) {
         int spread = h < 26 || w < 44 ? 3 : 5;
         SmoothShapes.dropShadow(g, x, y, w, h, radius, spread, 0x060A14,
                 Math.min(180, peak));
      }
   }

   protected void drawDetailPanel(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      long ms = System.currentTimeMillis();
      float out = this.detailOpen ? 0.0F : clamp01((float)(ms - this.detailClosingMs) / 210.0F);
      float settle = 1.0F - out * out;
      float raw = clamp01((float)(ms - this.detailTime) / 340.0F);
      float fade = easeOutExpo(raw) * settle;
      float springIn = easeOutBack(raw);
      g.fill(0, 0, this.width, this.height, argb((int)(fade * 255.0F * 0.46F), 722441));
      String msg = this.detailMsg;
      String mobName = this.detailMobName;
      String when = this.detailWhen;
      int cw = Math.min(400, this.width - 48);
      int cx = (this.width - cw) / 2;
      int inner = cw - 36;
      List<String> msgLines = this.wrap(msg, inner);
      int lineH = 12;
      boolean hasSource = MessageSource.isKnown(this.detailSource);
      boolean journalDetail = this.detailIsTip || this.detailIsStudy;
      boolean showMob = !this.detailIsTip
              && (!this.detailIsStudy || !this.detailMobId.isEmpty());
      boolean canDelete = this.detailEntry != null && !this.detailArchiveId.isEmpty();
      boolean hasCause = !journalDetail
              && this.detailCause != null && !this.detailCause.isEmpty();
      Component detailLabel = this.detailIsStudy
              ? LABEL_STUDY_DETAIL
              : (this.detailIsTip ? LABEL_TIP_DETAIL : LABEL_WHAT_YOU_DID);
      Component sectionLabel = this.detailIsStudy
              ? LABEL_SECTION_STUDY
              : (this.detailIsTip ? LABEL_SECTION_TIP : LABEL_SECTION_MESSAGE);
      int need = 48 + (showMob ? 30 : 0) + (hasCause ? 16 : 0) + (hasSource ? 24 : 0) + 16 + msgLines.size() * lineH + 14 + 12 + (canDelete ? 42 : 18);
      int ch = Math.min(need, this.height - 28);
      int cy = (this.height - ch) / 2;
      float slide = (1.0F - springIn) * 34.0F + (1.0F - settle) * 26.0F;
      int drawY = cy + (int)slide;
      this.detailX0 = cx;
      this.detailY0 = drawY;
      this.detailX1 = cx + cw;
      this.detailY1 = drawY + ch;
      this.detailBoundsValid = true;
      int fr = (int)(fade * 255.0F);
      softShadow(g, cx, drawY, cw, ch, 8, (int)(fade * 132.0F));
      fillRounded(g, cx, drawY, cw, ch, 8, argb((int)(fade * 255.0F * 0.88F), 1510162));
      SmoothShapes.fadedVeil(g, cx + 8, drawY + 8, cw - 16, ch - 8, 656392, (int)((float)fr * 0.26F), false);
      this.drawBorder(g, cx, drawY, cw, ch, argb((int)((float)fr * 0.78F), 16731469));
      fillRounded(g, cx + 1, drawY + 1, cw - 2, 28, 8, true, false, argb((int)((float)fr * 0.7F), 2034709));
      this.hGradient(g, cx + 1, drawY + 1 + 7, cw - 2, 20, argb((int)(fade * 26.0F), 16731469), 0, 8);
      SmoothShapes.fadedBar(g, cx + 8 + 2, drawY + 29, cw - 20, 1, 16731469, (int)(fade * 96.0F));
      float a1 = easeOutQuint(clamp01((float)(ms - this.detailTime - 40L) / 360.0F)) * settle;
      float a2 = easeOutQuint(clamp01((float)(ms - this.detailTime - 150L) / 380.0F)) * settle;
      float a3 = easeOutQuint(clamp01((float)(ms - this.detailTime - 260L) / 380.0F)) * settle;
      int tx = cx + 18;
      int ty = drawY + 9;
      String heading = this.detailTitle.isEmpty() ? detailLabel.getString() : this.detailTitle;
      int whenText = GuiTextCache.width(this.font, this.ellipsis(when, Math.min(110, cw - 110)));
      int headingRight = cx + cw - 24 - whenText;
      g.text(this.font, this.ellipsis(heading, Math.max(20, headingRight - tx - 6)),
              tx, ty, argb((int)(a1 * 255.0F), 16756912));
      g.text(this.font, this.ellipsis(when, Math.min(110, cw - 110)),
              cx + cw - 24 - whenText, ty, argb((int)(a1 * 220.0F), TEXT_DIM));
      int cs = 16;
      this.dcX1 = cx + cw - 5;
      this.dcX0 = this.dcX1 - cs;
      this.dcY0 = drawY + 6;
      this.dcY1 = this.dcY0 + cs;
      this.dcValid = true;
      boolean dcHover = this.detailOpen && contains(mouseX, mouseY, this.dcX0, this.dcY0, cs, cs);
      this.detailCloseHover = spring(this.detailCloseHover, dcHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
      float dch = this.detailCloseHover;
      if (dch > 0.02F) {
         softShadow(g, this.dcX0, this.dcY0, cs, cs, 6, (int)(a1 * 255.0F * 0.32F * dch));
      }

      fillRounded(g, this.dcX0, this.dcY0, cs, cs, 6, argb((int)(a1 * 255.0F * dch), 5906978));
      GuiIcons.drawCentered(g, 5, this.dcX0, this.dcY0, cs, cs, argb((int)(a1 * (190.0F + 65.0F * dch)), mix(11570838, 16777215, dch)));
      if (dcHover) {
         g.setTooltipForNextFrame(TIP_CLOSE, mouseX, mouseY);
      }

      this.ddValid = false;
      if (canDelete) {
         String deleteLabel = tr(armed(this.armDeleteMs, ms) ? "gui.smartanimals.history.delete_confirm" : "gui.smartanimals.history.delete");
         int buttonWidth = Math.min(cw - 30, Math.max(72, GuiTextCache.width(this.font,deleteLabel) + 26));
         this.ddX1 = cx + cw - 18;
         this.ddX0 = this.ddX1 - buttonWidth;
         this.ddY0 = drawY + ch - 36;
         this.ddY1 = this.ddY0 + 20;
         this.ddValid = true;
         boolean deleteArmed = armed(this.armDeleteMs, ms);
         boolean ddHover = this.detailOpen && contains(mouseX, mouseY, this.ddX0, this.ddY0, this.ddX1 - this.ddX0, this.ddY1 - this.ddY0);
         this.detailDeleteHover = spring(this.detailDeleteHover, ddHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
         float ddh = this.detailDeleteHover;
         int ddBg = deleteArmed ? mix(-14270659, -12756649, ddh) : mix(-14931157, -13285048, ddh);
         if (ddh > 0.02F) {
            softShadow(g, this.ddX0, this.ddY0, buttonWidth, 20, 6, (int)(a1 * ddh * 60.0F));
         }

         fillRounded(g, this.ddX0, this.ddY0, buttonWidth, 20, 6, argb((int)(a1 * 255.0F), ddBg));
         if (deleteArmed) {
            float pulse = 0.65F + 0.35F * (float)((double)0.5F + (double)0.5F * Math.sin((double)ms / (double)190.0F));
            this.drawBorder(g, this.ddX0, this.ddY0, buttonWidth, 20, argb((int)(a1 * pulse * 255.0F), -4660776));
         } else {
            this.drawBorder(g, this.ddX0, this.ddY0, buttonWidth, 20, argb((int)(a1 * (0.45F + 0.55F * ddh)), -7648700));
         }

         GuiIcons.draw(g, 9, this.ddX0 + 6, this.ddY0 + 3, argb((int)(a1 * 255.0F), deleteArmed ? -6825519 : mix(16743034, 16777215, ddh)));
         String buttonText = this.ellipsis(deleteLabel, buttonWidth - 29);
         Font var10001 = this.font;
         int var10003 = this.ddX0 + 24;
         int var10004 = this.ddY0;
         Objects.requireNonNull(this.font);
         g.text(var10001, buttonText, var10003, var10004 + (20 - 9) / 2, argb((int)(a1 * 255.0F), deleteArmed ? -18776 : mix(15916767, 16777215, ddh)));
         if (ddHover) {
            g.setTooltipForNextFrame(TIP_DELETE, mouseX, mouseY);
         }
      }

      this.cpValid = false;
      if (this.detailMsg != null && !this.detailMsg.isEmpty()) {
         boolean copied = ms - this.copyFlashMs < 1400L;
         String copyLabel = tr(copied ? "gui.smartanimals.history.copied" : "gui.smartanimals.history.copy");
         int copyW = Math.min(cw - 30, Math.max(56, GuiTextCache.width(this.font,copyLabel) + 22));
         this.cpX1 = canDelete ? this.ddX0 - 8 : cx + cw - 18;
         this.cpX0 = this.cpX1 - copyW;
         this.cpY0 = drawY + ch - 36;
         this.cpY1 = this.cpY0 + 20;
         this.cpValid = true;
         boolean cpHover = this.detailOpen && contains(mouseX, mouseY, this.cpX0, this.cpY0, copyW, 20);
         this.detailCopyHover = spring(this.detailCopyHover, cpHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
         float cph = this.detailCopyHover;
         int cpBg = copied ? mix(-15916253, -13743564, cph) : mix(-15454418, -14530746, cph);
         if (cph > 0.02F) {
            softShadow(g, this.cpX0, this.cpY0, copyW, 20, 6, (int)(a1 * cph * 56.0F));
         }

         fillRounded(g, this.cpX0, this.cpY0, copyW, 20, 6, argb((int)(a1 * 255.0F), cpBg));
         this.drawBorder(g, this.cpX0, this.cpY0, copyW, 20, argb((int)(a1 * (0.45F + 0.55F * cph)), copied ? -10631752 : -11894653));
         int ix = this.cpX0 + 7;
         int iy = this.cpY0 + 6;
         SmoothShapes.roundedOutline(g, ix, iy, 8, 9, 1, true, true, 1, argb((int)(a1 * 200.0F), 12886182));
         SmoothShapes.roundedRect(g, ix + 3, iy - 3, 7, 8, 1, argb((int)(a1 * 230.0F), copied ? -8269628 : -11894653));
         String buttonText = this.ellipsis(copyLabel, copyW - 32);
         Font var80 = this.font;
         int var81 = this.cpX0 + 22;
         int var82 = this.cpY0;
         Objects.requireNonNull(this.font);
         g.text(var80, buttonText, var81, var82 + (20 - 9) / 2, argb((int)(a1 * 255.0F), copied ? -6037292 : mix(15457760, 16777215, cph)));
         if (cpHover) {
            g.setTooltipForNextFrame(Component.translatable(copied ? "gui.smartanimals.history.copied_tip" : "gui.smartanimals.history.copy_tip"), mouseX, mouseY);
         }
      }

      int hintY = drawY + ch - 14;
      int contentBottom = canDelete ? drawY + ch - 40 : hintY - 4;
      Objects.requireNonNull(this.font);
      int sectionLimit = contentBottom - 9;
      ty = drawY + 44;
      if (showMob) {
         ItemStack icon = this.iconForMob(this.detailMobId);
         boolean hasIcon = !icon.isEmpty();
         int iconBox = 26;
         int iconSize = 16;
         int iconY = ty - 2 + (iconBox - iconSize) / 2;
         if (hasIcon) {
            fillRounded(g, tx - 5, ty - 5, iconBox, iconBox, 7, argb((int)(a2 * 56.0F), 16731469));
            this.drawBorder(g, tx - 5, ty - 5, iconBox, iconBox, argb((int)(a2 * 70.0F), mix(5907506, 16731469, 0.3F)));
            g.item(icon, tx - 1, iconY);
         }

         int nameX = tx + (hasIcon ? iconBox + 8 : 0);
         int var10000 = ty - 4;
         Objects.requireNonNull(this.font);
         int nameY = var10000 + (iconBox - 9) / 2;
         String mob = this.ellipsis(mobName, inner - (nameX - tx));
         g.text(this.font, mob, nameX, nameY, argb((int)(a2 * 255.0F), TEXT_MAIN));
         if (hasCause) {
            g.text(this.font, this.ellipsis(this.detailCause, inner - (nameX - tx)),
                    nameX, nameY + 11, argb((int)(a2 * 255.0F), ACCENT_BRIGHT));
            ty += iconBox + 16;
         } else {
            ty += iconBox + 4;
         }
      } else if (hasCause) {
         g.text(this.font, this.ellipsis(this.detailCause, inner), tx, ty,
                 argb((int)(a2 * 255.0F), ACCENT_BRIGHT));
         ty += 16;
      }

      if (hasSource) {
         boolean mobSpoke = this.detailSource == 1;
         String label = tr("gui.smartanimals.history.source_label");
         int labelW = GuiTextCache.width(this.font,label);
         int sourceGap = 5;
         String who = this.ellipsis(mobSpoke ? mobName : tr("gui.smartanimals.history.source_system"), inner - labelW - sourceGap - 12);
         Objects.requireNonNull(this.font);
         int chipH = 9 + 7;
         int chipW = Math.min(inner, labelW + sourceGap + GuiTextCache.width(this.font,who) + 18);
         fillRounded(g, tx - 4, ty, chipW, chipH, 7, argb((int)(a2 * 48.0F), 16731469));
         g.text(this.font, label, tx + 5, ty + 4, argb((int)(a2 * 220.0F), 16756912));
         g.text(this.font, who, tx + 5 + labelW + sourceGap, ty + 4, argb((int)(a2 * 255.0F), mobSpoke ? TEXT_MAIN : 15588317));
         ty += chipH + 8;
      }

      int sectionHead = 15 + lineH;
      int wantMsg = 15 + msgLines.size() * lineH + 10;
      int avail = sectionLimit - ty;
      int msgLimit = sectionLimit;
      if (wantMsg > avail) {
         msgLimit = ty + Math.min(wantMsg, Math.max(sectionHead, avail));
      }

      ty += 8;
      ty = this.drawSection(g, sectionLabel, msgLines, tx, ty, inner, (int)(a2 * 255.0F), lineH, msgLimit);

      g.text(this.font, this.ellipsis(tr("gui.smartanimals.history.hint_dismiss"), inner), tx, hintY, argb((int)(fade * 150.0F), TEXT_FAINT));
   }

   static {
      LABEL_TIP_DETAIL = Component.translatable("gui.smartanimals.history.tip_detail");
      LABEL_STUDY_DETAIL = Component.translatable("gui.smartanimals.history.study_detail");
      LABEL_SECTION_TIP = Component.translatable("gui.smartanimals.history.section_tip");
      LABEL_SECTION_STUDY = Component.translatable("gui.smartanimals.history.section_study");
   }

   @Override
   void beforeGetRows() {
      this.resolveSelectedArchive();
   }

   @Override
   boolean loadEntriesOnArchiveTab(boolean wasNull) {
      return this.selectedArchiveId != null;
   }

   @Override
   boolean tipCardButtonsActive(float hv, boolean study) {
      return hv > 0.02F;
   }

   @Override
   boolean dragButtonAccepted(int button) {
      return button == SDL_BUTTON_LEFT;
   }

   @Override
   boolean scrollButtonAccepted(int button) {
      return button == SDL_BUTTON_LEFT;
   }

   @Override
   boolean cleanupScrollConsumes() {
      return true;
   }

   @Override
   boolean worldIconCacheable(ItemStack stack) {
      return true;
   }

   @Override
   boolean mobIconCacheable(ItemStack stack) {
      return true;
   }

   @Override
   ItemStack mobEggIcon(EntityType<?> type, String mobId) {
      Optional<Holder<Item>> egg = SpawnEggItem.byId(type);
      return egg.isPresent() ? safeStack((Item)((Holder)egg.get()).value()) : ItemStack.EMPTY;
   }

   @Override
   long emptyStateEnterMs() {
      return this.viewContentEnterMs;
   }

   @Override
   void drawEmptyIcon(GuiGraphicsExtractor g, int cx, float cy, float ea) {
      GuiIcons.drawSized(g, TAB_ICONS[this.activeTab()], cx - 8, (int)(cy - 8.0F),
              16, argb((int)(ea * 200.0F), 16731469));
   }

   @Override
   void resetViewEnter() {
      this.beginViewTransition();
      this.clearFocus();
   }

   @Override
   Comparator<MessageHistoryManager.WorldIndex> worldSortKey() {
      return Comparator.comparingLong((MessageHistoryManager.WorldIndex w) -> this.worldActivity(w));
   }

   @Override
   String tipFilterHay(String tipName, String title, String text, String mob, String mobId) {
      return (title + " " + text + " " + mob + " " + mobId).toLowerCase(Locale.ROOT);
   }

   @Override
   String studyFilterHay(String name, String body, String mob, String mobId) {
      return (name + " " + body + " " + mob + " " + mobId).toLowerCase(Locale.ROOT);
   }

   @Override
   void stampRowArchive(Row r, String archiveId) {
      r.archiveId = archiveId;
   }

   @Override
   int searchBoxInitX() {
      return this.searchLeft() + 18;
   }

   @Override
   int searchBoxInitW() {
      return Math.max(12, Math.max(28, this.searchRight() - this.searchLeft()) - 36);
   }

   @Override
   String normalizeSearchText(String s) {
      return s.toLowerCase(Locale.ROOT);
   }

   @Override
   void registerSearchBox() {
      this.addWidget(this.searchBox);
      this.layoutSearchBox();
   }

   @Override
   void initScreenFields() {
      this.compactLayout = this.width >= 360 && this.height >= 220;
      this.navWidth = NAV_W;
   }

   @Override
   void onOpenTimeFirst() {
      this.viewContentEnterMs = this.openTime;
   }

   @Override
   void onSearchFilterChanged() {
      this.markRowsDirty();
   }

   @Override
   void cleanupPanelShadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int alpha) {
      softShadow(g, x, y, w, h, 6, (int)(alpha * 0.72F));
   }

   @Override
   boolean drawTabsRow() {
      return !this.verticalTabs();
   }

   @Override
   int tabIcon(int t) {
      return TAB_ICONS[t];
   }

   @Override
   int headerBadgeWidth(int textW) {
      return Math.max(74, textW + 16);
   }

   @Override
   int headerBadgeGap(int favButtonW) {
      return 14 + favButtonW;
   }

   @Override
   int headerBadgeTextX(int badgeX, int badgeW, int textW) {
      return badgeX + (badgeW - textW) / 2;
   }

   @Override
   int pressedKeyCode(KeyEvent event) {
      return event.shortcutKey();
   }

   @Override
   boolean escapeKey(KeyEvent event, int key) {
      return event.isEscape();
   }

   @Override
   boolean escapeDismissOverlay() {
      if (this.cleanupOpen) {
         this.cleanupOpen = false;
         this.armCleanupAllMs = 0L;
         this.playClickSound();
         return true;
      }
      return false;
   }

   @Override
   boolean searchInputFocused() {
      return this.searchFocused();
   }

   @Override
   boolean overlaySwallowsKeys() {
      return this.piglinFavoritesOpen || this.cleanupOpen;
   }

   @Override
   boolean tabHotkeysAllowed() {
      return true;
   }

   @Override
   boolean scrollHotkeysAllowed() {
      return true;
   }

   @Override
   Comparator<MessageHistoryManager.WorldIndex> recentWorldOrder() {
      return Comparator.comparingLong((MessageHistoryManager.WorldIndex world) -> this.worldActivity(world))
              .thenComparing(world -> world.archiveId);
   }

   @Override
   boolean filtersShareSearchRow() {
      return this.filtersBesideSearch();
   }

   @Override
   int mcTopButtonPass(MouseButtonEvent event, double mx, double my) {
      if (event.button() == SDL_BUTTON_MIDDLE && !this.detailOpen
              && !this.piglinFavoritesOpen && !this.cleanupOpen) {
         this.clearFocus();
         for (int i = 0; i < this.rowRefCount; ++i) {
            RowRef ref = (RowRef)this.rowRefs.get(i);
            if (mx >= (double)ref.x0 && mx <= (double)ref.x1 && my >= (double)ref.y0 && my <= (double)ref.y1) {
               if (ref.row.kind != RowKind.WORLD) {
                  String text = this.cleanDesc(ref.row.desc);
                  if (text != null && !text.isEmpty()) {
                     Minecraft.getInstance().keyboardHandler.setClipboard(text);
                     this.actionFlashMs = System.currentTimeMillis();
                     this.spawnRipple(mx, my);
                  }
               }
               this.playClickSound();
               return 1;
            }
         }
      }
      if (event.button() != SDL_BUTTON_LEFT) {
         this.clearFocus();
         return this.detailOpen || this.piglinFavoritesOpen || this.cleanupOpen ? 1 : 0;
      }
      return -1;
   }

   @Override
   protected boolean mcPreMainClick(MouseButtonEvent event, boolean isMouseOver, double mx, double my) {
      if (this.mcSearchClearClick(mx, my)) {
         return true;
      }
      if (this.overSearchPlate(mx, my)) {
         this.setFocused(this.searchBox);
         if (this.searchBox.isMouseOver(mx, my)) {
            this.searchBox.mouseClicked(event, isMouseOver);
         }
         return true;
      }
      this.clearFocus();
      return this.mcScreenClick(event, isMouseOver);
   }

   @Override
   protected boolean mcRowHit(RowRef ref, double mx, double my, MouseButtonEvent event) {
      this.playClickSound();
      if (ref.row.kind == RowKind.WORLD) {
         this.openWorld(ref.row.id);
      } else {
         this.mcFillDetailFields(ref);
         this.mcOpenDetailTail();
      }
      return true;
   }

   @Override
   void mcBeforeSearchClear() {
      this.clearFocus();
   }

   @Override
   void mcRefocusSearch() {
      this.setFocused(this.searchBox);
   }

}
