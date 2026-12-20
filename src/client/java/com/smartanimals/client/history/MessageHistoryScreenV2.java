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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

@Environment(EnvType.CLIENT)
public class MessageHistoryScreenV2 extends MessageHistoryScreenBase {

   private static final long STAGGER_STEP_MS = 32L;

   private static final int[] TAB_ICONS = new int[]{0, 1, 2, 7};

   private long viewTime = 0L;
   private long swapMs = 0L;

   public MessageHistoryScreenV2() {
      super(Component.translatable("gui.smartanimals.history.title"));
      String here = MessageHistoryManager.get().currentArchiveId();
      if (here != null) {
         this.showWorlds = false;
         this.selectedArchiveId = here;
         this.selectedEntries = MessageHistoryManager.get().entriesFor(here);
      }

   }

   int cardX() {
      return 8;
   }

   int cardY() {
      return 8 + Math.round(this.cardLift);
   }

   int cardW() {
      return Math.max(140, this.width - 16);
   }

   int cardH() {
      return Math.max(140, this.height - 16);
   }

   int listLeft() {
      return this.cardX() + 12;
   }

   int tabY() {
      return this.headY() + 16 + 5;
   }

   int searchY() {
      return this.tabY() + 20 + 5;
   }

   private int searchFieldRight() {
      int cluster = this.filtersInline() ? this.filterClusterWidth() + 6 : 0;
      return this.listRight() - cluster;
   }

   private boolean filtersInline() {
      if (!this.showFilterRow()) {
         return false;
      }
      return this.listRight() - this.listLeft() - this.filterClusterWidth() >= 150;
   }

   private int filterClusterWidth() {
      int w = GuiTextCache.width(this.font, tr("gui.smartanimals.history.filter_all")) + 16 + 6
            + GuiTextCache.width(this.font, tr("gui.smartanimals.history.filter_mob")) + 16 + 6
            + GuiTextCache.width(this.font, tr("gui.smartanimals.history.filter_system")) + 16 + 6
            + GuiTextCache.width(this.font, tr(this.sortAscending
                  ? "gui.smartanimals.history.sort_oldest" : "gui.smartanimals.history.sort_newest")) + 18;
      return w;
   }

   int rowPitch() {
      return !this.showTips && !this.showStudy ? 26 : 46;
   }

   int tabW() {
      int vc = this.visibleTabCount();
      return (this.cardW() - 24 - (vc - 1) * 8) / vc;
   }

   int tabX(int slot) {
      return this.cardX() + 12 + slot * (this.tabW() + 8);
   }

   boolean worldsTabVisible() {
      return true;
   }

   private void drawHeaderTitle(GuiGraphicsExtractor g, int x, int y, int color, int maxW) {
      if (maxW >= 20) {
         if (!this.showWorlds && !this.showTips && !this.showStudy && this.selectedArchiveId != null) {
            String worldName = MessageHistoryManager.get().worldNameFor(this.selectedArchiveId);
            if (worldName.equals(this.selectedArchiveId)) {
               worldName = stripIdPrefix(worldName);
            }

            int rx = x;
            if (this.worldsTabVisible()) {
               rx = this.drawHeaderText(g, GuiTextCache.localized(TAB_KEYS[0]), x, y, argb(175, 11570838));
               rx += 3;
               Objects.requireNonNull(this.font);
               GuiIcons.draw(g, 8, rx, y + (9 - 12) / 2, argb(150, 16731469));
               rx += 12;
            }

            String world = this.ellipsis(worldName, maxW - (rx - x));
            g.text(this.font, world, rx, y, color);
         } else {
            int gx = x;
            if (maxW >= 60) {
               GuiIcons.draw(g, GuiIcons.BOOK, gx, y - 1, color);
               gx += 15;
            }
            String label = this.ellipsis(GuiTextCache.localized(this.showStudy ? "gui.smartanimals.history.study_title" : (this.showTips ? "gui.smartanimals.history.chat_tips" : (this.showWorlds ? TAB_KEYS[0] : "gui.smartanimals.history.current_world"))), Math.max(8, maxW - (gx - x)));
            g.text(this.font, label, gx, y, color);
         }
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
         int pad = 5;
         int bw = pad + 12 + 4 + GuiTextCache.width(this.font, backLabel) + pad;
         int bx = this.listLeft();
         boolean bHover = !this.detailOpen && contains(mouseX, mouseY, bx, hy, bw, 16);
         this.backHover = spring(this.backHover, bHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
         float bh = this.backHover;
         if (bh > 0.02F) {
            softShadow(g, bx, hy, bw, 16, 6, (int)((float)headA * (0.1F + 0.24F * bh)));
         }

         fillRounded(g, bx, hy, bw, 16, 6, argb(headA, mix(2822685, 4069414, bh)));
         this.drawBorder(g, bx, hy, bw, 16, argb(headA, mix(5907506, 16731469, bh)));
         GuiIcons.draw(g, 6, bx + pad, hy + 2, argb(headA, mix(11570838, 16756912, bh)));
         g.text(this.font, backLabel, bx + pad + 12 + 4, textY, argb(headA, mix(11570838, 16756912, bh)));
         this.backX0 = bx;
         this.backY0 = hy;
         this.backX1 = bx + bw;
         this.backY1 = hy + 16;
         titleX = bx + bw + 10;
      } else {
         this.backHover = spring(this.backHover, 0.0F, 0.35F, this.frameDt);
      }

      this.drawTabs(g, mouseX, mouseY, headA);
      if (this.searchBox != null) {
         int sy = this.searchY();
         int sw = this.searchFieldRight() - this.listLeft();
         this.searchBox.setX(this.listLeft() + 18);
         this.searchBox.setY(sy + 3);
         this.searchBox.setWidth(Math.max(8, sw - 36));
         this.searchGlow = spring(this.searchGlow, this.searchBox.isFocused() ? 1.0F : 0.0F, 0.32F, this.frameDt);
         float sg = this.searchGlow;
         if (sg > 0.02F) {
            SmoothShapes.dropShadow(g, this.listLeft(), sy, sw, 18, 10, 6, 0, 16731469, (int)((float)headA * 0.1F * sg));
            SmoothShapes.dropShadow(g, this.listLeft(), sy, sw, 18, 6, 3 + Math.round(2.0F * sg), 656648, (int)((float)headA * (0.3F + 0.22F * sg)));
         }

         fillRounded(g, this.listLeft(), sy, sw, 18, 6, argb((int)((float)headA * 0.6F), mix(1444369, 2034452, sg)));
         SmoothShapes.fadedVeil(g, this.listLeft() + 6, sy + 1, sw - 12, 16, 197126, (int)((float)headA * 0.16F), true);
         this.drawBorder(g, this.listLeft(), sy, sw, 18, argb((int)((float)headA * (0.4F + 0.45F * sg)), 16731469));
         GuiIcons.draw(g, 4, this.listLeft() + 3, sy + 3, argb(headA, mix(11570838, 16756912, sg)));
         com.smartanimals.client.ClientWidgetCompat.extractRenderState(
                 this.searchBox, g, mouseX, mouseY, partialTick);
         this.searchClearValid = false;
         if (!this.filter.isEmpty()) {
            int sx = this.searchFieldRight() - 15;
            int scy = sy + 4;
            boolean scHover = !this.detailOpen
                    && contains(mouseX, mouseY, sx - 1, scy - 1, 12, 12);
            fillRounded(g, sx - 1, scy - 1, 12, 12, 4,
                    argb((int)((float)headA * (scHover ? 0.5F : 0.26F)), 4069414));
            GuiIcons.drawCentered(g, 5, sx - 1, scy - 1, 12, 12,
                    argb(headA, scHover ? 16777215 : 11570838));
            this.searchClearX0 = sx - 1;
            this.searchClearY0 = scy - 1;
            this.searchClearX1 = sx + 11;
            this.searchClearY1 = scy + 11;
            this.searchClearValid = true;
         }
      }

      this.sortValid = false;
      if (this.showFilterRow()) {
         this.drawFilterRow(g, mouseX, mouseY, headA);
      }

      List<Row> rows = this.getRows();
      int viewportH = this.listBottom() - this.listTop();
      int sOff = this.syncScrollState(rows.size(), viewportH);

      int controlsLeft = this.drawHeaderControls(g, mouseX, mouseY, rows.size(), headA, hy, 0);
      this.drawHeaderTitle(g, titleX, textY, argb(headA, 16731469), controlsLeft - 8 - titleX);
      int favCount = PiglinFavoritesClient.getCount();
      long pfEpoch = GuiCacheCore.get().epoch();
      if (this.pfHeaderLabel == null || this.pfHeaderLabelCount != favCount || this.pfHeaderLabelEpoch != pfEpoch) {
         this.pfHeaderLabelEpoch = pfEpoch;
         this.pfHeaderLabelCount = favCount;
         String pfBase = tr("gui.smartanimals.history.pf_title");
         this.pfHeaderLabel = GuiTextCache.fit(this.font, pfBase + (favCount > 0 ? " (" + favCount + ")" : ""), 116, "...");
      }
      String label = this.pfHeaderLabel;
      int bw = GuiTextCache.width(this.font,label) + 26;
      int bh = 16;
      int bx = controlsLeft - bw - 8;
      if (bx < titleX) {
         bx = titleX;
      }

      this.pfBtnX0 = bx;
      this.pfBtnY0 = hy;
      this.pfBtnX1 = bx + bw;
      this.pfBtnY1 = hy + bh;
      this.pfBtnValid = true;
      fillRounded(g, bx, hy, bw, bh, 4, argb(headA, 4069414));
      this.drawBorder(g, bx, hy, bw, bh, argb(headA, 5907506));
      GuiIcons.draw(g, 7, bx + 5, hy + 2, argb(headA, 0xFFB0B0));
      Font var10001 = this.font;
      int var10003 = bx + 20;
      Objects.requireNonNull(this.font);
      g.text(var10001, label, var10003, hy + (bh - 9) / 2, argb(headA, 0xFFB0B0), false);
      this.viewOff = (1.0F - easeOutBack(clamp01((float)(ms - this.viewTime) / 200.0F))) * -10.0F;
      favCount = (int)Math.floor((double)this.viewOff);
      float subY = this.viewOff - (float)favCount - (this.scrollPos - (float)sOff);
      if (this.showTips || this.showStudy) {
         this.drawTipsBackdrop(g, cardIn);
      }

      g.enableScissor(this.listLeft(), this.listTop(), this.listRight(), this.listBottom());
      g.pose().pushMatrix();
      g.pose().translate(0.0F, subY);
      bw = this.rowPitch();
      bh = this.listBottom() - this.listTop();
      bx = Math.max(0, Math.floorDiv(sOff, bw) - 1);
      int lastRow = Math.min(rows.size() - 1, (sOff + bh + bw) / bw);

      for(int i = bx; i <= lastRow; ++i) {
         this.drawRow(g, (Row)rows.get(i), i, this.listTop() + i * bw - sOff + favCount, mouseX, mouseY, ms);
      }

      g.pose().popMatrix();
      g.disableScissor();

      SmoothShapes.dropShadow(g, this.listLeft(), this.listTop() - 5,
              this.listRight() - this.listLeft(), 5, 6, 4, 2, 656648,
              (int)(headA * 0.10F));
      this.drawListVeils(g, bh, cardIn);
      if (rows.isEmpty()) {
         float ea = easeOutExpo(clamp01((float)(ms - this.viewTime - 120L) / 360.0F));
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
         int room = (hasButtons ? this.footerEdge - 10 : this.listRight() - 6) - startX;
         String selectText = this.ellipsis(selectLabel, room);
         w1 = GuiTextCache.width(this.font, selectText);
         String browseText = both ? this.ellipsis(browseLabel, room - w1 - 9) : "";
         int faint = argb((int)(this.footerFootA * 170.0F), 9400954);
         g.text(this.font, selectText, startX, this.footerFootY, faint);
         if (both) {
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
      boolean inline = this.filtersInline();
      int fy = inline ? this.searchY() : this.filterY();
      int chipH = 14;
      int chipY = fy + ((inline ? 18 : 16) - chipH) / 2;
      int x = inline ? this.listRight() - this.filterClusterWidth() : this.listLeft();
      long labelEpoch = GuiCacheCore.get().epoch();
      if (!this.filterLabelsValid || this.filterLabelsEpoch != labelEpoch) {
         this.filterLabels[0] = tr("gui.smartanimals.history.filter_all");
         this.filterLabels[1] = tr("gui.smartanimals.history.filter_mob");
         this.filterLabels[2] = tr("gui.smartanimals.history.filter_system");
         this.filterLabelsValid = true;
         this.filterLabelsEpoch = labelEpoch;
      }

      String[] labels = this.filterLabels;

      for(int i = 0; i < 3; ++i) {
         int w = GuiTextCache.width(this.font, labels[i]) + 16;
         boolean hov = !this.detailOpen && contains(mouseX, mouseY, x, chipY, w, chipH);
         this.chipHover[i] = spring(this.chipHover[i], hov ? 1.0F : 0.0F, 0.35F, this.frameDt);
         this.chipActive[i] = spring(this.chipActive[i], this.sourceFilter == i ? 1.0F : 0.0F, 0.3F, this.frameDt);
         float act = this.chipActive[i];
         float hv = Math.max(this.chipHover[i], act * 0.85F);
         float tin = easeOutExpo(clamp01((float)(ms - this.openTime - 130L - (long)i * 40L) / 320.0F));
         int chipA = (int)((float)headA * (0.3F + 0.7F * tin));
         if (act > 0.02F) {
            SmoothShapes.dropShadow(g, x, chipY, w, chipH, 6, 3 + Math.round(act), 656648, (int)((float)chipA * (0.28F + 0.24F * act)));
         }

         fillRounded(g, x, chipY, w, chipH, 6, argb((int)((float)chipA * 0.74F), mix(2822685, 4069414, hv)));
         this.drawBorder(g, x, chipY, w, chipH, argb((int)((float)chipA * (0.45F + 0.45F * hv)), mix(5907506, 16756912, hv)));
         if (act > 0.02F) {
            SmoothShapes.circle(g, (double)(x + 6), (double)((float)(chipY + chipH / 2) + 0.5F), (double)(0.9F + 0.6F * act), argb((int)((float)chipA * 0.9F * act), 16756912));
         }

         int textX = x + 8 + Math.round(4.0F * act);
         Font var10001 = this.font;
         String var10002 = labels[i];
         Objects.requireNonNull(this.font);
         g.text(var10001, var10002, textX, chipY + (chipH - 9) / 2, argb((int)((float)chipA * (0.78F + 0.16F * act)), mix(11570838, 16643059, hv)));
         this.filterChipBounds[i][0] = x;
         this.filterChipBounds[i][1] = chipY;
         this.filterChipBounds[i][2] = x + w;
         this.filterChipBounds[i][3] = chipY + chipH;
         x += w + 6;
      }

      long sortEpoch = GuiCacheCore.get().epoch();
      if (!this.sortLabelValid || this.sortLabelEpoch != sortEpoch) {
         this.sortLabel = tr(this.sortAscending ? "gui.smartanimals.history.sort_oldest" : "gui.smartanimals.history.sort_newest");
         this.sortLabelValid = true;
         this.sortLabelEpoch = sortEpoch;
      }

      String sortLabel = this.sortLabel;
      int sw = GuiTextCache.width(this.font, sortLabel) + 18;
      this.sortX1 = this.listRight();
      this.sortX0 = this.sortX1 - sw;
      this.sortY0 = chipY;
      this.sortY1 = chipY + chipH;
      this.sortValid = true;
      boolean hov = !this.detailOpen && contains(mouseX, mouseY, this.sortX0, this.sortY0, sw, chipH);
      this.sortHover = spring(this.sortHover, hov ? 1.0F : 0.0F, 0.35F, this.frameDt);
      float sortTin = easeOutExpo(clamp01((float)(ms - this.openTime - 250L) / 320.0F));
      int sortA = (int)((float)headA * (0.3F + 0.7F * sortTin));
      this.drawPill(g, this.sortX0, chipY, sw, chipH, sortLabel, false, false, this.sortHover, sortA, ms, this.armClearMs);
      if (hov) {
         g.setTooltipForNextFrame(Component.translatable("gui.smartanimals.history.sort_tip"), mouseX, mouseY);
      }

   }

   private void drawRow(GuiGraphicsExtractor g, Row r, int index, int y, int mouseX, int mouseY, long ms) {
      float raw = clamp01((float)(ms - this.viewTime - 40L - (long)Math.min(index, 10) * 32L) / 500.0F);
      float ap = easeOutQuint(raw);
      if (this.swapMs != 0L) {
         float sw = clamp01((float)(ms - this.swapMs) / 170.0F);
         if (sw >= 1.0F) {
            this.swapMs = 0L;
         } else {
            ap *= 0.3F + 0.7F * easeOutQuint(sw);
         }
      }
      if (!(ap <= 0.001F)) {
         int x0 = this.listLeft();
         int x1 = this.listRight();
         int y0 = y + 1;
         int y1 = y + this.rowPitch() - 3;
         boolean hovered = !this.detailOpen && contains(mouseX, mouseY, x0, y0, x1 - x0, y1 - y0);
         boolean sel = this.detailOpen && index == this.selectedRowIndex;
         this.rowHover[index] = spring(this.rowHover[index], hovered ? 1.0F : 0.0F, 0.38F, this.frameDt);
         float hv = this.rowHover[index];
         this.rowSelect[index] = spring(this.rowSelect[index], sel ? 1.0F : 0.0F, 0.3F, this.frameDt);
         float sv = this.rowSelect[index];
         float rise = (1.0F - easeOutBack(raw)) * 12.0F;
         int ry0 = y0 + (int)rise;
         int ry1 = y1 + (int)rise;
         float dx = (1.0F - ap) * -20.0F + hv * 4.0F;
         float lit = Math.max(hv, sv);
         if (r.kind != MessageHistoryScreenV2.RowKind.TIP && r.kind != MessageHistoryScreenV2.RowKind.STUDY) {
            int baseBg = index % 2 == 0 ? 1903894 : 1641492;
            int bg = mix(mix(baseBg, 3806754, hv), 3412768, sv);
            int rowA = (int)(ap * 255.0F * 0.6F);
            if (lit > 0.02F) {
               SmoothShapes.dropShadow(g, x0, ry0, x1 - x0, ry1 - ry0, 6, 3 + Math.round(2.0F * lit), 656648, (int)(ap * (44.0F + 80.0F * lit)));
            }

            int hoverLift = Math.round(hv * 1.5F);
            ry0 -= hoverLift;
            ry1 -= hoverLift;
            fillRounded(g, x0, ry0, x1 - x0, ry1 - ry0, 8, argb(rowA, bg));
            if (sv > 0.02F) {
               fillRounded(g, x0, ry0, x1 - x0, ry1 - ry0, 8,
                       argb((int)(rowA * 0.4F * sv), 16731469));
               fillRounded(g, x0 + 2, ry0 + 5, 3, ry1 - ry0 - 10, 2,
                       argb((int)(rowA * 0.95F * sv), 16756912));
            }
            int edge = mix(5907506, 16756912, Math.max(hv * 0.45F, sv));
            fillRoundedOutline(g, x0, ry0, x1 - x0, ry1 - ry0, 8, true, true, 1,
                    argb((int)(rowA * (0.42F + 0.5F * lit)), edge));

            int textX = x0 + 10 + (int)dx;
            boolean hasIcon = (r.icon != null && !r.icon.isEmpty())
                    || hasSpawnEggSprite(r.mobId);
            if (hasIcon && ap > 0.05F) {
               int plate = 20;
               int px = textX - 2;
               int py = ry0 + (ry1 - ry0 - plate) / 2;
               float plateLit = Math.max(hv, sv);
               float plateScale = 1.0F + 0.08F * hv;
               if (plateScale > 1.005F) {
                  g.pose().pushMatrix();
                  g.pose().translate(px + plate / 2.0F, py + plate / 2.0F);
                  g.pose().scale(plateScale, plateScale);
                  g.pose().translate(-(px + plate / 2.0F), -(py + plate / 2.0F));
               }
               fillRounded(g, px, py, plate, plate, 7,
                       argb((int)(ap * (70.0F + 70.0F * plateLit)), mix(2822685, 4069414, hv)));
               fillRoundedOutline(g, px, py, plate, plate, 7, true, true, 1,
                       argb((int)(ap * (110.0F + 120.0F * plateLit)),
                               mix(5907506, 16756912, plateLit)));
               this.drawMobIcon(g, r.icon, r.mobId, px + 2, py + 2);
               if (plateScale > 1.005F) {
                  g.pose().popMatrix();
               }
               textX = px + plate + 9;
            } else {
               textX += 2;
            }

            int settledX = x0 + (hasIcon && ap > 0.05F ? 39 : 12);
            String sub = this.ellipsis(r.sub, Math.max(12, x1 - settledX - 24));
            int subW = GuiTextCache.width(this.font, sub);
            int maxTextW = x1 - settledX - (subW + 16);
            String title = this.ellipsis(r.title, Math.max(20, maxTextW));
            int var10001 = ry1 - ry0;
            Objects.requireNonNull(this.font);
            int titleY = ry0 + (var10001 - 9) / 2;
            int effectiveTitleColor = argb((int)(ap * 255.0F), mix(16643059, 16777215, lit * 0.22F));
            g.text(this.font, title, textX, titleY, effectiveTitleColor);
            if (!r.sub.isEmpty()) {
               int subColor = argb((int)(ap * (200.0F + 55.0F * hv)), mix(mix(11570838, 15916254, hv), 16756912, sv * 0.75F));
               Font var46 = this.font;
               int var10003 = x1 - 8 - subW;
               int var10005 = ry1 - ry0;
               Objects.requireNonNull(this.font);
               g.text(var46, sub, var10003, ry0 + (var10005 - 9) / 2, subColor);
            }

            this.registerRowRef(index, r, ry0, ry1);
         } else {
            this.drawTipCard(g, r, x0, x1, ry0, ry1, ap, hv, sv, ms, dx);
            this.registerRowRef(index, r, ry0, ry1);
         }
      }
   }

   void softShadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int peak) {
      if (w > 0 && h > 0 && peak > 0) {
         boolean small = h < 26 || w < 44;
         int wideSpread = small ? 4 : 9;
         int wideDrop = small ? 2 : 4;
         int wideRadius = radius + (small ? 2 : 4);
         int tightSpread = small ? 1 : 3;
         SmoothShapes.dropShadow(g, x, y, w, h, wideRadius, wideSpread, wideDrop, 656648, Math.max(1, (int)((float)peak * 0.38F)));
         SmoothShapes.dropShadow(g, x, y, w, h, radius + 2, tightSpread, 2, 656648, Math.max(1, (int)((float)peak * 0.62F)));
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
      int cw = Math.min(340, this.width - 60);
      int cx = (this.width - cw) / 2;
      int pad = 14;
      int inner = cw - pad * 2;
      int tx = cx + pad;
      List<String> msgLines = this.wrap(msg, inner);
      int lineH = 11;
      boolean hasSource = MessageSource.isKnown(this.detailSource);
      boolean showMob = !this.detailIsTip;
      boolean canDelete = this.detailEntry != null && !this.detailArchiveId.isEmpty();
      boolean hasMsg = msg != null && !msg.isEmpty();
      int mobH = showMob ? 40 : 0;
      int srcH = hasSource ? 22 : 0;
      int msgPanelH = msgLines.size() * lineH + 14;
      int need = 32 + (mobH > 0 ? mobH + 8 : 0) + (srcH > 0 ? srcH + 4 : 0)
              + 16 + msgPanelH + 6 + 13 + ((canDelete || hasMsg) ? 30 : 8) + 14;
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

      softShadow(g, cx, drawY, cw, ch, 8, (int)(fade * 110.0F));
      fillRounded(g, cx, drawY, cw, ch, 8, argb((int)(fade * 255.0F * 0.88F), 1510162));
      SmoothShapes.fadedVeil(g, cx + 6, drawY + 6, cw - 12, ch - 6, 656392, (int)((float)fr * 0.2F), false);
      this.drawBorder(g, cx, drawY, cw, ch, argb((int)((float)fr * 0.5F), 5907506));

      fillRounded(g, cx + 1, drawY + 1, cw - 2, 24, 8, true, false, argb((int)((float)fr * 0.7F), 2034709));
      float a1 = easeOutQuint(clamp01((float)(ms - this.detailTime - 40L) / 360.0F)) * settle;
      int tx0 = cx + 14;
      g.text(this.font, LABEL_WHAT_YOU_DID, tx0, drawY + 8, argb((int)(a1 * 255.0F), 16756912));
      int cs = 15;
      this.dcX1 = cx + cw - 6;
      this.dcX0 = this.dcX1 - cs;
      this.dcY0 = drawY + 5;
      this.dcY1 = this.dcY0 + cs;
      this.dcValid = true;
      boolean dcHover = this.detailOpen && contains(mouseX, mouseY, this.dcX0, this.dcY0, cs, cs);
      this.detailCloseHover = spring(this.detailCloseHover, dcHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
      float dch = Math.max(this.detailCloseHover, pressAmt(this.dcPressMs, ms) * 0.8F);
      fillRounded(g, this.dcX0, this.dcY0, cs, cs, 5,
              argb((int)(a1 * 255.0F * (0.35F + 0.4F * dch)), mix(2822685, 5906978, dch)));
      this.drawBorder(g, this.dcX0, this.dcY0, cs, cs,
              argb((int)(a1 * (0.4F + 0.4F * dch)), mix(5907506, -16751258, dch)));
      GuiIcons.drawCentered(g, 5, this.dcX0, this.dcY0, cs, cs,
              argb((int)(a1 * (170.0F + 85.0F * dch)), mix(11570838, 16777215, dch)));
      if (dcHover) {
         g.setTooltipForNextFrame(TIP_CLOSE, mouseX, mouseY);
      }

      this.ddValid = false;
      this.cpValid = false;
      int footY = drawY + ch - 32;
      if (canDelete) {
         String deleteLabel = tr(armed(this.armDeleteMs, ms) ? "gui.smartanimals.history.delete_confirm" : "gui.smartanimals.history.delete");
         int buttonWidth = Math.min(cw - 30, Math.max(72, GuiTextCache.width(this.font, deleteLabel) + 26));
         this.ddX1 = cx + cw - 14;
         this.ddX0 = this.ddX1 - buttonWidth;
         this.ddY0 = footY;
         this.ddY1 = footY + 19;
         this.ddValid = true;
         boolean deleteArmed = armed(this.armDeleteMs, ms);
         boolean ddHover = this.detailOpen && contains(mouseX, mouseY, this.ddX0, this.ddY0, this.ddX1 - this.ddX0, this.ddY1 - this.ddY0);
         this.detailDeleteHover = spring(this.detailDeleteHover, ddHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
         float ddh = Math.max(this.detailDeleteHover, pressAmt(this.ddPressMs, ms) * 0.8F);

         int ddBg = deleteArmed ? mix(-14270659, -12756649, ddh) : mix(-14931157, -13285048, ddh);
         if (ddh > 0.02F) {
            softShadow(g, this.ddX0, this.ddY0, buttonWidth, 19, 6, (int)(a1 * ddh * 44.0F));
         }

         fillRounded(g, this.ddX0, this.ddY0, buttonWidth, 19, 6, argb((int)(a1 * 255.0F), ddBg));
         int ddBorder = deleteArmed ? -4660776 : -7648700;
         this.drawBorder(g, this.ddX0, this.ddY0, buttonWidth, 19,
                 argb((int)(a1 * (deleteArmed ? 0.65F + 0.35F * (float)((double)0.5F + (double)0.5F * Math.sin((double)ms / (double)190.0F)) : 0.5F + 0.5F * ddh)), ddBorder));
         GuiIcons.draw(g, 9, this.ddX0 + 6, this.ddY0 + 2,
                 argb((int)(a1 * 255.0F), deleteArmed ? -6825519 : mix(16743034, 16777215, ddh)));
         String buttonText = this.ellipsis(deleteLabel, buttonWidth - 28);
         g.text(this.font, buttonText, this.ddX0 + 24, this.ddY0 + 5,
                 argb((int)(a1 * 255.0F), deleteArmed ? -18776 : mix(15916767, 16777215, ddh)));
         if (ddHover) {
            g.setTooltipForNextFrame(TIP_DELETE, mouseX, mouseY);
         }
      }

      if (hasMsg) {
         boolean copied = ms - this.copyFlashMs < 1400L;
         String copyLabel = tr(copied ? "gui.smartanimals.history.copied" : "gui.smartanimals.history.copy");
         int copyW = Math.min(cw - 30, Math.max(56, GuiTextCache.width(this.font, copyLabel) + 24));
         this.cpX1 = canDelete ? this.ddX0 - 6 : cx + cw - 14;
         this.cpX0 = this.cpX1 - copyW;
         this.cpY0 = footY;
         this.cpY1 = footY + 19;
         this.cpValid = true;
         boolean cpHover = this.detailOpen && contains(mouseX, mouseY, this.cpX0, this.cpY0, copyW, 19);
         this.detailCopyHover = spring(this.detailCopyHover, cpHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
         float cph = Math.max(this.detailCopyHover, pressAmt(this.cpPressMs, ms) * 0.8F);

         int cpBg = copied ? mix(-15916253, -13743564, cph) : mix(-15454418, -14530746, cph);
         if (cph > 0.02F) {
            softShadow(g, this.cpX0, this.cpY0, copyW, 19, 6, (int)(a1 * cph * 44.0F));
         }

         fillRounded(g, this.cpX0, this.cpY0, copyW, 19, 6, argb((int)(a1 * 255.0F), cpBg));
         this.drawBorder(g, this.cpX0, this.cpY0, copyW, 19,
                 argb((int)(a1 * (0.5F + 0.5F * cph)), copied ? -10631752 : -11894653));
         int ix = this.cpX0 + 6;
         int iy = this.cpY0 + 5;
         SmoothShapes.roundedOutline(g, ix, iy, 8, 9, 1, true, true, 1, argb((int)(a1 * 200.0F), 12886182));
         SmoothShapes.roundedRect(g, ix + 3, iy - 3, 7, 8, 1,
                 argb((int)(a1 * 230.0F), copied ? -8269628 : -11894653));
         String buttonText = this.ellipsis(copyLabel, copyW - 30);
         g.text(this.font, buttonText, this.cpX0 + 21, this.cpY0 + 5,
                 argb((int)(a1 * 255.0F), copied ? -6037292 : mix(15457760, 16777215, cph)));
         if (cpHover) {
            g.setTooltipForNextFrame(Component.translatable(copied ? "gui.smartanimals.history.copied_tip" : "gui.smartanimals.history.copy_tip"), mouseX, mouseY);
         }
      }

      float a2 = easeOutQuint(clamp01((float)(ms - this.detailTime - 120L) / 360.0F)) * settle;
      float a3 = easeOutQuint(clamp01((float)(ms - this.detailTime - 200L) / 360.0F)) * settle;
      int ty = drawY + 32;
      if (showMob) {
         ItemStack icon = this.iconForMob(this.detailMobId);
         boolean hasIcon = !icon.isEmpty() || hasSpawnEggSprite(this.detailMobId);
         int plate = 36;
         int iconSize = 22;
         int px = tx - 3;
         int py = ty - 3;
         if (hasIcon) {
            fillRounded(g, px, py, plate, plate, 9,
                    argb((int)(a2 * 56.0F), 16731469));
            fillRoundedOutline(g, px, py, plate, plate, 9, true, true, 1,
                    argb((int)(a2 * 130.0F), mix(5907506, 16756912, 0.4F)));
            this.drawMobIcon(g, icon, this.detailMobId, px + (plate - iconSize) / 2, py + (plate - iconSize) / 2, iconSize);
         }

         int nameX = tx + plate + 12;
         int nameY = ty + (plate - 9) / 2 - 3;
         String mob = this.ellipsis(mobName, inner - (nameX - tx));
         g.text(this.font, mob, nameX, nameY, argb((int)(a2 * 255.0F), TEXT_MAIN));
         ty += plate + 10;
      }

      if (hasSource) {
         boolean mobSpoke = this.detailSource == 1;

         int cat = mobSpoke ? 16731469 : 10518666;
         String label = tr("gui.smartanimals.history.source_label");
         int labelW = GuiTextCache.width(this.font, label);
         int sourceGap = 5;
         String who = this.ellipsis(mobSpoke ? mobName : tr("gui.smartanimals.history.source_system"), inner - labelW - sourceGap - 26);
         int chipH = 15;
         int chipW = Math.min(inner, labelW + sourceGap + GuiTextCache.width(this.font, who) + 24);
         fillRounded(g, tx - 4, ty, chipW, chipH, 7, argb((int)(a2 * 46.0F), mix(1641492, cat, 0.12F)));
         this.drawBorder(g, tx - 4, ty, chipW, chipH,
                 argb((int)(a2 * 90.0F), mix(5907506, cat, 0.35F)));
         SmoothShapes.circle(g, tx + 4.5, ty + chipH / 2.0F + 0.5F, 2.4, argb((int)(a2 * 220.0F), cat));
         g.text(this.font, label, tx + 11, ty + 3, argb((int)(a2 * 200.0F), 10518666));
         g.text(this.font, who, tx + 11 + labelW + sourceGap, ty + 3,
                 argb((int)(a2 * 255.0F), mobSpoke ? 16756912 : 15588317));
         ty += chipH + 8;
      }

      g.text(this.font, LABEL_SECTION_MESSAGE, tx, ty, argb((int)(a2 * 255.0F * 0.85F), 16756912));
      SmoothShapes.roundedRect(g, tx, ty + 10, inner, 1, 0, argb((int)(a2 * 255.0F * 0.22F), 16731469));
      int panelY = ty + 15;
      int panelH = msgPanelH;
      fillRounded(g, tx - 8, panelY, inner + 16, panelH, 7, argb((int)(a2 * 255.0F * 0.5F), 2034709));
      this.drawBorder(g, tx - 8, panelY, inner + 16, panelH, argb((int)(a2 * 255.0F * 0.28F), 5907506));
      int textY = panelY + 7;
      for (int i = 0; i < msgLines.size(); ++i) {
         g.text(this.font, (String)msgLines.get(i), tx, textY, argb((int)(a2 * 255.0F), TEXT_MAIN));
         textY += lineH;
      }
      ty = panelY + panelH + 8;

      int hintY = drawY + ch - 13;
      int contentBottom = (canDelete || hasMsg) ? drawY + ch - 35 : hintY - 3;
      if (ty + 9 <= contentBottom) {
         long sectionEpoch = GuiCacheCore.get().epoch();
         if (sectionWhenText == null || !when.equals(sectionWhenValue) || sectionEpoch != sectionWhenEpoch) {
            sectionWhenValue = when;
            sectionWhenEpoch = sectionEpoch;
            sectionWhenText = Component.translatable("gui.smartanimals.history.section_when", new Object[]{when}).getString();
         }
         g.text(this.font, this.ellipsis(sectionWhenText, inner), tx, ty, argb((int)(a3 * 220.0F), TEXT_DIM));
      }

      g.text(this.font, this.ellipsis(tr("gui.smartanimals.history.hint_dismiss"), inner), tx, hintY, argb((int)(fade * 130.0F), 9400954));
   }

   private static final java.util.Set<String> EGG_ICON_MOBS =
           java.util.concurrent.ConcurrentHashMap.newKeySet();
   private static final java.util.Set<String> EGG_NO_SPRITE =
           java.util.concurrent.ConcurrentHashMap.newKeySet();

   private static boolean hasSpawnEggSprite(String mobId) {
      if (mobId == null || mobId.isEmpty()) {
         return false;
      }
      if (EGG_ICON_MOBS.contains(mobId)) {
         return true;
      }
      if (EGG_NO_SPRITE.contains(mobId)) {
         return false;
      }
      try {
         int colon = mobId.indexOf(':');
         String ns = colon < 0 ? "minecraft" : mobId.substring(0, colon);
         String path = colon < 0 ? mobId : mobId.substring(colon + 1);
         Identifier eggItem = Identifier.parse(ns + ":" + path + "_spawn_egg");
         boolean found = BuiltInRegistries.ITEM.get(eggItem).isPresent();
         (found ? EGG_ICON_MOBS : EGG_NO_SPRITE).add(mobId);
         return found;
      } catch (Exception e) {
         EGG_NO_SPRITE.add(mobId);
         return false;
      }
   }

   private void drawMobIcon(GuiGraphicsExtractor g, ItemStack icon, String mobId, int x, int y) {
      drawMobIcon(g, icon, mobId, x, y, 16);
   }

   private void drawMobIcon(GuiGraphicsExtractor g, ItemStack icon, String mobId, int x, int y, int size) {
      ItemStack stack = icon;
      if ((stack == null || stack.isEmpty()) && mobId != null && hasSpawnEggSprite(mobId)) {
         stack = spawnEggFor(mobId);
      }
      if (stack == null || stack.isEmpty()) {
         return;
      }
      g.item(stack, x + (size - 16) / 2, y + (size - 16) / 2);
   }

   private static ItemStack spawnEggFor(String mobId) {
      try {
         if (mobId == null || mobId.isEmpty()) {
            return ItemStack.EMPTY;
         }
         Identifier eggId = Identifier.parse(mobId + "_spawn_egg");
         Optional<Holder.Reference<Item>> ref = BuiltInRegistries.ITEM.get(eggId);
         ItemStack egg = ref.map((Holder.Reference<Item> r) -> safeStack(r.value())).orElse(ItemStack.EMPTY);
         if (!egg.isEmpty()) {
            return egg;
         }
         Optional<Holder.Reference<EntityType<?>>> typeRef = BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(mobId));
         if (typeRef.isPresent()) {
            Optional<Holder<Item>> byId = SpawnEggItem.byId(typeRef.get().value());
            if (byId.isPresent()) {
               return safeStack((Item)((Holder)byId.get()).value());
            }
         }
         return ItemStack.EMPTY;
      } catch (Exception e) {
         return ItemStack.EMPTY;
      }
   }

   private static float pressAmt(long pressMs, long ms) {
      return pressMs == 0L ? 0.0F : clamp01(1.0F - (float)(ms - pressMs) / 140.0F);
   }

   @Override
   boolean loadEntriesOnArchiveTab(boolean wasNull) {
      return wasNull && this.selectedArchiveId != null;
   }

   @Override
   boolean tipCardButtonsActive(float hv, boolean study) {
      return hv > 0.02F && !study;
   }

   @Override
   boolean dragButtonAccepted(int button) {
      return true;
   }

   @Override
   boolean scrollButtonAccepted(int button) {
      return true;
   }

   @Override
   boolean cleanupScrollConsumes() {
      return false;
   }

   @Override
   boolean worldIconCacheable(ItemStack stack) {
      return stack != null && !stack.isEmpty();
   }

   {
      this.sectionHeaderH = 13;
      this.sectionLabelAlpha = 0.8F;
      this.sectionLabelColor = 16731469;
      this.sectionRuleTop = 10;
      this.sectionRuleAlpha = 0.3F;
      this.emptyTextColor = 9400954;
   }

   @Override
   boolean mobIconCacheable(ItemStack stack) {
      return stack != null && !stack.isEmpty();
   }

   @Override
   ItemStack mobEggIcon(EntityType<?> type, String mobId) {
      ItemStack egg = spawnEggFor(mobId);
      if (!egg.isEmpty()) {
         EGG_ICON_MOBS.add(mobId);
      }
      return egg;
   }

   @Override
   long emptyStateEnterMs() {
      return this.viewTime;
   }

   @Override
   void drawEmptyIcon(GuiGraphicsExtractor g, int cx, float cy, float ea) {
      GuiIcons.drawCentered(g, TAB_ICONS[this.activeTab()], cx - 8, (int)(cy - 8.0F), 16, 16,
              argb((int)(ea * 200.0F), 16731469));
   }

   @Override
   void resetViewMid() {

      this.swapMs = System.currentTimeMillis();
   }

   {
      this.cleanupPanelW = 224;
      this.cleanupPresetW = 40;
      this.cleanupBorderAlpha = 0.5F;
      this.cleanupBorderColor = 5907506;
      this.cleanupAllArmedStyle = false;
      this.tabIndSpringA = 0.26F;
      this.tabIndSpringB = 0.72F;
      this.tabActiveSpring = 0.28F;
      this.tabBgActive = 3018779;
      this.tabBorderHover = 16756912;
      this.tabTextA = 11570838;
      this.tabTextB = 16643059;
      this.tabTextActive = 16756912;
      this.tabLiftScale = 1.0F;
      this.headerBadgeBg = 2822685;
      this.headerBadgeBorder = 5907506;
      this.headerBadgeTextAlpha = 0.92F;
      this.headerBadgeTextColor = 11570838;
      this.footerSepColor = 2822685;
      this.footerEdgeInset = 8;
      this.pfBorderColor = 5907506;
      this.pfTitleDx = 26;
      this.pfNameColorBase = 16643059;
      this.pfCbPlateColor = 4069414;
      this.pfCbEdgeColor = 5907506;
      this.pfScrollbarColor = 4069414;
   }

   @Override
   boolean pfRebuildOnFavRev() {
      return true;
   }

   @Override
   boolean pfRowSelectStyle() {
      return false;
   }

   @Override
   void pfOnRowsRebuilt(long ms) {
   }

   @Override
   void pfOnShownCount(int shownCount, long ms) {
   }

   @Override
   void pfDrawDim(GuiGraphicsExtractor g, float a) {
      g.fill(0, 0, this.width, this.height, (int)(a * 128.0F) << 24);
   }

   @Override
   void pfDrawShadow(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch, float a) {
      SmoothShapes.dropShadow(g, cx, cy, cw, ch, 6, 10, 0, (int)(a * 110.0F));
   }

   @Override
   void pfDrawHeaderIcon(GuiGraphicsExtractor g, int cx, int cy, float a) {
      GuiIcons.draw(g, 7, cx + 10, cy + 7, argb((int)(a * 255.0F), 0xFFB0B0));
   }

   @Override
   boolean footerPillsVisible(boolean rowsEmpty, boolean restoreVisible) {
      return true;
   }

   @Override
   long footerPillArmMs() {
      return this.armClearMs;
   }

   @Override
   Comparator<MessageHistoryManager.WorldIndex> worldSortKey() {
      return Comparator.comparingLong((MessageHistoryManager.WorldIndex w) -> w.lastSeen);
   }

   @Override
   String tipFilterHay(String tipName, String title, String text, String mob, String mobId) {
      return text.toLowerCase();
   }

   @Override
   String studyFilterHay(String name, String body, String mob, String mobId) {
      return (name + " " + body + " " + mobId).toLowerCase(Locale.ROOT);
   }

   @Override
   int searchBoxInitX() {
      return this.listLeft() + 18;
   }

   @Override
   int searchBoxInitW() {
      return this.listRight() - this.listLeft() - 36;
   }

   @Override
   String normalizeSearchText(String s) {
      return s.toLowerCase();
   }

   @Override
   void registerSearchBox() {
      com.smartanimals.client.ClientWidgetCompat.setVisible(this.searchBox, true);
      this.addRenderableWidget(this.searchBox);
   }

   @Override
   void onViewClockInit() {
      this.viewTime = System.currentTimeMillis();
   }

   @Override
   boolean drawTabsRow() {
      return true;
   }

   @Override
   int tabIcon(int t) {
      return TAB_ICONS[t];
   }

   @Override
   int headerBadgeWidth(int textW) {
      return textW + 14;
   }

   @Override
   int headerBadgeGap(int favButtonW) {
      return 6;
   }

   @Override
   int headerBadgeTextX(int badgeX, int badgeW, int textW) {
      return badgeX + 7;
   }

   @Override
   int pressedKeyCode(KeyEvent event) {
      return event.key();
   }

   @Override
   boolean escapeKey(KeyEvent event, int key) {
      return key == 256;
   }

   @Override
   boolean escapeDismissOverlay() {
      return false;
   }

   @Override
   boolean searchInputFocused() {
      return this.searchBox != null && this.searchBox.isFocused();
   }

   @Override
   boolean overlaySwallowsKeys() {
      return false;
   }

   @Override
   boolean tabHotkeysAllowed() {
      return !this.piglinFavoritesOpen;
   }

   @Override
   boolean scrollHotkeysAllowed() {
      return !this.piglinFavoritesOpen;
   }

   @Override
   Comparator<MessageHistoryManager.WorldIndex> recentWorldOrder() {
      return Comparator.comparingLong((MessageHistoryManager.WorldIndex world) -> world.lastSeen);
   }

   @Override
   boolean filtersShareSearchRow() {
      return this.filtersInline();
   }

   @Override
   boolean mcCleanupBranch() {
      return false;
   }

   @Override
   boolean mcCleanupOutsideSound() {
      return false;
   }

   @Override
   boolean mcPressTimers() {
      return true;
   }

   @Override
   boolean pfBtnEnabled() {
      return true;
   }

   @Override
   void pfOnFavoritesOpened() {
   }

   @Override
   void mcDetailEnter() {
   }

   @Override
   String mcDetailTitle(RowRef ref) {
      return "";
   }

   @Override
   String mcDetailCause(RowRef ref) {
      return "";
   }

   @Override
   String mcDetailMobName(RowRef ref) {
      return this.mobName(ref.row.mobId);
   }

   @Override
   boolean mcSortRequiresFilterRow() {
      return true;
   }

   @Override
   protected boolean mcPreMainClick(MouseButtonEvent event, boolean isMouseOver, double mx, double my) {
      if (this.mcScreenClick(event, isMouseOver)) {
         return true;
      } else {
         return this.mcSearchClearClick(mx, my);
      }
   }

   @Override
   protected boolean mcRowHit(RowRef ref, double mx, double my, MouseButtonEvent event) {
      if (event.button() == 2) {

         if (ref.row.kind != RowKind.WORLD
               && ref.row.kind != RowKind.STUDY) {
            String text = this.cleanDesc(ref.row.desc);
            if (text != null && !text.isEmpty()) {
               Minecraft.getInstance().keyboardHandler.setClipboard(text);
               this.actionFlashMs = System.currentTimeMillis();
               this.spawnRipple(mx, my);
            }
         }
         this.playClickSound();
         return true;
      }
      if (ref.row.kind == RowKind.STUDY) {
         return true;
      }
      this.playClickSound();
      if (ref.row.kind == RowKind.WORLD) {
         this.openWorld(ref.row.id);
      } else {
         this.mcFillDetailFields(ref);
         this.mcOpenDetailTail();
      }
      return true;
   }

}
