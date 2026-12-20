package com.smartanimals.client.history;

import com.smartanimals.ModSounds;
import com.smartanimals.ai.PiglinBarterMenu;
import com.smartanimals.ai.PiglinTradeRandomizer;
import com.smartanimals.ai.PiglinTradeRarity;
import com.smartanimals.ai.PiglinTradeReward;
import com.smartanimals.client.GuiCache;
import com.smartanimals.client.GuiCacheCore;
import com.smartanimals.client.GuiIcons;
import com.smartanimals.client.GuiTextCache;
import com.smartanimals.client.ClientScreenCompat;
import com.smartanimals.client.SmartAnimalsClientConfig;
import com.smartanimals.client.SmartAnimalsConfigScreen;
import com.smartanimals.client.SmoothShapes;
import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.network.PiglinDiscoveredClient;
import com.smartanimals.network.PiglinFavoritesClient;
import com.smartanimals.util.MessageCause;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

abstract class MessageHistoryScreenBase extends ClientScreenCompat {

   MessageHistoryScreenBase(Component title) {
      super(title);
   }

static final long ROWS_REVISION_INTERVAL_MS = 400L;

static final String[] TAB_KEYS = new String[]{"gui.smartanimals.history.tab_worlds", "gui.smartanimals.history.tab_archive", "gui.smartanimals.history.tab_tips", "gui.smartanimals.history.tab_study"};
   static {
      TAB_LABELS = new Component[]{Component.translatable(TAB_KEYS[0]), Component.translatable(TAB_KEYS[1]), Component.translatable(TAB_KEYS[2]), Component.translatable(TAB_KEYS[3])};
      HINT_SELECT = Component.translatable("gui.smartanimals.history.hint_select");
      HINT_STUDY = Component.translatable("gui.smartanimals.history.hint_study");
      HINT_SCROLL = Component.translatable("gui.smartanimals.history.hint_scroll");
      TIP_CLOSE = Component.translatable("gui.smartanimals.history.close");
      TIP_SETTINGS = Component.translatable("gui.smartanimals.history.settings");
      TIP_GUI_VERSION = Component.translatable("gui.smartanimals.history.gui_version");
      TIP_CLEAR = Component.translatable("gui.smartanimals.history.clear_tip");
      TIP_CLEAR_CONFIRM = Component.translatable("gui.smartanimals.history.clear_confirm_tip");
      TIP_RESTORE = Component.translatable("gui.smartanimals.history.restore_tip");
      LABEL_WHAT_YOU_DID = Component.translatable("gui.smartanimals.history.what_you_did");
      LABEL_SECTION_MESSAGE = Component.translatable("gui.smartanimals.history.section_message");
      TIP_DELETE = Component.translatable("gui.smartanimals.history.delete_tip");
      WHEN_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
      MOB_ICON_CACHE = new HashMap();
      WORLD_ICON_CACHE = new HashMap();
      TIP_ACCENT = Map.ofEntries(Map.entry("panic", 14714431), Map.entry("indicator", 15124586), Map.entry("zombie_mace", 9422954), Map.entry("zombie_shield", 6993864), Map.entry("piglin_gold", 15778122), Map.entry("piglin_trust", 6805172), Map.entry("breeze_clone", 11832032), Map.entry("breeze_deflect", 8825087), Map.entry("axolotl_bucket", 15764648), Map.entry("gold_save", 16767082));

   }

   abstract int cardH();
   abstract int cardW();
   abstract int cardX();
   abstract int cardY();
   abstract int listLeft();
   abstract int rowPitch();
   abstract int searchY();
   abstract void softShadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int peak);
   abstract boolean worldsTabVisible();

static final int SEARCH_H = 18;

static final int STAGGER_MAX_STEPS = 10;

static final int SHADOW = 656648;

static final int ACCENT_BRIGHT = 16756912;

static final int TEXT_MAIN = 16643059;

static final int TEXT_DIM = 11570838;

static final int TEXT_FAINT = 9400954;

static final Component[] TAB_LABELS;

static final Component HINT_SELECT;

static final Component HINT_STUDY;

static final Component HINT_SCROLL;

static final Component TIP_CLOSE;

static final Component TIP_SETTINGS;

static final Component TIP_GUI_VERSION;

static final Component TIP_CLEAR;

static final Component TIP_CLEAR_CONFIRM;

static final Component TIP_RESTORE;

static final Component LABEL_WHAT_YOU_DID;

static final Component LABEL_SECTION_MESSAGE;

static final Component TIP_DELETE;

EditBox searchBox;

String filter = "";

boolean showWorlds = true;

boolean showTips = false;

boolean showStudy = false;

String selectedArchiveId = null;

List<MessageHistoryEntry> selectedEntries = new ArrayList();

long openTime = 0L;

float cardLift = 0.0F;

float viewOff;

long lastMs = 0L;

float frameDt = 1.0F;

float scrollPos = 0.0F;

float scrollTarget = 0.0F;

int maxScroll = 0;

float scrollGlow = 0.0F;

float searchGlow = 0.0F;

int searchClearX0;

int searchClearY0;

int searchClearX1;

int searchClearY1;

boolean searchClearValid = false;

boolean scrollDragging = false;

int scrollGrabOffset = 0;

int trackX0;

int trackY0;

int trackX1;

int trackY1;

int thumbX0;

int thumbY0;

int thumbX1;

int thumbY1;

final SpringValue tabInd = new SpringValue(-1.0F);

final float[] tabActive = new float[4];

float[] rowHover = new float[0];

float[] rowSelect = new float[0];

float scrollFade = 0.0F;

float scrollTrackHover = 0.0F;

float scrollBright = 0.0F;

float clearPillHover = 0.0F;

float restorePillHover = 0.0F;

float closeHover = 0.0F;

float gearHover = 0.0F;

float backHover = 0.0F;

float detailCloseHover = 0.0F;

float detailDeleteHover = 0.0F;

long actionFlashMs = 0L;

long rippleMs = 0L;

float rippleX = 0.0F;

float rippleY = 0.0F;

int sourceFilter = 0;

boolean sortAscending = false;

final int[][] filterChipBounds = new int[3][4];

int sortX0;

int sortY0;

int sortX1;

int sortY1;

boolean sortValid = false;

float sortHover = 0.0F;

final float[] chipHover = new float[3];

final float[] chipActive = new float[3];

String[] filterLabels = new String[3];

String sortLabel = "";

boolean filterLabelsValid = false;

boolean sortLabelValid = false;

long filterLabelsEpoch = -1L;

long sortLabelEpoch = -1L;

String sectionWhenText;

String sectionWhenValue;

long sectionWhenEpoch = -1L;

String countText = "";

int cachedCountValue = -1;

boolean cachedCountWorlds = false;

long countTextEpoch = -1L;

long pfRowsFavRev = -1L;

long pfRowsDiscRev = -1L;

long pfRowsEpoch = -1L;

final List<PfRow> pfRows = new ArrayList();

String pfHeaderLabel;

int pfHeaderLabelCount = -1;

long pfHeaderLabelEpoch = -1L;

String pfHintText;

boolean pfHintScrollable;

long pfHintEpoch = -1L;

int cpX0;

int cpY0;

int cpX1;

int cpY1;

boolean cpValid = false;

float detailCopyHover = 0.0F;

long copyFlashMs = 0L;

final float[] tabHover = new float[4];

static final DateTimeFormatter WHEN_FORMAT;

int selectedRowIndex = -1;

boolean detailOpen = false;

boolean detailIsTip = false;

boolean piglinFavoritesOpen = false;

int pfBtnX0;

int pfBtnY0;

int pfBtnX1;

int pfBtnY1;

boolean pfBtnValid = false;

int pfX0;

int pfY0;

int pfX1;

int pfY1;

boolean pfBoundsValid = false;

final List<int[]> pfRowBounds = new ArrayList();

final List<String> pfShownIds = new ArrayList();

int pfScroll = 0;

int pfMaxScroll = 0;

long pfOpenedMs = 0L;

final Map<String, Float> pfRowHover = new HashMap();

final Map<String, Long> pfToggleMs = new HashMap();

String detailMobId = "";

String detailMsg = "";

String detailMobName = "";

String detailWhen = "";

long detailTime = 0L;

long detailClosingMs = 0L;

String detailArchiveId = "";

int detailEntryIndex = -1;

MessageHistoryEntry detailEntry = null;

int detailSource = 0;

long armDeleteMs = 0L;

long armClearMs = 0L;

boolean restoreAvailable = false;

boolean restoreInFlight = false;

int detailX0;

int detailY0;

int detailX1;

int detailY1;

boolean detailBoundsValid = false;

int dcX0;

int dcY0;

int dcX1;

int dcY1;

boolean dcValid = false;

int ddX0;

int ddY0;

int ddX1;

int ddY1;

boolean ddValid = false;

int clearX0;

int clearY0;

int clearX1;

int clearY1;

boolean clearValid = false;

int restX0;

int restY0;

int restX1;

int restY1;

boolean cleanupOpen = false;

int clnX0;

int clnY0;

int clnX1;

int clnY1;

boolean clnValid = false;

long armCleanupAllMs = 0L;

long cleanupFlashMs = 0L;

int cleanupFlashCount = -1;

final List<int[]> cleanupBtnBounds = new ArrayList();

int cpX0p;

int cpY0p;

int cpX1p;

int cpY1p;

boolean cleanupPanelValid = false;

boolean restValid = false;

int footerSepColor = 1581876;

float footerSepMix = 0.5F;

int footerEdgeInset = 0;

int footerEdge;

int footerFootY;

float footerFootA;

boolean footerActive = false;

boolean footerClearVisible = false;

boolean footerRestoreVisible = false;

boolean footerClnVisible = false;

long pfShownCount = -1L;

int pfBorderColor = 0x5A2432;

int pfTitleDx = 27;

int pfNameColorBase = 0xFDF3F3;

int pfCbPlateColor = 0x2B121D;

int pfCbEdgeColor = 0x5A2432;

int pfScrollbarColor = 0x2B121D;

boolean detailIsStudy = false;

String detailTitle = "";

String detailCause = "";

long dcPressMs = 0L;

long ddPressMs = 0L;

long cpPressMs = 0L;

int backX0;

int backY0;

int backX1;

int backY1;

boolean backVisible = false;

int gearX0;

int gearY0;

int gearX1;

int gearY1;

int closeX0;

int closeY0;

int closeX1;

int closeY1;

int verX0;

int verY0;

int verX1;

int verY1;

float verHover = 0.0F;

final int[][] tabBounds = new int[4][4];

final List<RowRef> rowRefs = new ArrayList();

int rowRefCount = 0;

List<Row> cachedRows = new ArrayList();

boolean rowsDirty = true;

String cachedFilter = null;

boolean cachedShowWorlds = false;

boolean cachedShowTips = false;

boolean cachedShowStudy = false;

String cachedSelectedArchiveId = null;

List<MessageHistoryEntry> cachedSelectedEntriesSnapshot = null;

int cachedSourceFilter = -1;

boolean cachedSortAscending = false;

int cachedRevision = -1;

long lastRowsBuildMs = 0L;

   long hayEpoch = -1L;

MessageHistoryEntry[] hayRefs = null;

String[] hayValues = null;

MessageHistoryEntry[] orderRefs = null;

long[] orderKeys = null;

boolean orderAscending = false;

static final Map<String, ItemStack> MOB_ICON_CACHE;

static final Map<String, ItemStack> WORLD_ICON_CACHE;

static final Map<String, Integer> TIP_ACCENT;

static final int FRAME_RADIUS = 6;

int listRight() {
      return this.cardX() + this.cardW() - 12;
   }

int headY() {
      return this.cardY() + 8;
   }

boolean showFilterRow() {
      return !this.showWorlds && !this.showTips && !this.showStudy;
   }

int filterY() {
      return this.searchY() + 18 + 3;
   }

int headBottom() {
      return this.listTop() - 3;
   }

int listBottom() {
      return Math.max(this.listTop() + this.rowPitch(), this.cardY() + this.cardH() - 30);
   }

int activeTab() {
      return this.showWorlds ? 0 : (this.showStudy ? 3 : (this.showTips ? 2 : 1));
   }

boolean inWorld() {
      return MessageHistoryManager.get().currentArchiveId() != null;
   }

boolean hardcoreMode() {
      return SmartAnimalsClientConfig.getInstance().isInterestingGame();
   }

int visibleTabCount() {
      if (this.hardcoreMode()) {
         return this.worldsTabVisible() ? 2 : 1;
      } else {
         return this.worldsTabVisible() ? 4 : 3;
      }
   }

int logicalForSlot(int slot) {
      if (this.hardcoreMode()) {
         return this.worldsTabVisible() ? slot : slot + 1;
      } else {
         return this.worldsTabVisible() ? slot : slot + 1;
      }
   }

int slotForLogical(int tab) {
      if (this.hardcoreMode()) {
         return this.worldsTabVisible() ? tab : tab - 1;
      } else {
         return this.worldsTabVisible() ? tab : tab - 1;
      }
   }

String preferredArchiveId() {
      return this.inWorld() ? MessageHistoryManager.get().currentArchiveId() : this.mostRecentArchiveId();
   }

void openSettings() {
      this.playClickSound();
      Minecraft.getInstance().setScreenAndShow(new SmartAnimalsConfigScreen(this));
   }

void toggleGuiVersion() {
      this.playClickSound();
      SmartAnimalsClientConfig cfg = SmartAnimalsClientConfig.getInstance();
      cfg.setHistoryGuiV2(!cfg.isHistoryGuiV2());
      cfg.saveGuiVersion();
      Minecraft.getInstance().setScreenAndShow(
              cfg.isHistoryGuiV2() ? new MessageHistoryScreenV2() : new MessageHistoryScreen());
   }

public boolean isPauseScreen() {
      return false;
   }

void openWorld(String archiveId) {
      this.closeDetail();
      this.selectedArchiveId = archiveId;
      this.selectedEntries = MessageHistoryManager.get().entriesFor(archiveId);
      this.showWorlds = false;
      this.showTips = false;
      this.showStudy = false;
      this.resetView();
   }

void backToWorlds() {
      this.closeDetail();
      this.selectedArchiveId = null;
      this.selectedEntries = new ArrayList();
      this.showWorlds = true;
      this.showTips = false;
      this.showStudy = false;
      this.resetView();
      MessageHistoryManager.get().loadAllWorlds();
   }

void markRowsDirty() {
      this.rowsDirty = true;
   }

   static final int ENTRY_INDEX_BITS = 21;

static final long ENTRY_INDEX_MASK = (1L << ENTRY_INDEX_BITS) - 1L;

long[] entryOrder(List<MessageHistoryEntry> entries) {
      boolean ascending = this.sortAscending;
      if (this.orderKeys != null && this.orderAscending == ascending
              && this.orderRefs != null && this.orderRefs.length == entries.size()) {
         boolean unchanged = true;
         for (int i = 0; i < entries.size(); i++) {
            if (this.orderRefs[i] != entries.get(i)) {
               unchanged = false;
               break;
            }
         }
         if (unchanged) {
            return this.orderKeys;
         }
      }
      this.orderRefs = entries.toArray(new MessageHistoryEntry[0]);
      this.orderKeys = entryOrderKeys(entries, ascending);
      this.orderAscending = ascending;
      return this.orderKeys;
   }

static long[] entryOrderKeys(List<MessageHistoryEntry> entries, boolean ascending) {
      int n = entries.size();
      long[] keys = new long[n];
      if (ascending) {
         for (int i = 0; i < n; ++i) {
            keys[i] = (entries.get(i).lastSeen() << ENTRY_INDEX_BITS) | i;
         }
      } else {

         for (int i = 0; i < n; ++i) {
            keys[i] = ((-entries.get(i).lastSeen()) << ENTRY_INDEX_BITS) | i;
         }
      }
      Arrays.sort(keys);
      return keys;
   }

   Row entryRow(MessageHistoryEntry e, int entryIndex, String archiveId) {
      Row r = new Row();
      r.kind = RowKind.ENTRY;
      r.title = this.cleanDesc(e.description());
      int var36 = e.count();
      r.sub = "x" + var36;
      r.desc = e.description();
      r.mobId = e.mobId();
      r.ts = e.lastSeen();
      r.archiveId = archiveId == null ? "" : archiveId;
      r.entryIndex = entryIndex;
      r.entry = e;
      r.source = e.source();
      r.icon = this.iconForMob(e.mobId());
      return r;
   }

   final class LazyEntryRows extends AbstractList<Row> {
      final List<MessageHistoryEntry> entries;
      final int[] order;
      final String archiveId;
      final Row[] materialized;

      LazyEntryRows(List<MessageHistoryEntry> entries, int[] order, String archiveId) {
         this.entries = entries;
         this.order = order;
         this.archiveId = archiveId;
         this.materialized = new Row[order.length];
      }

      @Override
      public int size() {
         return order.length;
      }

      @Override
      public Row get(int index) {
         Row row = materialized[index];
         if (row == null) {
            int entryIndex = order[index];
            row = entryRow(entries.get(entryIndex), entryIndex, archiveId);
            materialized[index] = row;
         }
         return row;
      }
   }

int drawHeaderText(GuiGraphicsExtractor g, String label, int x, int y, int color) {
      g.text(this.font, label, x, y, color);
      return x + GuiTextCache.width(this.font, label);
   }

String emptyText;

int emptyRevision = -1;

int emptyMode = -1;

String emptyArchive;

String emptyFilter;

List<MessageHistoryEntry> emptyEntriesRef;

long emptyEpoch = -1L;

String emptyMessage() {

      int revision = MessageHistoryManager.get().revision();
      int mode = (this.showWorlds ? 1 : 0) | (this.showTips ? 2 : 0) | (this.showStudy ? 4 : 0);
      String archiveId = this.selectedArchiveId != null ? this.selectedArchiveId : MessageHistoryManager.get().currentArchiveId();
      long epoch = GuiCacheCore.get().epoch();
      if (emptyText == null || emptyRevision != revision || emptyMode != mode
              || emptyEpoch != epoch || emptyEntriesRef != this.selectedEntries
              || !Objects.equals(emptyArchive, archiveId) || !Objects.equals(emptyFilter, this.filter)) {
         emptyRevision = revision;
         emptyMode = mode;
         emptyEpoch = epoch;
         emptyArchive = archiveId;
         emptyFilter = this.filter;
         emptyEntriesRef = this.selectedEntries;
         boolean any = this.showWorlds ? !MessageHistoryManager.get().index().isEmpty() : (this.showStudy ? !MessageHistoryManager.get().discoveriesFor(archiveId).isEmpty() : (this.showTips ? !MessageHistoryManager.get().tipsFor(archiveId).isEmpty() : !(this.selectedArchiveId != null ? this.selectedEntries : MessageHistoryManager.get().currentEntries()).isEmpty()));
         emptyText = !any
                 ? tr(this.showStudy ? "gui.smartanimals.history.empty_no_study" : (this.showTips ? "gui.smartanimals.history.empty_no_tips" : "gui.smartanimals.history.empty_no_records"))
                 : Component.translatable("gui.smartanimals.history.empty_no_match", new Object[]{this.filter}).getString();
      }
      return emptyText;
   }

   String cleanupTargetArchive() {
      if (!this.showWorlds && !this.showTips && !this.showStudy
              && this.selectedArchiveId != null) {
         return this.selectedArchiveId;
      }
      return MessageHistoryManager.get().currentArchiveId();
   }

void runCleanup(int maxRemove) {
      String target = this.cleanupTargetArchive();
      if (target == null) {
         return;
      }
      this.cleanupOpen = false;
      this.armCleanupAllMs = 0L;
      MessageHistoryManager.get().cleanupOldestAsync(target, maxRemove, (removed) ->

              Minecraft.getInstance().execute(() -> {
         if (removed > 0) {
            this.cleanupFlashCount = removed;
            this.cleanupFlashMs = System.currentTimeMillis();
            if (this.selectedArchiveId != null) {
               this.selectedEntries = MessageHistoryManager.get().entriesFor(this.selectedArchiveId);
            }
            this.actionFlashMs = System.currentTimeMillis();
            this.markRowsDirty();
         }
      }));
   }

void handleCleanupAction(int action, long nowMs) {
      int[] presets = {50, 100, 250, 500};
      com.smartanimals.client.SmartAnimalsClientConfig cfg =
              com.smartanimals.client.SmartAnimalsClientConfig.getInstance();
      switch (action) {
         case 0, 1, 2, 3 -> this.runCleanup(presets[action]);
         case 4 -> {
            if (armed(this.armCleanupAllMs, nowMs)) {
               this.armCleanupAllMs = 0L;
               this.runCleanup(Integer.MAX_VALUE);
            } else {
               this.armCleanupAllMs = nowMs;
            }
         }
         case 5 -> {
            cfg.setHistoryCleanupEnabled(!cfg.isHistoryCleanupEnabled());
            cfg.saveHistoryCleanup();
         }
         case 6 -> {
            int[] opts = com.smartanimals.client.SmartAnimalsClientConfig
                    .HISTORY_CLEANUP_INTERVALS;
            int cur = cfg.getHistoryCleanupIntervalHours();
            int next = opts[0];
            for (int i = 0; i < opts.length; i++) {
               if (opts[i] == cur) {
                  next = opts[(i + 1) % opts.length];
                  break;
               }
            }
            cfg.setHistoryCleanupIntervalHours(next);
            cfg.saveHistoryCleanup();
         }
         case 7 -> {
            int[] opts = com.smartanimals.client.SmartAnimalsClientConfig
                    .HISTORY_CLEANUP_COUNTS;
            int cur = cfg.getHistoryCleanupCount();
            int next = opts[0];
            for (int i = 0; i < opts.length; i++) {
               if (opts[i] == cur) {
                  next = opts[(i + 1) % opts.length];
                  break;
               }
            }
            cfg.setHistoryCleanupCount(next);
            cfg.saveHistoryCleanup();
         }
         default -> { }
      }
   }

void registerRowRef(int index, Row r, int ry0, int ry1) {
      RowRef ref;
      if (this.rowRefCount < this.rowRefs.size()) {
         ref = (RowRef)this.rowRefs.get(this.rowRefCount);
      } else {
         ref = new RowRef();
         this.rowRefs.add(ref);
      }

      ++this.rowRefCount;
      ref.x0 = this.listLeft();
      ref.y0 = Math.max(ry0, this.listTop());
      ref.x1 = this.listRight();
      ref.y1 = Math.min(ry1, this.listBottom());
      ref.index = index;
      ref.row = r;
   }

final Map<String, String> tipTitles = new HashMap<>();

long tipTitlesEpoch = -1L;

String tipTitle(String tipName) {
      if (tipName.isEmpty()) {
         return "";
      }

      long epoch = GuiCacheCore.get().epoch();
      if (epoch != tipTitlesEpoch) {
         tipTitles.clear();
         tipTitlesEpoch = epoch;
      }
      String cached = tipTitles.get(tipName);
      if (cached != null) {
         return cached;
      }
      String key = "tip.smartmobs.name." + tipName;
      String resolved = !Language.getInstance().has(key) ? "" : Component.translatable(key).getString();
      tipTitles.put(tipName, resolved);
      return resolved;
   }

void drawTipsBackdrop(GuiGraphicsExtractor g, float cardIn) {
      int x0 = this.listLeft() - 5;
      int y0 = this.listTop() - 4;
      int w = this.listRight() - this.listLeft() + 10;
      int h = this.listBottom() - this.listTop() + 8;
      fillRounded(g, x0, y0, w, h, 10, argb((int)(cardIn * 52.0F), 0x180B12));
      fillRoundedOutline(g, x0, y0, w, h, 10, true, true, 1, argb((int)(cardIn * 46.0F), 0x5A2432));
   }

void drawListVeils(GuiGraphicsExtractor g, int viewport, float cardIn) {
      if (viewport > 0) {
         int veil = Math.min(11, Math.max(3, viewport / 4));
         int left = this.listLeft();
         int width = this.listRight() - left;
         int peak = (int)(cardIn * 122.0F);
         int above = (int)((float)peak * clamp01(this.scrollPos / (float)veil));
         if (above > 0) {
            SmoothShapes.fadedVeil(g, left, this.listTop(), width, veil, 0x33141F, above, true);
         }

         int below = (int)((float)peak * clamp01(((float)this.maxScroll - this.scrollPos) / (float)veil));
         if (below > 0) {
            SmoothShapes.fadedVeil(g, left, this.listBottom() - veil, width, veil, 0x33141F, below, false);
         }

      }
   }

void drawScrollBar(GuiGraphicsExtractor g, int rowCount, int viewportH, int mouseX, int mouseY, float cardIn) {
      int contentH = rowCount * this.rowPitch();
      if (contentH <= viewportH) {
         this.trackX1 = this.trackX0;
         this.thumbX1 = this.thumbX0;
         this.scrollFade = 0.0F;
      } else {
         int tw = 6;
         this.trackX0 = this.listRight() + 5;
         this.trackX1 = this.trackX0 + tw;
         this.trackY0 = this.listTop();
         this.trackY1 = this.listTop() + viewportH;
         int trackH = this.trackY1 - this.trackY0;
         boolean overTrack = contains(mouseX, mouseY, this.trackX0 - 2, this.trackY0, tw + 4, trackH);
         float presence = spring(this.scrollFade, !overTrack && !this.scrollDragging && !(this.scrollGlow > 0.05F) ? 0.45F : 1.0F, 0.13F, this.frameDt);
         this.scrollFade = presence;
         this.scrollTrackHover = spring(this.scrollTrackHover, overTrack ? 1.0F : 0.0F, 0.3F, this.frameDt);
         int shell = (int)(presence * cardIn * 220.0F);
         fillRounded(g, this.trackX0, this.trackY0, tw, trackH, 3, argb((int)((float)shell * 0.46F), mix(0x1C0B12, 0x2A1018, this.scrollTrackHover)));
         float ratio = (float)viewportH / (float)contentH;
         int thumbH = Math.max(24, (int)((float)trackH * ratio));
         float span = this.maxScroll <= 0 ? 0.0F : this.scrollPos / (float)this.maxScroll;
         float thumbYf = (float)this.trackY0 + span * (float)(trackH - thumbH);
         int thumbY = (int)Math.floor((double)thumbYf);
         float thumbSub = thumbYf - (float)thumbY;
         this.thumbX0 = this.trackX0;
         this.thumbX1 = this.trackX1;
         this.thumbY0 = thumbY;
         this.thumbY1 = thumbY + thumbH;
         boolean overThumb = contains(mouseX, mouseY, this.thumbX0, thumbY, tw, thumbH);
         this.scrollBright = spring(this.scrollBright, this.scrollDragging ? 1.0F : (overThumb ? 0.75F : 0.0F), 0.28F, this.frameDt);
         float bright = Math.max(this.scrollBright, this.scrollGlow);
         g.pose().pushMatrix();
         g.pose().translate(0.0F, thumbSub);
         float lift = Math.max(bright, this.scrollTrackHover);
         softShadow(g, this.trackX0, thumbY, tw, thumbH, 3, (int)((30.0F + 80.0F * lift) * presence * cardIn));
         int thumbA = (int)(cardIn * (70.0F + 165.0F * presence));
         fillRounded(g, this.trackX0, thumbY, tw, thumbH, 3, argb(thumbA, mix(0x5C1F2C, 0xFFD0D0, 0.35F + bright * 0.55F)));
         g.pose().popMatrix();
      }
   }

void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
      fillRoundedOutline(g, x, y, w, h, 6, true, true, 1, color);
   }

void drawRipple(GuiGraphicsExtractor g, long ms, float alpha) {
      if (this.rippleMs != 0L && !(alpha <= 0.01F)) {
         float t = clamp01((float)(ms - this.rippleMs) / 460.0F);
         if (t >= 1.0F) {
            this.rippleMs = 0L;
         } else {
            float eased = easeOutQuint(t);
            float radius = 3.0F + 20.0F * eased;
            float fade = (1.0F - t) * (1.0F - t) * alpha;
            SmoothShapes.circle(g, (double)this.rippleX, (double)this.rippleY, (double)radius, argb((int)(fade * 20.0F), 0xFF4D4D));
            SmoothShapes.ring(g, (double)this.rippleX, (double)this.rippleY, (double)radius, (double)1.2F, argb((int)(fade * 150.0F), 0xFFB0B0));
         }
      }
   }

void spawnRipple(double x, double y) {
      this.rippleX = (float)x;
      this.rippleY = (float)y;
      this.rippleMs = System.currentTimeMillis();
   }

void drawCardBackdrop(GuiGraphicsExtractor g, float cardIn) {
      int cardA = (int)(cardIn * 255.0F);
      g.fill(0, 0, this.width, this.height, argb((int)(cardIn * 255.0F * 0.3F), 0x0A0508));
      softShadow(g, this.cardX(), this.cardY(), this.cardW(), this.cardH(), 6, (int)(cardIn * 112.0F));
      fillRounded(g, this.cardX(), this.cardY(), this.cardW(), this.cardH(), 6, argb((int)((float)cardA * 0.66F), 0x33141F));
      int glass = 6;
      SmoothShapes.fadedVeil(g, this.cardX() + glass, this.cardY() + glass, this.cardW() - glass * 2, this.cardH() - glass, 0x0A0408, (int)((float)cardA * 0.34F), false);
      this.drawBorder(g, this.cardX(), this.cardY(), this.cardW(), this.cardH(), argb((int)((float)cardA * 0.78F), 0x5A2432));
      int hb = this.headBottom();
      fillRounded(g, this.cardX() + 1, this.cardY() + 1, this.cardW() - 2, hb - (this.cardY() + 1), 6, true, false, argb((int)((float)cardA * 0.7F), 0x1F0C15));
      this.hGradient(g, this.cardX() + 1, this.cardY() + 1, this.cardW() - 2, hb - (this.cardY() + 1), argb((int)(cardIn * 24.0F), 0xFF4D4D), 0, 10);
      this.cardHeadRule(g, cardIn);
   }

void cardHeadRule(GuiGraphicsExtractor g, float cardIn) {
   }

int syncScrollState(int rowCount, int viewportH) {
      this.maxScroll = Math.max(0, rowCount * this.rowPitch() - viewportH);
      if (this.maxScroll == 0) {
         this.scrollPos = 0.0F;
         this.scrollTarget = 0.0F;
      }

      this.scrollTarget = clamp(this.scrollTarget, 0.0F, (float)this.maxScroll);
      float prevScroll = this.scrollPos;
      float follow = 1.0F - (float)Math.exp((double)(-this.frameDt / 4.0F));
      this.scrollPos += (this.scrollTarget - this.scrollPos) * follow;
      this.scrollPos = clamp(this.scrollPos, 0.0F, (float)this.maxScroll);
      if (Math.abs(this.scrollTarget - this.scrollPos) < 0.25F) {
         this.scrollPos = this.scrollTarget;
      }

      if (Math.abs(this.scrollPos - prevScroll) > 0.02F) {
         this.scrollGlow = 1.0F;
      }

      this.scrollGlow = Math.max(0.0F, this.scrollGlow - 0.045F * this.frameDt);
      int sOff = (int)Math.floor((double)this.scrollPos);
      if (this.rowHover.length < rowCount) {
         float[] grown = new float[rowCount];
         System.arraycopy(this.rowHover, 0, grown, 0, this.rowHover.length);
         this.rowHover = grown;
      }

      if (this.rowSelect.length < rowCount) {
         float[] grown = new float[rowCount];
         System.arraycopy(this.rowSelect, 0, grown, 0, this.rowSelect.length);
         this.rowSelect = grown;
      }

      return sOff;
   }

void drawActionFlash(GuiGraphicsExtractor g, long ms, float cardIn) {
      if (this.actionFlashMs != 0L) {
         float flash = clamp01((float)(ms - this.actionFlashMs) / 320.0F);
         if (flash >= 1.0F) {
            this.actionFlashMs = 0L;
         } else {
            float fade = 1.0F - flash * flash;
            fillRounded(g, this.listLeft(), this.listTop(), this.listRight() - this.listLeft(), this.listBottom() - this.listTop(), 6, argb((int)(fade * 52.0F * cardIn), 0xFF4D4D));
         }
      }
   }

boolean footerPillsVisible(boolean rowsEmpty, boolean restoreVisible) {
      return !rowsEmpty || restoreVisible;
   }

long footerPillArmMs() {
      return 0L;
   }

void drawFooterPills(GuiGraphicsExtractor g, int mouseX, int mouseY, long ms, boolean rowsEmpty) {
      this.restoreAvailable = MessageHistoryManager.get().canRestoreCurrent();
      boolean clearVisible = !this.detailOpen && this.viewingCurrentArchive() && !rowsEmpty;
      boolean restoreVisible = !this.detailOpen && this.viewingCurrentArchive() && this.restoreAvailable;
      String cleanupTarget = this.cleanupTargetArchive();
      boolean clnVisible = !this.detailOpen && cleanupTarget != null
            && !this.showWorlds && !this.showTips && !this.showStudy;
      this.clearValid = clearVisible;
      this.clnValid = false;
      this.restValid = restoreVisible;
      this.footerClearVisible = clearVisible;
      this.footerRestoreVisible = restoreVisible;
      this.footerClnVisible = clnVisible;
      this.footerActive = false;
      if (!this.detailOpen && this.footerPillsVisible(rowsEmpty, restoreVisible)) {
         this.footerActive = true;
         float footA = easeOutExpo(clamp01((float)(ms - this.openTime - 240L) / 420.0F));
         int footY = this.listBottom() + 10 + (int)((1.0F - footA) * 4.0F);
         SmoothShapes.roundedRect(g, this.listLeft(), this.listBottom() + 6, this.listRight() - this.listLeft(), 1, 0, argb((int)(footA * 46.0F), mix(this.footerSepColor, 16731469, this.footerSepMix)));
         int fa = (int)(footA * 255.0F);
         int pillH = 14;
         int pillY = footY - 2;
         int edge = this.listRight() - this.footerEdgeInset;
         if (clearVisible) {
            boolean armClear = armed(this.armClearMs, ms);
            String clearLabel = tr(armClear ? "gui.smartanimals.history.clear_confirm" : "gui.smartanimals.history.clear");
            int w = GuiTextCache.width(this.font,clearLabel) + 16;
            int x0 = edge - w;
            boolean hov = contains(mouseX, mouseY, x0, pillY, w, pillH);
            this.clearPillHover = spring(this.clearPillHover, hov ? 1.0F : 0.0F, 0.35F, this.frameDt);
            this.drawPill(g, x0, pillY, w, pillH, clearLabel, true, armClear, this.clearPillHover, fa, ms, this.armClearMs);
            this.clearX0 = x0;
            this.clearY0 = pillY;
            this.clearX1 = x0 + w;
            this.clearY1 = pillY + pillH;
            if (hov) {
               g.setTooltipForNextFrame(armClear ? TIP_CLEAR_CONFIRM : TIP_CLEAR, mouseX, mouseY);
            }

            edge = x0 - 6;
         }

         if (restoreVisible) {
            String restoreLabel = tr("gui.smartanimals.history.restore");
            int w = GuiTextCache.width(this.font,restoreLabel) + 16;
            int x0 = edge - w;
            boolean hov = contains(mouseX, mouseY, x0, pillY, w, pillH);
            this.restorePillHover = spring(this.restorePillHover, hov ? 1.0F : 0.0F, 0.35F, this.frameDt);
            this.drawPill(g, x0, pillY, w, pillH, restoreLabel, false, false, this.restorePillHover, fa, ms, this.footerPillArmMs());
            this.restX0 = x0;
            this.restY0 = pillY;
            this.restX1 = x0 + w;
            this.restY1 = pillY + pillH;
            if (hov) {
               g.setTooltipForNextFrame(TIP_RESTORE, mouseX, mouseY);
            }

            edge = x0 - 6;
         }

         if (clnVisible) {
            String clnLabel = tr("gui.smartanimals.history.cleanup");
            int w = GuiTextCache.width(this.font,clnLabel) + 16;
            int x0 = edge - w;
            boolean hov = contains(mouseX, mouseY, x0, pillY, w, pillH);
            this.drawPill(g, x0, pillY, w, pillH, clnLabel, false, false, hov ? 1.0F : 0.0F, fa, ms, this.footerPillArmMs());
            this.clnX0 = x0;
            this.clnY0 = pillY;
            this.clnX1 = x0 + w;
            this.clnY1 = pillY + pillH;
            this.clnValid = true;
            edge = x0 - 6;
         }

         this.footerEdge = edge;
         this.footerFootY = footY;
         this.footerFootA = footA;
      }
   }

boolean pfRebuildOnFavRev() {
      return false;
   }

boolean pfRowSelectStyle() {
      return true;
   }

void pfOnRowsRebuilt(long ms) {
      this.pfShownCount = -1L;
      this.pfOpenedMs = ms;
      this.pfScroll = 0;
   }

void pfOnShownCount(int shownCount, long ms) {
      if (shownCount != this.pfShownCount) {
         this.pfShownCount = shownCount;
         this.pfOpenedMs = ms;
      }
   }

void pfDrawDim(GuiGraphicsExtractor g, float a) {
      if (a > 0.02F) {
         g.fill(0, 0, this.width, this.height, argb((int)(a * 128.0F), 722441));
      }
   }

void pfDrawShadow(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch, float a) {
      softShadow(g, cx, cy, cw, ch, 6, (int)(a * 132.0F));
   }

void pfDrawHeaderIcon(GuiGraphicsExtractor g, int cx, int cy, float a) {
      GuiIcons.drawSized(g, GuiIcons.STAR, cx + 9, cy + 6, 14,
              argb((int)(a * 255.0F), 0xFFB0B0));
   }

void drawPiglinFavoritesOverlay(GuiGraphicsExtractor g, int mouseX, int mouseY, float cardIn) {
      long ms = System.currentTimeMillis();
      long pfFavRev = PiglinFavoritesClient.revision();
      long pfDiscRev = PiglinDiscoveredClient.revision();
      long pfEpoch = GuiCacheCore.get().epoch();
      boolean pfRebuild = this.pfRebuildOnFavRev()
            ? pfFavRev != this.pfRowsFavRev || pfDiscRev != this.pfRowsDiscRev || pfEpoch != this.pfRowsEpoch
            : pfDiscRev != this.pfRowsDiscRev || pfEpoch != this.pfRowsEpoch;
      if (pfRebuild) {
         this.pfRowsFavRev = pfFavRev;
         this.pfRowsDiscRev = pfDiscRev;
         this.pfRowsEpoch = pfEpoch;
         this.pfRows.clear();
         for(PiglinTradeReward r : PiglinTradeRandomizer.getRewards()) {
            if (r != null && r.getItem() != null) {
               String iid = PiglinBarterMenu.createRewardId(r);
               if (iid != null && !iid.isEmpty() && PiglinDiscoveredClient.isDiscovered(iid)) {
                  ItemStack stack = ItemStack.EMPTY;
                  try {
                     if (BuiltInRegistries.ITEM.wrapAsHolder(r.getItem()).isBound()) {
                        stack = new ItemStack(r.getItem());
                     }
                  } catch (Throwable ignored) {
                  }
                  PfRow pfRow = new PfRow();
                  pfRow.id = iid;
                  pfRow.favoritable = r.getRarity() == PiglinTradeRarity.RARE || r.getRarity() == PiglinTradeRarity.VERY_RARE;
                  pfRow.fav = PiglinFavoritesClient.isFavorite(iid);
                  pfRow.stack = stack;
                  pfRow.name = GuiTextCache.localized(r.getItem().getDescriptionId());
                  this.pfRows.add(pfRow);
               }
            }
         }
         this.pfOnRowsRebuilt(ms);
      } else if (!this.pfRebuildOnFavRev() && this.pfRowsFavRev != pfFavRev) {
         this.pfRowsFavRev = pfFavRev;
         for (PfRow row : this.pfRows) {
            row.fav = PiglinFavoritesClient.isFavorite(row.id);
         }
      }
      int shownCount = this.pfRows.size();

      int cw = Math.min(380, this.width - 16);
      int ch = Math.max(90, Math.min(360, 26 + shownCount * 20 + 20));
      ch = Math.min(ch, this.height - 16);
      this.pfOnShownCount(shownCount, ms);
      int cx = (this.width - cw) / 2;
      float in = clamp01((float)(ms - this.pfOpenedMs) / 260.0F);
      float a = easeOutExpo(in);
      int cy = (this.height - ch) / 2 + Math.round((1.0F - easeOutBack(in)) * 8.0F);
      this.pfX0 = cx;
      this.pfY0 = cy;
      this.pfX1 = cx + cw;
      this.pfY1 = cy + ch;
      this.pfBoundsValid = true;
      this.pfDrawDim(g, a);
      this.pfDrawShadow(g, cx, cy, cw, ch, a);
      fillRounded(g, cx, cy, cw, ch, 6, argb((int)(a * 230.0F), 0x2E101B));
      fillRoundedOutline(g, cx, cy, cw, ch, 6, true, true, 1, argb((int)(a * 200.0F), this.pfBorderColor));
      this.pfDrawHeaderIcon(g, cx, cy, a);
      g.text(this.font, tr("gui.smartanimals.history.pf_title"), cx + this.pfTitleDx, cy + 9,
              argb((int)(a * 255.0F), 0xFFE9E9), false);
      int checkedShown = 0;

      for(PfRow pr : this.pfRows) {
         if (pr.fav) {
            ++checkedShown;
         }
      }

      String count = checkedShown + "/" + shownCount;
      g.text(this.font, count, cx + cw - 10 - GuiTextCache.width(this.font,count), cy + 9, argb((int)(a * 170.0F), 0xC4A0A6), false);
      SmoothShapes.fadedRail(g, cx + 10, cy + 24, cw - 20, 1, 0xFF4D4D, (int)(a * 55.0F));
      this.pfRowBounds.clear();
      this.pfShownIds.clear();
      int listTop = cy + 26;
      int listBottom = cy + ch - 20;
      int visibleRows = Math.max(1, (listBottom - listTop) / 20);
      this.pfMaxScroll = Math.max(0, shownCount - visibleRows);
      this.pfScroll = Math.min(Math.max(this.pfScroll, 0), this.pfMaxScroll);
      int y = listTop;
      int drawn = 0;

      for(int ri = this.pfScroll; ri < this.pfRows.size() && drawn < visibleRows; ++ri) {
         PfRow pfRow = this.pfRows.get(ri);
         String id = pfRow.id;
         boolean hov = mouseX >= cx + 4 && mouseX <= cx + cw - 10 && mouseY >= y - 1 && mouseY <= y + 17;
         float hv = spring((Float)this.pfRowHover.getOrDefault(id, 0.0F), hov ? 1.0F : 0.0F, 0.4F, this.frameDt);
         this.pfRowHover.put(id, hv);
         if (hv > 0.01F) {
            fillRounded(g, cx + 4, y - 1, cw - 8, 18, 3, argb((int)(a * hv * 38.0F), 0x6B2A33));
         }

         g.item(pfRow.stack, cx + 10, y);
         String fitName = GuiTextCache.fit(this.font, pfRow.name, cw - 56, "...");
         boolean selected = this.pfRowSelectStyle() && PiglinFavoritesClient.isFavorite(id);
         if (this.pfRowSelectStyle()) {
            int rowBg = selected ? 20 : (int)(a * hv * 38.0F);
            fillRounded(g, cx + 4, y - 1, cw - 8, 18, 3,
                    argb(rowBg, selected ? 0xFF4D4D : 0x6B2A33));
            if (selected) {
               fillRounded(g, cx + 4, y + 2, 2, 13, 1, argb((int)(a * 220.0F), 0xFF4D4D));
            }
         }
         int nameColor = selected ? 16777215 : mix(this.pfNameColorBase, 16777215, hv);
         g.text(this.font, fitName, cx + 30, y + 4,
                 argb((int)(a * (230.0F + hv * 25.0F)), nameColor), false);
         Long toggledAt = (Long)this.pfToggleMs.get(id);
         float bump = toggledAt == null ? 0.0F : (float)Math.sin((double)clamp01((float)(ms - toggledAt) / 320.0F) * Math.PI);
         int cbx = cx + cw - 22 - Math.round(bump);
         int cby = y + 2 - Math.round(bump);
         int cbSize = 12 + Math.round(bump) * 2;
         int plate = pfRow.fav ? 0x471E28 : mix(this.pfCbPlateColor, 0x3E1826, hv);
         int edge = pfRow.fav ? 0xA23A48 : mix(pfRow.favoritable ? this.pfCbEdgeColor : 0x3A1622, 0x6B2A33, hv);
         fillRounded(g, cbx, cby, cbSize, cbSize, 3, argb((int)(a * 220.0F), plate));
         fillRoundedOutline(g, cbx, cby, cbSize, cbSize, 3, true, true, 1, argb((int)(a * (220.0F + bump * 35.0F)), edge));
         if (pfRow.fav) {
            GuiIcons.drawCentered(g, 13, cbx, cby, cbSize, cbSize, argb((int)(a * 255.0F), 0xFF6B6B));
         }

         this.pfShownIds.add(id);
         this.pfRowBounds.add(new int[]{cx + 4, cx + cw - 10, y - 1, y + 17});
         y += 20;
         ++drawn;
      }

      if (this.pfMaxScroll > 0) {
         int trackX = cx + cw - 7;
         int trackH = listBottom - listTop;
         fillRounded(g, trackX, listTop, 3, trackH, 1, argb((int)(a * 120.0F), this.pfScrollbarColor));
         int thumbH = Math.max(12, trackH * visibleRows / shownCount);
         int thumbY = listTop + (trackH - thumbH) * this.pfScroll / this.pfMaxScroll;
         fillRounded(g, trackX, thumbY, 3, thumbH, 1, argb((int)(a * 220.0F), 0x6B2A33));
      }

      if (shownCount == 0) {
         List<String> emptyLines = GuiTextCache.wrap(this.font, tr("gui.smartanimals.history.pf_empty"), cw - 20);
         int ey = y;

         for(String el : emptyLines) {
            g.text(this.font, el, cx + 10, ey, argb((int)(a * 220.0F), 0xC4A0A6), false);
            Objects.requireNonNull(this.font);
            ey += 9 + 2;
         }
      }

      boolean pfScrollable = this.pfMaxScroll > 0;
      if (this.pfHintText == null || this.pfHintScrollable != pfScrollable || this.pfHintEpoch != pfEpoch) {
         this.pfHintEpoch = pfEpoch;
         this.pfHintScrollable = pfScrollable;
         String hint = tr("gui.smartanimals.history.pf_close_hint");
         this.pfHintText = pfScrollable ? hint + " · " + tr("gui.smartanimals.history.pf_scroll_hint") : hint;
      }

      g.text(this.font, GuiTextCache.fit(this.font, this.pfHintText, cw - 20, "..."), cx + 10, cy + ch - 14, argb((int)(a * 160.0F), 0xC4A0A6), false);
   }

protected abstract void drawDetailPanel(GuiGraphicsExtractor g, int mouseX, int mouseY);

void drawScreenOverlays(GuiGraphicsExtractor g, int mouseX, int mouseY, long ms, float cardIn, int overlayMouseX, int overlayMouseY) {
      if (this.piglinFavoritesOpen) {
         this.drawPiglinFavoritesOverlay(g, overlayMouseX, overlayMouseY, cardIn);
      }

      if (this.cleanupOpen && !this.detailOpen) {
         this.drawCleanupPanel(g, mouseX, mouseY, ms);
      }

      if (this.detailOpen) {
         this.drawDetailPanel(g, mouseX, mouseY);
      } else if (this.detailClosingMs != 0L) {
         if (ms - this.detailClosingMs >= 210L) {
            this.detailClosingMs = 0L;
         } else {
            this.drawDetailPanel(g, mouseX, mouseY);
         }
      } else {
         this.detailCloseHover = 0.0F;
         this.detailDeleteHover = 0.0F;
         this.detailCopyHover = 0.0F;
      }

      this.drawRipple(g, ms, cardIn);
      this.drawSnow(g, ms, cardIn);
   }

   private static final class SnowFlake {
      float bx;
      float y;
      float vy;
      float phase;
      float swayAmp;
      float swaySpeed;
      float size;
      float rotSpeed;
   }

   private SnowFlake[] snowFlakes;
   private int snowW = -1;
   private int snowH = -1;
   private final java.util.Random snowRnd = new java.util.Random(0xC0FFEE);

   private void drawSnow(GuiGraphicsExtractor g, long ms, float cardIn) {
      int w = this.width;
      int h = this.height;
      if (w <= 0 || h <= 0) {
         return;
      }
      if (this.snowFlakes == null || this.snowW != w || this.snowH != h) {
         int count = Math.max(26, Math.min(70, (w * h) / 34000));
         this.snowFlakes = new SnowFlake[count];
         for (int i = 0; i < count; i++) {
            SnowFlake f = new SnowFlake();
            f.bx = this.snowRnd.nextFloat() * w;
            f.y = this.snowRnd.nextFloat() * h;
            f.vy = 14.0F + this.snowRnd.nextFloat() * 26.0F;
            f.phase = this.snowRnd.nextFloat() * 6.2831855F;
            f.swayAmp = 4.0F + this.snowRnd.nextFloat() * 12.0F;
            f.swaySpeed = 0.5F + this.snowRnd.nextFloat() * 0.9F;
            f.size = 1.2F + this.snowRnd.nextFloat() * 1.2F;
            f.rotSpeed = 0.25F + this.snowRnd.nextFloat() * 0.6F;
            this.snowFlakes[i] = f;
         }
         this.snowW = w;
         this.snowH = h;
      }

      float dt = this.frameDt / 60.0F;
      float t = ms / 1000.0F;
      for (SnowFlake f : this.snowFlakes) {
         f.y += f.vy * dt;
         if (f.y > h + 4.0F) {
            f.y = -4.0F;
            f.bx = this.snowRnd.nextFloat() * w;
         }
         float twinkle = 0.55F + 0.45F * (float)Math.sin(t * 2.4F + f.phase * 3.0F);
         int a = (int)(cardIn * 215.0F * twinkle);
         if (a <= 2) {
            continue;
         }
         float sx = f.bx + (float)Math.sin(t * f.swaySpeed + f.phase) * f.swayAmp;
         float ang = t * f.rotSpeed + f.phase;
         int col = argb(a, 0xF4F9FF);
         boolean big = f.size > 1.7F;
         boolean mid = f.size > 1.35F;
         int arm = big ? 4 : (mid ? 3 : 2);
         double step = big ? 1.9 : 1.7;
         int cx = (int)sx;
         int cy = (int)f.y;
         g.fill(cx, cy, cx + 1, cy + 1, col);
         for (int k = 0; k < 6; k++) {
            double th = ang + k * 1.0471976;
            double ca = Math.cos(th);
            double sa = Math.sin(th);

            for (int r = 1; r <= arm; r++) {
               int px = (int)Math.round(sx + ca * r * step);
               int py = (int)Math.round(f.y + sa * r * step);
               g.fill(px, py, px + 1, py + 1, col);
            }
            if (!mid) {
               continue;
            }

            double rB = (arm - 0.6) * step;
            double ox = sx + ca * rB;
            double oy = f.y + sa * rB;
            for (int s = -1; s <= 1; s += 2) {
               double ba = th + s * 1.05;
               double bca = Math.cos(ba);
               double bsa = Math.sin(ba);
               for (int r = 1; r <= 2; r++) {
                  int px = (int)Math.round(ox + bca * r * 1.5);
                  int py = (int)Math.round(oy + bsa * r * 1.5);
                  g.fill(px, py, px + 1, py + 1, col);
               }
            }
            if (big) {

               double tx = sx + ca * (arm + 0.3) * step;
               double ty = f.y + sa * (arm + 0.3) * step;
               for (int s = -1; s <= 1; s += 2) {
                  double fa = th + s * 0.5;
                  int px = (int)Math.round(tx + Math.cos(fa) * 1.7);
                  int py = (int)Math.round(ty + Math.sin(fa) * 1.7);
                  g.fill(px, py, px + 1, py + 1, col);
               }
            }
         }
      }
   }

int mcTopButtonPass(MouseButtonEvent event, double mx, double my) {
      return -1;
   }

boolean mcCleanupBranch() {
      return true;
   }

boolean mcCleanupOutsideSound() {
      return true;
   }

boolean mcPressTimers() {
      return false;
   }

void mcDetailEnter() {
      this.cleanupOpen = false;
      this.armCleanupAllMs = 0L;
   }

boolean pfBtnEnabled() {
      return !this.cleanupOpen;
   }

void pfOnFavoritesOpened() {
      this.pfShownCount = -1L;
   }

void mcBeforeSearchClear() {
   }

void mcRefocusSearch() {
   }

String mcDetailTitle(RowRef ref) {
      return this.detailIsStudy
            ? ref.row.studyTitle
            : (this.detailIsTip ? this.tipTitle(ref.row.tip) : "");
   }

String mcDetailCause(RowRef ref) {
      return ref.row.kind == RowKind.ENTRY
            ? this.describeCause(
                  ref.row.desc, ref.row.mobId,
                  ref.row.entry != null ? ref.row.entry.cause() : MessageCause.UNKNOWN)
            : "";
   }

String mcDetailMobName(RowRef ref) {
      return ref.row.mobId.isEmpty() && ref.row.kind != RowKind.ENTRY
            ? "" : this.mobName(ref.row.mobId);
   }

boolean mcSortRequiresFilterRow() {
      return false;
   }

protected abstract boolean mcPreMainClick(MouseButtonEvent event, boolean isMouseOver, double mx, double my);

protected abstract boolean mcRowHit(RowRef ref, double mx, double my, MouseButtonEvent event);

protected boolean mcScreenClick(MouseButtonEvent event, boolean isMouseOver) {
      return super.mouseClicked(event, isMouseOver);
   }

public boolean mouseClicked(MouseButtonEvent event, boolean isMouseOver) {
      double mx = event.x();
      double my = event.y();
      int top = this.mcTopButtonPass(event, mx, my);
      if (top >= 0) {
         return top == 1;
      } else if (this.detailOpen) {
         return this.handleDetailClick(mx, my);
      } else if (this.handlePfButtonClick(mx, my)) {
         return true;
      } else if (this.piglinFavoritesOpen) {
         return this.handleFavoritesOverlayClick(mx, my);
      } else if (this.mcCleanupBranch() && this.cleanupOpen) {
         this.mcCleanupPanelClick(mx, my, System.currentTimeMillis());
         return true;
      } else {
         if (this.mcPreMainClick(event, isMouseOver, mx, my)) {
            return true;
         } else {
            return this.mcMainClick(mx, my, event);
         }
      }
   }

protected boolean handleDetailClick(double mx, double my) {
      this.mcDetailEnter();
      if (this.dcValid && mx >= (double)this.dcX0 && mx <= (double)this.dcX1 && my >= (double)this.dcY0 && my <= (double)this.dcY1) {
         this.spawnRipple(mx, my);
         if (this.mcPressTimers()) {
            this.dcPressMs = System.currentTimeMillis();
         }

         this.closeDetail();
         this.playClickSound();
         return true;
      } else if (this.ddValid && mx >= (double)this.ddX0 && mx <= (double)this.ddX1 && my >= (double)this.ddY0 && my <= (double)this.ddY1) {
         this.spawnRipple(mx, my);
         if (this.mcPressTimers()) {
            this.ddPressMs = System.currentTimeMillis();
         }

         this.playClickSound();
         if (armed(this.armDeleteMs, System.currentTimeMillis())) {
            this.armDeleteMs = 0L;
            this.deleteDetailedEntry();
         } else {
            this.armDeleteMs = System.currentTimeMillis();
         }

         return true;
      } else if (this.cpValid && mx >= (double)this.cpX0 && mx <= (double)this.cpX1 && my >= (double)this.cpY0 && my <= (double)this.cpY1) {
         this.spawnRipple(mx, my);
         if (this.mcPressTimers()) {
            this.cpPressMs = System.currentTimeMillis();
         }

         this.playClickSound();
         Minecraft.getInstance().keyboardHandler.setClipboard(this.detailMsg);
         this.copyFlashMs = System.currentTimeMillis();
         return true;
      } else {
         this.armDeleteMs = 0L;
         boolean inside = this.detailBoundsValid && mx >= (double)this.detailX0 && mx <= (double)this.detailX1 && my >= (double)this.detailY0 && my <= (double)this.detailY1;
         if (!inside) {
            this.closeDetail();
            this.playClickSound();
         }

         return true;
      }
   }

protected boolean handlePfButtonClick(double mx, double my) {
      if (!this.pfBtnEnabled() || !this.pfBtnValid
            || !(mx >= (double)this.pfBtnX0 && mx <= (double)this.pfBtnX1 && my >= (double)this.pfBtnY0 && my <= (double)this.pfBtnY1)) {
         return false;
      } else {
         this.piglinFavoritesOpen = !this.piglinFavoritesOpen;
         if (this.piglinFavoritesOpen) {
            PiglinFavoritesClient.request();
            PiglinDiscoveredClient.request();
            this.pfScroll = 0;
            this.pfOpenedMs = System.currentTimeMillis();
            this.pfOnFavoritesOpened();
            this.pfRowBounds.clear();
            this.pfShownIds.clear();
            this.pfShownIds.addAll(PiglinFavoritesClient.getFavorites());
         }

         this.playClickSound();
         return true;
      }
   }

protected boolean handleFavoritesOverlayClick(double mx, double my) {
      for(int i = 0; i < this.pfRowBounds.size(); ++i) {
         int[] b = (int[])this.pfRowBounds.get(i);
         if (mx >= (double)b[0] && mx <= (double)b[1] && my >= (double)b[2] && my <= (double)b[3]) {
            String id = i < this.pfShownIds.size() ? (String)this.pfShownIds.get(i) : null;
            if (id != null) {
               boolean currentlyFav = PiglinFavoritesClient.isFavorite(id);
               PiglinFavoritesClient.toggle(id, !currentlyFav);
               this.pfToggleMs.put(id, System.currentTimeMillis());
            }

            this.playClickSound();
            return true;
         }
      }

      if (!this.pfBoundsValid || !(mx < (double)this.pfX0) && !(mx > (double)this.pfX1) && !(my < (double)this.pfY0) && !(my > (double)this.pfY1)) {
         return true;
      } else {
         this.piglinFavoritesOpen = false;
         this.playClickSound();
         return true;
      }
   }

boolean mcCleanupPanelClick(double mx, double my, long nowMs) {
      if (this.cleanupPanelValid
            && mx >= (double)this.cpX0p && mx <= (double)this.cpX1p
            && my >= (double)this.cpY0p && my <= (double)this.cpY1p) {
         for (int[] b : this.cleanupBtnBounds) {
            if (mx >= (double)b[0] && mx <= (double)b[2]
                  && my >= (double)b[1] && my <= (double)b[3]) {
               this.playClickSound();
               this.handleCleanupAction(b[4], nowMs);
               return true;
            }
         }
         return true;
      } else {
         this.cleanupOpen = false;
         this.armCleanupAllMs = 0L;
         if (this.mcCleanupOutsideSound()) {
            this.playClickSound();
         }

         return false;
      }
   }

boolean mcSearchClearClick(double mx, double my) {
      if (!this.searchClearValid || !contains((int)mx, (int)my,
            this.searchClearX0, this.searchClearY0,
            this.searchClearX1 - this.searchClearX0,
            this.searchClearY1 - this.searchClearY0)) {
         return false;
      } else {
         this.mcBeforeSearchClear();
         this.filter = "";
         if (this.searchBox != null) {
            this.searchBox.setValue("");
            this.mcRefocusSearch();
         }

         this.scrollTarget = 0.0F;
         this.markRowsDirty();
         this.playClickSound();
         return true;
      }
   }

void mcFillDetailFields(RowRef ref) {
      this.selectedRowIndex = ref.index;
      this.detailIsTip = ref.row.kind == RowKind.TIP;
      this.detailIsStudy = ref.row.kind == RowKind.STUDY;
      this.detailTitle = this.mcDetailTitle(ref);
      this.detailMobId = ref.row.mobId;
      this.detailMsg = this.cleanDesc(ref.row.desc);
      this.detailMobName = this.mcDetailMobName(ref);
      this.detailWhen = this.formatWhen(ref.row.ts);
      this.detailArchiveId = ref.row.archiveId;
      this.detailEntryIndex = ref.row.entryIndex;
      this.detailEntry = ref.row.entry;
      this.detailSource = ref.row.source;
      this.detailCause = this.mcDetailCause(ref);
   }

void mcOpenDetailTail() {
      this.armDeleteMs = 0L;
      this.detailClosingMs = 0L;
      this.detailOpen = true;
      this.detailTime = System.currentTimeMillis();
   }

boolean mcMainClick(double mx, double my, MouseButtonEvent event) {
      if (contains((int)mx, (int)my, this.cardX(), this.cardY(), this.cardW(), this.cardH())) {
         this.spawnRipple(mx, my);
      }

      if (mx >= (double)this.closeX0 && mx <= (double)this.closeX1 && my >= (double)this.closeY0 && my <= (double)this.closeY1) {
         this.playClickSound();
         this.onClose();
         return true;
      } else if (mx >= (double)this.gearX0 && mx <= (double)this.gearX1 && my >= (double)this.gearY0 && my <= (double)this.gearY1) {
         this.openSettings();
         return true;
      } else if (mx >= (double)this.verX0 && mx <= (double)this.verX1 && my >= (double)this.verY0 && my <= (double)this.verY1) {
         this.toggleGuiVersion();
         return true;
      } else if (this.backVisible && mx >= (double)this.backX0 && mx <= (double)this.backX1 && my >= (double)this.backY0 && my <= (double)this.backY1) {
         this.playClickSound();
         this.backToWorlds();
         return true;
      } else {
         for(int t = 0; t < 4; ++t) {
            if ((t != 0 || this.worldsTabVisible()) && (!this.hardcoreMode() || t != 2 && t != 3)) {
               int[] b = this.tabBounds[t];
               if (mx >= (double)b[0] && mx <= (double)b[2] && my >= (double)b[1] && my <= (double)b[3]) {
                  if (t != this.activeTab()) {
                     this.playTabClickSound();
                     this.applyTab(t);
                  }

                  return true;
               }
            }
         }

         long nowMs = System.currentTimeMillis();
         if (this.clnValid && mx >= (double)this.clnX0 && mx <= (double)this.clnX1 && my >= (double)this.clnY0 && my <= (double)this.clnY1) {
            this.playClickSound();
            this.cleanupOpen = !this.cleanupOpen;
            this.armCleanupAllMs = 0L;
            return true;
         }

         if (this.cleanupOpen && this.mcCleanupPanelClick(mx, my, nowMs)) {
            return true;
         }

         if (this.clearValid && mx >= (double)this.clearX0 && mx <= (double)this.clearX1 && my >= (double)this.clearY0 && my <= (double)this.clearY1) {
            this.playClickSound();
            if (armed(this.armClearMs, nowMs)) {
               this.armClearMs = 0L;
               this.clearCurrentArchive();
            } else {
               this.armClearMs = nowMs;
            }

            return true;
         } else if (this.restValid && mx >= (double)this.restX0 && mx <= (double)this.restX1 && my >= (double)this.restY0 && my <= (double)this.restY1) {
            this.playClickSound();
            this.armClearMs = 0L;
            this.restoreCurrentArchive();
            return true;
         } else {
            boolean fr = this.showFilterRow();
            if (fr) {
               for(int i = 0; i < 3; ++i) {
                  int[] b = this.filterChipBounds[i];
                  if (mx >= (double)b[0] && mx <= (double)b[2] && my >= (double)b[1] && my <= (double)b[3]) {
                     this.playClickSound();
                     if (this.sourceFilter != i) {
                        this.sourceFilter = i;
                     }

                     this.scrollPos = 0.0F;
                     this.scrollTarget = 0.0F;
                     this.markRowsDirty();
                     return true;
                  }
               }
            }

            if (fr || !this.mcSortRequiresFilterRow()) {
               if (this.sortValid && mx >= (double)this.sortX0 && mx <= (double)this.sortX1 && my >= (double)this.sortY0 && my <= (double)this.sortY1) {
                  this.playClickSound();
                  this.sortAscending = !this.sortAscending;
                  this.sortLabelValid = false;
                  this.markRowsDirty();
                  return true;
               }
            }

            int ix = (int)mx;
            int iy = (int)my;
            if (this.maxScroll > 0 && contains(ix, iy, this.trackX0 - 1, this.trackY0, this.trackX1 - this.trackX0 + 2, this.trackY1 - this.trackY0)) {
               boolean onThumb = contains(ix, iy, this.thumbX0, this.thumbY0, this.thumbX1 - this.thumbX0, this.thumbY1 - this.thumbY0);
               this.scrollDragging = true;
               this.scrollGrabOffset = onThumb ? iy - this.thumbY0 : (this.thumbY1 - this.thumbY0) / 2;
               this.applyScrollFromThumb(my);
               this.playClickSound();
               return true;
            } else {
               for(int i = 0; i < this.rowRefCount; ++i) {
                  RowRef ref = (RowRef)this.rowRefs.get(i);
                  if (mx >= (double)ref.x0 && mx <= (double)ref.x1 && my >= (double)ref.y0 && my <= (double)ref.y1) {
                     return this.mcRowHit(ref, mx, my, event);
                  }
               }

               return false;
            }
         }
      }
   }

static void fillRounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
      SmoothShapes.roundedRect(g, x, y, w, h, radius, color);
   }

static void fillRounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, boolean roundTop, boolean roundBottom, int color) {
      SmoothShapes.roundedRect(g, x, y, w, h, radius, roundTop, roundBottom, color);
   }

static void fillRoundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, boolean roundTop, boolean roundBottom, int thickness, int color) {
      SmoothShapes.roundedOutline(g, x, y, w, h, radius, roundTop, roundBottom, Math.max(1, thickness), color);
   }

static void drawDot(GuiGraphicsExtractor g, int cx, int cy, int color) {
      SmoothShapes.circle(g, (double)cx, (double)cy, 1.4, color);
   }

static boolean contains(int mx, int my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

void hGradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int left, int right, int steps) {
      if (w > 0 && h > 0 && steps > 0) {
         for(int s = 0; s < steps; ++s) {
            float t0 = (float)s / (float)steps;
            float t1 = (float)(s + 1) / (float)steps;
            int sx = x + (int)((float)w * t0);
            int ex = x + (int)((float)w * t1);
            if (ex <= sx) {
               ex = sx + 1;
            }

            int col = mixArgb(left, right, (t0 + t1) * 0.5F);
            g.fill(sx, y, Math.min(ex, x + w), y + h, col);
         }

      }
   }

public void mouseMoved(double mouseX, double mouseY) {
      super.mouseMoved(mouseX, mouseY);
   }

void applyScrollFromThumb(double mouseY) {
      int trackH = this.trackY1 - this.trackY0;
      int thumbH = Math.max(1, this.thumbY1 - this.thumbY0);
      int usable = Math.max(1, trackH - thumbH);
      float frac = clamp((float)(mouseY - (double)this.scrollGrabOffset - (double)this.trackY0) / (float)usable, 0.0F, 1.0F);
      this.scrollTarget = frac * (float)this.maxScroll;
      this.scrollPos = this.scrollTarget;
      this.scrollGlow = 1.0F;
   }

void closeDetail() {
      if (this.detailOpen) {
         this.detailClosingMs = System.currentTimeMillis();
      }

      this.detailOpen = false;
      this.selectedRowIndex = -1;
      this.detailEntry = null;
      this.detailBoundsValid = false;
      this.dcValid = false;
      this.ddValid = false;
      this.cpValid = false;
      this.armDeleteMs = 0L;
   }

boolean viewingCurrentArchive() {
      if (this.showWorlds || this.showTips || this.showStudy) {
         return false;
      }
      String current = MessageHistoryManager.get().currentArchiveId();
      if (current == null) {
         return false;
      }

      String viewed = this.selectedArchiveId != null ? this.selectedArchiveId : current;
      return viewed.equals(current);
   }

void deleteDetailedEntry() {
      if (this.detailEntry != null && !this.detailArchiveId.isEmpty()) {

         MessageHistoryManager.get().deleteEntryMatchingAsync(this.detailArchiveId, this.detailEntry, (ok) -> {
            if (ok) {
               if (this.selectedArchiveId != null) {
                  this.selectedEntries = MessageHistoryManager.get().entriesFor(this.selectedArchiveId);
               }

               this.closeDetail();
               this.actionFlashMs = System.currentTimeMillis();
               this.markRowsDirty();
            }
         });
      }
   }

void clearCurrentArchive() {

      MessageHistoryManager.get().clearCurrentAsync((ok) -> {

         this.restoreAvailable = MessageHistoryManager.get().canRestoreCurrent();
         if (ok) {
            this.closeDetail();
            this.actionFlashMs = System.currentTimeMillis();
            this.markRowsDirty();
         }
      });
   }

void restoreCurrentArchive() {
      if (!this.restoreInFlight) {
         this.restoreInFlight = true;
         MessageHistoryManager.get().restoreCurrentAsync((ok) -> {
            this.restoreInFlight = false;
            if (!ok) {
               this.restoreAvailable = MessageHistoryManager.get().canRestoreCurrent();
            } else {
               this.restoreAvailable = MessageHistoryManager.get().canRestoreCurrent();
               this.closeDetail();
               this.actionFlashMs = System.currentTimeMillis();
               this.markRowsDirty();
            }
         });
      }
   }

static boolean armed(long armMs, long now) {
      return armMs != 0L && now - armMs <= 3000L;
   }

void playClickSound() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.playSound(ModSounds.UI_CLICK, 0.5F, 1.0F);
      }

   }

   void playTabClickSound() {
      com.smartanimals.client.compat.ClientCompat.playTabClickSound();

   }

static ItemStack safeStack(Item item) {
      try {
         return new ItemStack(item);
      } catch (Throwable var2) {
         return ItemStack.EMPTY;
      }
   }

String mobName(String mobId) {
      if (mobId != null && !mobId.isEmpty()) {
         try {
            Identifier id = Identifier.parse(mobId);
            Optional<Holder.Reference<EntityType<?>>> holderOpt = BuiltInRegistries.ENTITY_TYPE.get(id);
            if (holderOpt.isPresent()) {
               EntityType<?> type = (EntityType)((Holder.Reference)holderOpt.get()).value();
               return Component.translatable(type.getDescriptionId()).getString();
            }
         } catch (Exception var5) {
         }

         return mobId;
      } else {
         return "Command / system message";
      }
   }

String describeCause(String desc, String mobId, int cause) {
      String k = desc == null ? "" : desc.trim().toLowerCase(Locale.ROOT);
      String H = "gui.smartanimals.history.cause_";
      if (cause == 1) {
         return this.armedPlayerCause(desc, H);
      } else if (cause == 2) {
         return tr(H + "hostile");
      } else if (cause == 3) {
         return tr(H + "damage");
      } else if (isArmedPlayerDescription(desc)) {
         return this.armedPlayerCause(desc, H);
      } else if (!k.contains("cmd_") && !k.contains("get_result") && !k.contains("dump_settings") && !k.contains("setall_result") && !k.contains("cmd_color")) {
         if (k.contains("piglin_greeting")) {
            return tr(H + "barter_open");
         } else if (k.contains("piglin_trade_success")) {
            return tr(H + "trade_done");
         } else if (!k.contains("piglin_trade_refuse") && !k.contains("refuse_special") && !k.contains("piglin_trade_unusual")) {
            if (k.contains("piglin_trust_changed")) {
               return tr(H + "trust_changed");
            } else if (!k.contains("piglin_gold_save") && !k.contains("piglin_gold_returned")) {
               if (k.contains("piglin_discount")) {
                  return tr(H + "discount");
               } else if (!k.contains("piglin_no_gold") && !k.contains("not_enough_gold") && !k.contains("need_more")) {
                  if (k.contains("piglin_inventory_full")) {
                     return tr(H + "inventory_full");
                  } else if (!k.contains("piglin_spam_wait") && !k.contains("cursor_blocked")) {
                     if (k.contains("piglin_armor_required")) {
                        return tr(H + "no_gold_armor");
                     } else if (!k.contains("piglin_anger") && !k.contains("warning_stop")) {
                        if (!k.contains("piglin_nothing_left") && !k.contains("nothing_to_take") && !k.contains("offer_already_bought") && !k.contains("offer_unavailable") && !k.contains("buy_unavailable")) {
                           if (k.contains("cow_empty")) {
                              return tr(H + "cow_empty");
                           } else if (k.contains("creeper_blind_spot")) {
                              return tr(H + "blind_spot");
                           } else if (k.contains("warden")) {
                              return tr(H + "warden");
                           } else if (!k.contains("scared") && !k.contains("afraid") && !k.contains("angry") && !k.contains("enraged") && !k.contains("voice")) {
                              if (k.contains("welcome")) {
                                 return tr(H + "welcome");
                              } else {
                                 return mobId != null && !mobId.isEmpty() ? tr(H + "unknown") : tr(H + "recorded");
                              }
                           } else {
                              return tr(H + "unknown");
                           }
                        } else {
                           return tr(H + "offer_gone");
                        }
                     } else {
                        return tr(H + "angered");
                     }
                  } else {
                     return tr(H + "too_fast");
                  }
               } else {
                  return tr(H + "no_gold");
               }
            } else {
               return tr(H + "gold_saved");
            }
         } else {
            return tr(H + "trade_refused");
         }
      } else {
         return tr(H + "command");
      }
   }

String armedPlayerCause(String description, String keyPrefix) {
      if (description == null) {
         return tr(keyPrefix + "armed_player");
      } else {
         int separator = description.indexOf(124);
         if (separator <= 0) {
            return tr(keyPrefix + "armed_player");
         } else {
            String messageKey = description.substring(0, separator);
            String itemKey = description.substring(separator + 1);
            return isWeaponMessageKey(messageKey) && itemKey.startsWith("item.") ? Component.translatable(keyPrefix + "armed_player_item", new Object[]{Component.translatable(itemKey)}).getString() : tr(keyPrefix + "armed_player");
         }
      }
   }

static boolean isArmedPlayerDescription(String description) {
      if (description == null) {
         return false;
      } else {
         int separator = description.indexOf(124);
         String messageKey = separator < 0 ? description : description.substring(0, separator);
         return isWeaponMessageKey(messageKey);
      }
   }

static boolean isWeaponMessageKey(String messageKey) {
      return messageKey.startsWith("message.smartmobs.escape.") && (messageKey.contains(".player_item") || messageKey.contains(".herd_item") || messageKey.contains(".voice."));
   }

String worldModeLabel(MessageHistoryManager.WorldIndex world) {
      if (!world.localSave) {
         return tr("gui.smartanimals.history.mode_server");
      } else if (!world.modeKnown) {
         return tr("gui.smartanimals.history.mode_unknown");
      } else {
         String mode;
         if (world.hardcore) {
            mode = tr("gui.smartanimals.history.mode_hardcore");
         } else if (world.gameMode == GameType.SPECTATOR) {
            mode = tr("gui.smartanimals.history.mode_spectator");
         } else if (world.gameMode == GameType.ADVENTURE) {
            mode = tr("gui.smartanimals.history.mode_adventure");
         } else if (world.gameMode == GameType.CREATIVE) {
            mode = tr("gui.smartanimals.history.mode_creative");
         } else {
            mode = tr("gui.smartanimals.history.mode_survival");
         }

         if (world.hasCommands) {
            mode = mode + " · " + tr("gui.smartanimals.history.mode_cheats");
         }

         return mode;
      }
   }

static ItemStack buildWorldIcon(MessageHistoryManager.WorldIndex world) {
      if (!world.localSave) {
         return safeStack(Items.COMPASS);
      } else if (!world.modeKnown) {
         return safeStack(Items.PAPER);
      } else if (world.hardcore) {
         return safeStack(Items.TOTEM_OF_UNDYING);
      } else if (world.gameMode == GameType.SPECTATOR) {
         return safeStack(Items.SPYGLASS);
      } else if (world.gameMode == GameType.ADVENTURE) {
         return safeStack(Items.MAP);
      } else {
         return !world.hasCommands && world.gameMode != GameType.CREATIVE ? safeStack(Items.GRASS_BLOCK) : safeStack(Items.ENDER_EYE);
      }
   }

String formatWhen(long ts) {
      if (ts <= 0L) {
         return "time not recorded";
      } else {
         try {
            ZonedDateTime z = Instant.ofEpochSecond(ts).atZone(ZoneId.systemDefault());
            return WHEN_FORMAT.format(z);
         } catch (Exception var4) {
            return "time not recorded";
         }
      }
   }

String shortWhen(long ts) {
      if (ts <= 0L) {
         return "";
      } else {
         long diff = System.currentTimeMillis() / 1000L - ts;
         if (diff < 60L) {
            return tr("gui.smartanimals.history.time_now");
         } else if (diff < 3600L) {
            return tr("gui.smartanimals.history.time_min", diff / 60L);
         } else {
            return diff < 86400L ? tr("gui.smartanimals.history.time_hours", diff / 3600L) : tr("gui.smartanimals.history.time_days", diff / 86400L);
         }
      }
   }

static String tr(String key, Object... args) {

      return args.length == 0
              ? GuiTextCache.localized(key)
              : Component.translatable(key, args).getString();
   }

List<String> wrap(String text, int maxWidth) {
      return GuiTextCache.wrap(this.font, text, maxWidth);
   }

String ellipsis(String text, int maxWidth) {
      return GuiTextCache.fit(this.font, text, maxWidth, "…");
   }

static int argb(int a, int rgb) {
      return (a & 255) << 24 | rgb & 16777215;
   }

static int mix(int a, int b, float t) {
      t = clamp01(t);
      int ar = a >> 16 & 255;
      int ag = a >> 8 & 255;
      int ab = a & 255;
      int br = b >> 16 & 255;
      int bg = b >> 8 & 255;
      int bb = b & 255;
      int r = (int)((float)ar + (float)(br - ar) * t);
      int gg = (int)((float)ag + (float)(bg - ag) * t);
      int bl = (int)((float)ab + (float)(bb - ab) * t);
      return r << 16 | gg << 8 | bl;
   }

static int mixArgb(int a, int b, float t) {
      t = clamp01(t);
      int aa = a >> 24 & 255;
      int ab = b >> 24 & 255;
      int alpha = (int)((float)aa + (float)(ab - aa) * t);
      return alpha << 24 | mix(a & 16777215, b & 16777215, t) & 16777215;
   }

static float clamp(float v, float lo, float hi) {
      return v < lo ? lo : (v > hi ? hi : v);
   }

static float clamp01(float v) {
      return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
   }

static float easeOutExpo(float t) {
      t = clamp01(t);
      return t >= 1.0F ? 1.0F : (float)((double)1.0F - Math.pow((double)2.0F, (double)(-10.0F * t)));
   }

static float easeOutBack(float t) {
      t = clamp01(t);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float p = t - 1.0F;
      return 1.0F + c3 * p * p * p + c1 * p * p;
   }

static float easeOutQuint(float t) {
      t = clamp01(t);
      float p = 1.0F - t;
      return 1.0F - p * p * p * p * p;
   }

static float spring(float current, float target, float stiffness, float dt) {
      return current + (target - current) * Math.min(1.0F, stiffness * dt);
   }

static String stripIdPrefix(String id) {
      if (id == null) {
         return "";
      }

      String s = id;
      if (s.startsWith("sp_")) {
         return s.substring(3).replace('_', ' ').replaceAll("\\s+", " ").trim();
      }

      if (s.startsWith("mp_")) {
         s = s.substring(3);
         int us = s.lastIndexOf('_');
         if (us > 0) {
            s = s.substring(0, us) + ":" + s.substring(us + 1);
         }

         return s;
      }

      return s;
   }

   static GuiCache<String> descCache;

static GuiCache<String> descCache() {
      GuiCache<String> c = descCache;
      if (c == null || !c.isActive()) {
         descCache = c = GuiCacheCore.get().tryCache(
                 "gui.history.desc", String.class, 4096, true);
      }
      return c;
   }

String cleanDesc(String desc) {
      if (desc == null) {
         return "";
      }
      GuiCache<String> cache = descCache();
      if (cache != null) {
         String cached = cache.get(desc);
         if (cached != null) {
            return cached;
         }
      }
      String resolved = translateIfKey(stripDescPrefix(desc));
      if (cache != null) {
         cache.put(desc, resolved);
      }
      return resolved;
   }

static String stripDescPrefix(String desc) {
      if (desc == null) {
         return "";
      } else {
         String d;
         for(d = desc; d.startsWith("?"); d = d.substring(1)) {
         }

         while(!d.isEmpty() && d.codePointAt(0) > 65535) {
            d = d.substring(2);
         }

         return d.trim();
      }
   }

static String tipName(String desc) {
      String d = stripDescPrefix(desc);
      if (!d.startsWith("tip.smartmobs.")) {
         return "";
      } else {
         int bar = d.indexOf(124);
         if (bar > 0) {
            d = d.substring(0, bar);
         }

         int dot = d.lastIndexOf(46);
         return dot < 0 ? "" : d.substring(dot + 1);
      }
   }

String translateIfKey(String text) {
      text = legacyMessageKey(text);
      if (!text.equals("tip.smartmobs.panic") && !text.equals("tip.smartmobs.panic|tip.smartmobs.weapon_generic")) {
         int itemArgumentSeparator = text.indexOf(124);
         if (itemArgumentSeparator <= 0 || !text.startsWith("message.smartmobs.escape.") && !text.startsWith("tip.smartmobs.")) {
            if (!text.startsWith("message.smartmobs.") && !text.startsWith("tip.smartmobs.") && !text.startsWith("screen.smartanimals.") && !text.startsWith("gui.smartanimals.") && !text.startsWith("smartmobs.gui.")) {
               return text;
            } else {
               Language language = Language.getInstance();
               return !language.has(text) ? text : Component.translatable(text).getString();
            }
         } else {
            String messageKey = text.substring(0, itemArgumentSeparator);
            String itemKey = text.substring(itemArgumentSeparator + 1);
            return Component.translatable(messageKey, new Object[]{Component.translatable(itemKey)}).getString();
         }
      } else {
         return Component.translatable("tip.smartmobs.panic_generic").getString();
      }
   }

static String legacyMessageKey(String text) {
      String var10000;
      switch (text.trim().toLowerCase(Locale.ROOT)) {
         case "the pig ran wildly!":
         case "свинья поспешно покинула грязь.":
            var10000 = "message.smartmobs.pig_scared";
            break;
         case "the sheep is fleeing!":
            var10000 = "message.smartmobs.sheep_scared";
            break;
         case "baaaa! i'm outta here!":
            var10000 = "message.smartmobs.sheep_voice_panic";
            break;
         default:
            var10000 = text;
      }

      return var10000;
   }

@Environment(EnvType.CLIENT)
   static enum RowKind {
      WORLD,
      TIP,
      ENTRY,
      STUDY;

      static RowKind[] $values() {
         return new RowKind[]{WORLD, TIP, ENTRY, STUDY};
      }
   }

@Environment(EnvType.CLIENT)
   static final class Row {
      RowKind kind;
      String id = "";
      String title = "";
      String sub = "";
      String desc = "";
      String mobId = "";
      String tip = "";
      long ts = 0L;
      String archiveId = "";
      int entryIndex = -1;
      MessageHistoryEntry entry = null;
      int source = 0;
      ItemStack icon;
      int studyHue;
      String studyTitle;
      String cause;

      List<String> joinLines;
      int joinWidth = -1;
      String joinText;

      Row() {
         this.icon = ItemStack.EMPTY;
         this.studyHue = 16731469;
         this.studyTitle = "";
         this.cause = "";
      }
   }

static final class PfRow {
      String id = "";
      boolean favoritable;
      boolean fav;
      ItemStack stack = ItemStack.EMPTY;
      String name = "";
   }

@Environment(EnvType.CLIENT)
   static final class RowRef {
      int x0;
      int y0;
      int x1;
      int y1;
      int index;
      Row row;
   }

@Environment(EnvType.CLIENT)
   static final class SpringValue {
      float value;
      float velocity;

      SpringValue(float initial) {
         this.value = initial;
      }

      void set(float v) {
         this.value = v;
         this.velocity = 0.0F;
      }

      float update(float target, float stiffness, float damping, float dt) {
         float step;
         for(float remaining = clamp(dt, 0.0F, 3.0F); remaining > 0.0F; remaining -= step) {
            step = Math.min(remaining, 0.5F);
            float force = (target - this.value) * stiffness - this.velocity * damping;
            this.velocity += force * step;
            this.value += this.velocity * step;
         }

         if (Math.abs(target - this.value) < 0.01F && Math.abs(this.velocity) < 0.01F) {
            this.value = target;
            this.velocity = 0.0F;
         }

         return this.value;
      }
   }

   void beforeGetRows() {
   }

   abstract boolean loadEntriesOnArchiveTab(boolean wasNull);

   abstract boolean tipCardButtonsActive(float hv, boolean study);

   abstract boolean dragButtonAccepted(int button);

   abstract boolean scrollButtonAccepted(int button);

   abstract boolean cleanupScrollConsumes();

   abstract boolean worldIconCacheable(ItemStack stack);

List<Row> getRows() {
      this.beforeGetRows();
      int revision = MessageHistoryManager.get().revision();

      boolean structural = this.rowsDirty || this.cachedRows == null
              || !Objects.equals(this.cachedFilter, this.filter)
              || this.cachedShowWorlds != this.showWorlds
              || this.cachedShowTips != this.showTips
              || this.cachedShowStudy != this.showStudy
              || this.cachedSourceFilter != this.sourceFilter
              || this.cachedSortAscending != this.sortAscending
              || !Objects.equals(this.cachedSelectedArchiveId, this.selectedArchiveId)
              || this.cachedSelectedEntriesSnapshot != this.selectedEntries;
      boolean revisionChanged = this.cachedRevision != revision;
      boolean revisionDue = revisionChanged
              && System.currentTimeMillis() - this.lastRowsBuildMs >= ROWS_REVISION_INTERVAL_MS;
      if (structural || revisionDue) {
         this.cachedRows = this.buildRows();
         this.lastRowsBuildMs = System.currentTimeMillis();
         this.cachedFilter = this.filter;
         this.cachedShowWorlds = this.showWorlds;
         this.cachedShowTips = this.showTips;
         this.cachedShowStudy = this.showStudy;
         this.cachedSourceFilter = this.sourceFilter;
         this.cachedSortAscending = this.sortAscending;
         this.cachedSelectedArchiveId = this.selectedArchiveId;
         this.cachedSelectedEntriesSnapshot = this.selectedEntries;
         this.cachedRevision = revision;
         this.rowsDirty = false;
      }

      return this.cachedRows;
   }

void applyTab(int t) {
      this.closeDetail();
      if (t == 0) {
         this.showWorlds = true;
         this.showTips = false;
         this.showStudy = false;
         this.selectedArchiveId = null;
         MessageHistoryManager.get().loadAllWorlds();
      } else if (t == 1) {
         this.showWorlds = false;
         this.showTips = false;
         this.showStudy = false;
         boolean wasNull = this.selectedArchiveId == null;
         if (wasNull) {
            this.selectedArchiveId = this.preferredArchiveId();
         }
         if (this.loadEntriesOnArchiveTab(wasNull)) {
            this.selectedEntries = MessageHistoryManager.get().entriesFor(this.selectedArchiveId);
         }
      } else if (t == 2) {
         this.showWorlds = false;
         this.showTips = true;
         this.showStudy = false;
         if (this.selectedArchiveId == null) {
            this.selectedArchiveId = this.preferredArchiveId();
         }
      } else {
         this.showWorlds = false;
         this.showTips = false;
         this.showStudy = true;
         if (this.selectedArchiveId == null) {
            this.selectedArchiveId = this.preferredArchiveId();
         }
      }

      this.resetView();
   }

void drawTipCard(GuiGraphicsExtractor g, Row r, int x0, int x1, int ry0, int ry1, float ap, float hv, float sv, long ms, float dx) {
      int bx = x0 + 2;
      int br = x1 - 2;
      int h = ry1 - ry0;
      boolean study = r.kind == MessageHistoryScreen.RowKind.STUDY;
      int hue = study ? r.studyHue : (Integer)TIP_ACCENT.getOrDefault(r.tip, 16731469);
      float pulse = 0.6F + 0.4F * (float)((double)0.5F + (double)0.5F * Math.sin((double)ms / (double)300.0F));
      int lit = mix(hue, 15003391, 0.14F + 0.26F * hv);
      int bg = mix(mix(1252396, 1713206, hv), mix(1384756, hue, 0.09F), sv);
      float glow = Math.max(hv, sv * pulse);
      if (glow > 0.02F) {
         softShadow(g, bx, ry0, br - bx, h, 8, (int)(ap * (20.0F + 54.0F * glow)));
      }

      fillRounded(g, bx, ry0, br - bx, h, 8, argb((int)(ap * 255.0F * 0.72F), bg));
      fillRoundedOutline(g, bx, ry0, br - bx, h, 8, true, true, 1, argb((int)(ap * (0.36F + 0.46F * hv + 0.18F * sv) * 255.0F), mix(5907506, lit, 0.26F + 0.64F * hv)));
      int cy = ry0 + h / 2;
      int tx = bx + 10 + (int)dx;
      int bodyW = br - bx - 30;
      if (bodyW >= 30) {
         String when = r.sub;
         int whenW = when.isEmpty() ? 0 : GuiTextCache.width(this.font,when) + 8;
         int titleW = Math.max(20, bodyW - whenW);
         String title = study ? r.studyTitle : this.tipTitle(r.tip);
         int titleY = ry0 + 5;
         if (!title.isEmpty()) {
            g.text(this.font, this.ellipsis(title, titleW), tx, titleY, argb((int)(ap * 255.0F), mix(16643059, hue, 0.12F + 0.26F * hv)));
         }

         if (!when.isEmpty()) {
            g.text(this.font, when, br - 24 - GuiTextCache.width(this.font,when), titleY, argb((int)(ap * (170.0F + 70.0F * hv)), 9400954));
         }

         int bodyY = titleY + (title.isEmpty() ? 0 : 11);
         List<String> lines = this.wrap(r.title, bodyW);
         int shown = Math.min(2, lines.size());

         for(int i = 0; i < shown; ++i) {
            String line = (String)lines.get(i);
            if (i == 1 && lines.size() > 2) {

               if (lines != r.joinLines || bodyW != r.joinWidth) {
                  r.joinLines = lines;
                  r.joinWidth = bodyW;
                  r.joinText = this.ellipsis(line + " " + (String)lines.get(2), bodyW);
               }
               line = r.joinText;
            }

            g.text(this.font, line, tx, bodyY + i * 10, argb((int)(ap * (i == 0 ? 235.0F : 205.0F) + 20.0F * hv), mix(11570838, 13358312, hv)));
         }

         if (this.tipCardButtonsActive(hv, study)) {
            int btn = 18;
            int btnX = br - 10 - btn / 2 + (int)((1.0F - hv) * 4.0F);
            int btnY = cy - btn / 2;
            fillRounded(g, btnX, btnY, btn, btn, 6, argb((int)(ap * hv * 70.0F), mix(1451066, hue, 0.35F)));
            fillRoundedOutline(g, btnX, btnY, btn, btn, 6, true, true, 1, argb((int)(ap * hv * 150.0F), hue));
            GuiIcons.draw(g, 8, btnX + 3, btnY + 3, argb((int)(ap * hv * 230.0F), mix(hue, 16777215, 0.55F)));
         }

      }
   }

void drawPill(GuiGraphicsExtractor g, int x0, int y, int w, int h, String text, boolean danger, boolean isArmed, float hover, int fa, long ms, long armMs) {
      float hv = clamp01(hover);
      fa = (int)((float)fa * 0.7F);
      int bg;
      int border;
      int fg;
      if (danger) {
         bg = isArmed ? -14270659 : mix(-13428452, -10868188, hv);
         border = isArmed ? -4660776 : mix(-10868184, -16751258, hv);
         fg = isArmed ? -334884 : mix(-2053984, 16777215, hv);
      } else {
         bg = mix(2822685, 4069414, hv);
         border = mix(5907506, 16756912, hv);
         fg = mix(13226980, 16756912, hv);
      }

      if (hv > 0.02F) {
         softShadow(g, x0, y, w, h, 6, (int)((float)fa * (0.12F + 0.28F * hv)));
      }

      fillRounded(g, x0, y, w, h, 6, argb(fa, bg));
      if (isArmed) {
         float pulse = 0.6F + 0.4F * (float)((double)0.5F + (double)0.5F * Math.sin((double)ms / (double)190.0F));
         this.drawBorder(g, x0, y, w, h, argb((int)((float)fa * pulse), border));
         float left = clamp01((float)(3000L - (ms - armMs)) / 3000.0F);
         int progW = (int)Math.max(0.0F, (float)(w - 12) * left);
         if (progW > 0) {
            fillRounded(g, x0 + 6, y + h - 2, progW, 2, 1, argb(fa, -4660776));
         }
      } else {
         this.drawBorder(g, x0, y, w, h, argb((int)((float)fa * (0.45F + 0.45F * hv)), border));
      }

      Font var10001 = this.font;
      int var10003 = x0 + (w - GuiTextCache.width(this.font, text)) / 2;
      Objects.requireNonNull(this.font);
      g.text(var10001, text, var10003, y + (h - 9) / 2, argb(fa, fg));
   }

public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      if (!this.dragButtonAccepted(event.button())) {
         return false;
      }
      if (this.scrollDragging) {
         this.applyScrollFromThumb(event.y());
         return true;
      } else {
         return super.mouseDragged(event, dragX, dragY);
      }
   }

public boolean mouseReleased(MouseButtonEvent event) {
      if (this.scrollDragging && this.scrollButtonAccepted(event.button())) {
         this.scrollDragging = false;
         return true;
      } else {
         return super.mouseReleased(event);
      }
   }

public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.piglinFavoritesOpen) {
         this.pfScroll = Math.min(Math.max(this.pfScroll - (int)Math.signum(verticalAmount) * 2, 0), this.pfMaxScroll);
         return true;
      } else if (this.cleanupOpen && this.cleanupScrollConsumes()) {
         return true;
      } else if (!this.detailOpen && this.maxScroll > 0) {
         this.scrollTarget = clamp(this.scrollTarget - (float)(verticalAmount * (double)this.rowPitch() * (double)1.4F), 0.0F, (float)this.maxScroll);
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }
   }

ItemStack worldIcon(MessageHistoryManager.WorldIndex world) {
      String var10000 = world.archiveId;
      String key = var10000 + "|" + world.localSave + "|" + world.modeKnown + "|" + world.hardcore + "|" + String.valueOf(world.gameMode) + "|" + world.hasCommands;
      ItemStack cached = (ItemStack)WORLD_ICON_CACHE.get(key);
      if (cached != null && this.worldIconCacheable(cached)) {
         return cached;
      } else {
         ItemStack result = buildWorldIcon(world);
         if (this.worldIconCacheable(result)) {
            WORLD_ICON_CACHE.put(key, result);
         }
         return result;
      }
   }
   int sectionHeaderH = 15;
   float sectionLabelAlpha = 0.85F;
   int sectionLabelColor = 16756912;
   int sectionRuleTop = 11;
   float sectionRuleAlpha = 0.38F;
   int emptyTextColor = 9868950;

   void resetViewEnter() {
   }

   void resetViewMid() {
   }

   abstract boolean mobIconCacheable(ItemStack stack);

   abstract ItemStack mobEggIcon(EntityType<?> type, String mobId);

   abstract long emptyStateEnterMs();

   abstract void drawEmptyIcon(GuiGraphicsExtractor g, int cx, float cy, float ea);

   ItemStack iconForMob(String mobId) {
      if (mobId != null && !mobId.isEmpty()) {
         ItemStack cached = (ItemStack)MOB_ICON_CACHE.get(mobId);
         if (cached != null && this.mobIconCacheable(cached)) {
            return cached;
         }

         ItemStack result = this.buildIconForMob(mobId);
         if (this.mobIconCacheable(result)) {
            MOB_ICON_CACHE.put(mobId, result);
         }
         return result;
      } else {
         return ItemStack.EMPTY;
      }
   }

   void resetView() {
      this.resetViewEnter();
      this.filter = "";
      if (this.searchBox != null) {
         this.searchBox.setValue("");
      }

      this.scrollPos = 0.0F;
      this.scrollTarget = 0.0F;
      this.scrollDragging = false;
      this.rowHover = new float[0];
      this.rowSelect = new float[0];
      this.resetViewMid();
      this.armClearMs = 0L;
      MessageHistoryManager.get().refreshRestoreAvailable();
      this.restoreAvailable = MessageHistoryManager.get().canRestoreCurrent();
      this.markRowsDirty();
   }

int drawSection(GuiGraphicsExtractor g, Component label, List<String> lines, int tx, int ty, int inner, int fr, int lineH, int limitY) {
      if (ty + this.sectionHeaderH > limitY) {
         return ty;
      } else {
         g.text(this.font, label.getString().toUpperCase(Locale.ROOT), tx, ty, argb((int)((float)fr * this.sectionLabelAlpha), this.sectionLabelColor));
         SmoothShapes.roundedRect(g, tx, ty + this.sectionRuleTop, inner, 1, 0, argb((int)((float)fr * this.sectionRuleAlpha), 16731469));
         ty += this.sectionHeaderH;
         int room = Math.max(0, (limitY - ty) / lineH);
         int shown = Math.min(lines.size(), room);
         boolean clipped = shown < lines.size();

         for(int i = 0; i < shown; ++i) {
            String line = (String)lines.get(i);
            if (clipped && i == shown - 1) {
               line = this.ellipsis(line + "…", inner);
            }

            g.text(this.font, line, tx, ty, argb(fr, TEXT_MAIN));
            ty += lineH;
         }

         return ty + 8;
      }
   }

void drawEmptyState(GuiGraphicsExtractor g, float ea) {
      long ms = System.currentTimeMillis();
      int a = (int)(ea * 255.0F);
      int cx = (this.listLeft() + this.listRight()) / 2;
      float cy = (float)(this.listTop() + 34) + (float)Math.sin((double)ms / (double)1600.0F) * 2.5F;
      float breath = 0.5F + 0.5F * (float)Math.sin((double)ms / (double)1900.0F);
      SmoothShapes.circle(g, (double)cx, (double)cy, (double)18.0F, argb((int)(ea * (5.0F + 6.0F * breath)), 16731469));
      SmoothShapes.circle(g, (double)cx, (double)cy, (double)13.0F, argb((int)(ea * 28.0F), 16731469));
      SmoothShapes.ring(g, (double)cx, (double)cy, (double)13.0F + (double)(breath * 1.5F), 1.3, argb((int)(ea * (70.0F + 46.0F * breath)), 16731469));
      SmoothShapes.circle(g, (double)cx, (double)cy, (double)4.0F, argb((int)(ea * (20.0F + 18.0F * breath)), 16756912));
      this.drawEmptyIcon(g, cx, cy, ea);
      List<String> lines = this.wrap(this.emptyMessage(), this.listRight() - this.listLeft() - 24);
      int ey = (int)(cy + 26.0F);

      for(int i = 0; i < lines.size(); ++i) {
         float la = (float)Math.max((double)0.0F, Math.min((double)1.0F, (double)((float)(ms - this.emptyStateEnterMs() - 60L - (long)i * 90L) / 300.0F)));
         int alpha = (int)((float)a * la);
         int lw = GuiTextCache.width(this.font, (String)lines.get(i));
         g.text(this.font, (String)lines.get(i), cx - lw / 2, ey, argb(alpha, this.emptyTextColor));
         ey += 12;
      }

   }

ItemStack buildIconForMob(String mobId) {
      try {
         Identifier id = Identifier.parse(mobId);
         Registry<EntityType<?>> reg = BuiltInRegistries.ENTITY_TYPE;
         Optional<Holder.Reference<EntityType<?>>> holderOpt = reg.get(id);
         if (holderOpt.isEmpty()) {
            return ItemStack.EMPTY;
         }

         EntityType<?> type = (EntityType)((Holder.Reference)holderOpt.get()).value();
         if (mobId.equals("minecraft:skeleton")) {
            return safeStack(Items.SKELETON_SKULL);
         }

         if (mobId.equals("minecraft:wither_skeleton")) {
            return safeStack(Items.WITHER_SKELETON_SKULL);
         }

         if (mobId.equals("minecraft:zombie")) {
            return safeStack(Items.ZOMBIE_HEAD);
         }

         if (mobId.equals("minecraft:creeper")) {
            return safeStack(Items.CREEPER_HEAD);
         }

         if (mobId.equals("minecraft:dragon") || mobId.equals("minecraft:ender_dragon")) {
            return safeStack(Items.DRAGON_HEAD);
         }

         if (mobId.equals("minecraft:piglin")) {
            return safeStack(Items.PIGLIN_HEAD);
         }

         ItemStack egg = this.mobEggIcon(type, mobId);
         if (egg != null && !egg.isEmpty()) {
            return egg;
         }
      } catch (Exception var7) {
      }

      return ItemStack.EMPTY;
   }
   int cleanupPanelW = 240;
   int cleanupPresetW = 36;
   float cleanupBorderAlpha = 0.7F;
   int cleanupBorderColor = 16731469;
   boolean cleanupAllArmedStyle = true;

   float tabIndSpringA = 0.29F;
   float tabIndSpringB = 0.76F;
   float tabActiveSpring = 0.32F;
   int tabBgActive = 1929669;
   int tabBorderHover = 4085104;
   int tabTextA = 15588317;
   int tabTextB = 16777215;
   int tabTextActive = 16777215;
   float tabLiftScale = 0.45F;

   int headerBadgeBg = 0x2B121D;
   int headerBadgeBorder = 0x5A2432;
   float headerBadgeTextAlpha = 0.96F;
   int headerBadgeTextColor = 16777215;

   void initScreenFields() {
   }

   void onOpenTimeFirst() {
   }

   void onViewClockInit() {
   }

   void onSearchFilterChanged() {
   }

   void cleanupPanelShadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int alpha) {
   }

   abstract Comparator<MessageHistoryManager.WorldIndex> worldSortKey();

   abstract String tipFilterHay(String tipName, String title, String text, String mob, String mobId);

   abstract String studyFilterHay(String name, String body, String mob, String mobId);

   void stampRowArchive(Row r, String archiveId) {
   }

   abstract int searchBoxInitX();

   abstract int searchBoxInitW();

   abstract String normalizeSearchText(String s);

   abstract void registerSearchBox();

   abstract boolean drawTabsRow();

   abstract int tabIcon(int t);

   abstract int headerBadgeWidth(int textW);

   abstract int headerBadgeGap(int favButtonW);

   abstract int headerBadgeTextX(int badgeX, int badgeW, int textW);

   abstract int tabY();

   abstract int tabX(int slot);

   abstract int tabW();

List<Row> buildRows() {
      List<Row> rows = new ArrayList();
      if (this.showWorlds) {
         List<MessageHistoryManager.WorldIndex> worlds = MessageHistoryManager.get().worldsSnapshot();
         Comparator<MessageHistoryManager.WorldIndex> nameOrder = Comparator.comparing(
                 (MessageHistoryManager.WorldIndex w) -> w.worldName == null ? "" : w.worldName,
                 String.CASE_INSENSITIVE_ORDER);
         Comparator<MessageHistoryManager.WorldIndex> worldOrder = this.worldSortKey();
         worlds.sort(this.sortAscending
                 ? worldOrder.thenComparing(nameOrder)
                 : worldOrder.reversed().thenComparing(nameOrder));

         for(MessageHistoryManager.WorldIndex wi : worlds) {
            String name = wi.worldName != null && !wi.worldName.isBlank() && !wi.worldName.equals(wi.archiveId) ? wi.worldName : stripIdPrefix(wi.archiveId);
            if (!wi.localSave && wi.archiveId.equals("sp_run")) {
               name = Component.translatable("gui.smartanimals.history.legacy_archive").getString();
            }

            String mode = this.worldModeLabel(wi);
            String searchable = (name + " " + mode).toLowerCase(Locale.ROOT);
            if (this.filter.isEmpty() || searchable.contains(this.filter)) {
               Row r = new Row();
               r.kind = RowKind.WORLD;
               r.id = wi.archiveId;
               r.title = name;
               String var10001 = tr("gui.smartanimals.history.row_entries", wi.uniqueCount);
               r.sub = var10001 + " · " + mode;
               r.icon = worldIcon(wi);
               rows.add(r);
            }
         }
      } else if (this.showTips) {
         String id = this.selectedArchiveId != null ? this.selectedArchiveId : MessageHistoryManager.get().currentArchiveId();
         List<ChatTip> tips = new ArrayList(MessageHistoryManager.get().tipsFor(id));
         Comparator<ChatTip> tipOrder = Comparator.comparingLong(ChatTip::timestamp);
         tips.sort(this.sortAscending ? tipOrder : tipOrder.reversed());

         for(ChatTip tip : tips) {
            String text = this.cleanDesc(tip.description());
            String tipName = tipName(tip.description());
            String title = this.tipTitle(tipName);
            String mob = tip.mobId().isEmpty() ? "" : this.mobName(tip.mobId());
            String hay = this.tipFilterHay(tipName, title, text, mob, tip.mobId());
            if (this.filter.isEmpty() || hay.contains(this.filter)) {
               Row r = new Row();
               r.kind = RowKind.TIP;
               r.title = text;
               r.sub = this.shortWhen(tip.timestamp());
               r.desc = tip.description();
               r.tip = tipName;
               r.mobId = tip.mobId();
               r.ts = tip.timestamp();
               this.stampRowArchive(r, id);
               r.icon = safeStack(Items.PAPER);
               rows.add(r);
            }
         }
      } else if (this.showStudy) {
         String id = this.selectedArchiveId != null ? this.selectedArchiveId : MessageHistoryManager.get().currentArchiveId();
         List<Discovery> found = new ArrayList(MessageHistoryManager.get().discoveriesFor(id));
         Comparator<Discovery> discoveryOrder = Comparator.comparingLong(Discovery::timestamp);
         found.sort(this.sortAscending ? discoveryOrder : discoveryOrder.reversed());

         for(Discovery d : found) {
            Mechanic m = Mechanic.byId(d.mechanicId());
            String name = m != null ? Component.translatable(m.titleKey()).getString() : d.mechanicId();
            String body = tr("gui.smartanimals.history.study_cause_" + d.cause());
            String mob = d.mobId().isEmpty() ? "" : this.mobName(d.mobId());
            String hay = this.studyFilterHay(name, body, mob, d.mobId());
            if (this.filter.isEmpty() || hay.contains(this.filter)) {
               Row r = new Row();
               r.kind = RowKind.STUDY;
               r.tip = d.mechanicId();
               r.title = body;
               r.sub = this.shortWhen(d.timestamp());
               r.desc = body;
               r.mobId = d.mobId();
               r.ts = d.timestamp();
               this.stampRowArchive(r, id);
               r.cause = d.cause();
               r.studyHue = m != null ? m.accent() : 16731469;
               r.studyTitle = name;
               rows.add(r);
            }
         }
      } else {

         List<MessageHistoryEntry> entries = this.selectedArchiveId != null ? this.selectedEntries : MessageHistoryManager.get().entriesFor(MessageHistoryManager.get().currentArchiveId());
         String archiveId = this.selectedArchiveId != null ? this.selectedArchiveId : MessageHistoryManager.get().currentArchiveId();
         int entryCount = entries.size();
         long[] orderKeys = this.entryOrder(entries);

         int[] sel = new int[entryCount];
         int selCount = 0;
         boolean filterActive = !this.filter.isEmpty();

         String sourceMobLabel = tr("gui.smartanimals.history.source_mob");
         String sourceSystemLabel = tr("gui.smartanimals.history.source_system");

         long hayEpochNow = GuiCacheCore.get().epoch();
         if (this.hayEpoch != hayEpochNow || this.hayRefs == null
                 || this.hayRefs.length != entryCount) {
            this.hayEpoch = hayEpochNow;
            this.hayRefs = new MessageHistoryEntry[entryCount];
            this.hayValues = new String[entryCount];
         }

         for(int oi = 0; oi < entryCount; ++oi) {
            int i = (int)(orderKeys[oi] & ENTRY_INDEX_MASK);
            MessageHistoryEntry e = (MessageHistoryEntry)entries.get(i);
            if ((this.sourceFilter != 1 || e.source() == 1) && (this.sourceFilter != 2 || e.source() == 2)) {
               if (!filterActive) {
                  sel[selCount++] = i;
                  continue;
               }
               String hay;
               if (this.hayRefs[i] == e) {
                  hay = this.hayValues[i];
               } else {
                  String text = this.cleanDesc(e.description());
                  String sourceText = switch (e.source()) {
                     case 1 -> sourceMobLabel;
                     case 2 -> sourceSystemLabel;
                     default -> "";
                  };
                  hay = (e.mobId() + " " + text + " " + sourceText).toLowerCase(Locale.ROOT);
                  this.hayRefs[i] = e;
                  this.hayValues[i] = hay;
               }
               if (hay.contains(this.filter)) {
                  sel[selCount++] = i;
               }
            }
         }

         int[] trimmed = new int[selCount];
         System.arraycopy(sel, 0, trimmed, 0, selCount);
         return new LazyEntryRows(entries, trimmed, archiveId);
      }

      return rows;
   }

void drawCleanupPanel(GuiGraphicsExtractor g, int mouseX, int mouseY, long ms) {
      this.cleanupBtnBounds.clear();
      this.cleanupPanelValid = false;
      int pw = this.cleanupPanelW;
      int ph = 62;
      int px1 = this.listRight() - 8;
      int px0 = px1 - pw;
      int py1 = this.listBottom() + 4;
      int py0 = py1 - ph;
      float a = easeOutExpo(clamp01((float)(ms - this.openTime - 240L) / 420.0F));
      int alpha = (int)(a * 255.0F);
      if (alpha <= 8) {
         return;
      }
      this.cleanupPanelShadow(g, px0, py0, pw, ph, alpha);
      fillRounded(g, px0, py0, pw, ph, 6, argb(alpha, 2631720));
      this.drawBorder(g, px0, py0, pw, ph, argb((int)(alpha * this.cleanupBorderAlpha), this.cleanupBorderColor));
      g.text(this.font, tr("gui.smartanimals.history.cleanup"), px0 + 8, py0 + 5,
              argb(alpha, 13226980));

      int[] presets = {50, 100, 250, 500};
      int bw = this.cleanupPresetW;
      int gap = 4;
      int bx = px0 + 8;
      int by = py0 + 18;
      for (int i = 0; i < presets.length; i++) {
         String label = String.valueOf(presets[i]);
         boolean hov = contains(mouseX, mouseY, bx, by, bw, 14);
         this.drawPill(g, bx, by, bw, 14, label, false, false, hov ? 1.0F : 0.0F, alpha, ms, 0L);
         this.cleanupBtnBounds.add(new int[]{bx, by, bx + bw, by + 14, i});
         bx += bw + gap;
      }
      boolean armAll = armed(this.armCleanupAllMs, ms);
      String allLabel = tr(armAll
              ? "gui.smartanimals.history.cleanup_all_confirm"
              : "gui.smartanimals.history.cleanup_all");
      int allW = GuiTextCache.width(this.font, allLabel) + 12;
      allW = Math.min(allW, px1 - 8 - bx);
      boolean hovAll = contains(mouseX, mouseY, bx, by, allW, 14);
      this.drawPill(g, bx, by, allW, 14, this.ellipsis(allLabel, allW - 8), false, armAll && this.cleanupAllArmedStyle,
              hovAll ? 1.0F : 0.0F, alpha, ms, armAll ? this.armCleanupAllMs : this.armClearMs);
      this.cleanupBtnBounds.add(new int[]{bx, by, bx + allW, by + 14, 4});

      com.smartanimals.client.SmartAnimalsClientConfig cfg =
              com.smartanimals.client.SmartAnimalsClientConfig.getInstance();
      int ay = py0 + 38;
      int sw = 52;
      bx = px0 + 8;
      String autoLabel = tr(cfg.isHistoryCleanupEnabled()
              ? "gui.smartanimals.history.cleanup_auto_on"
              : "gui.smartanimals.history.cleanup_auto_off");
      autoLabel = this.ellipsis(autoLabel, sw - 8);
      boolean hovA = contains(mouseX, mouseY, bx, ay, sw, 14);
      this.drawPill(g, bx, ay, sw, 14, autoLabel, false, false, hovA ? 1.0F : 0.0F, alpha, ms, 0L);
      this.cleanupBtnBounds.add(new int[]{bx, ay, bx + sw, ay + 14, 5});
      bx += sw + gap;
      String everyLabel = tr("gui.smartanimals.history.cleanup_every",
              cfg.getHistoryCleanupIntervalHours());
      everyLabel = this.ellipsis(everyLabel, sw + 14);
      int ew = GuiTextCache.width(this.font, everyLabel) + 12;
      boolean hovE = contains(mouseX, mouseY, bx, ay, ew, 14);
      this.drawPill(g, bx, ay, ew, 14, everyLabel, false, false, hovE ? 1.0F : 0.0F, alpha, ms, 0L);
      this.cleanupBtnBounds.add(new int[]{bx, ay, bx + ew, ay + 14, 6});
      bx += ew + gap;
      String delLabel = tr("gui.smartanimals.history.cleanup_del", cfg.getHistoryCleanupCount());
      delLabel = this.ellipsis(delLabel, pw - 16 - (bx - (px0 + 8)));
      int dw = GuiTextCache.width(this.font, delLabel) + 12;
      boolean hovD = contains(mouseX, mouseY, bx, ay, dw, 14);
      this.drawPill(g, bx, ay, dw, 14, delLabel, false, false, hovD ? 1.0F : 0.0F, alpha, ms, 0L);
      this.cleanupBtnBounds.add(new int[]{bx, ay, bx + dw, ay + 14, 7});

      if (this.cleanupFlashMs != 0L) {
         float fl = clamp01((float)(ms - this.cleanupFlashMs) / 2400.0F);
         if (fl >= 1.0F) {
            this.cleanupFlashMs = 0L;
         } else {
            int fa = (int)((1.0F - fl) * alpha);
            g.text(this.font, tr("gui.smartanimals.history.cleanup_removed", this.cleanupFlashCount),
                    px0 + 8, py0 + ph - 12, argb(fa, 14705756));
         }
      }
      this.cpX0p = px0;
      this.cpY0p = py0;
      this.cpX1p = px1;
      this.cpY1p = py1;
      this.cleanupPanelValid = true;
   }

void drawTabs(GuiGraphicsExtractor g, int mouseX, int mouseY, int headA) {
      if (!this.drawTabsRow()) {
         return;
      }
      long ms = System.currentTimeMillis();
      int active = this.activeTab();
      int th = 20;
      int ty0 = this.tabY();
      int iconSize = 12;
      int gap = 5;
      float targetX = (float)this.tabX(this.slotForLogical(active));
      if (this.tabInd.value < 0.0F) {
         this.tabInd.set(targetX);
      }
      this.tabInd.update(targetX, this.tabIndSpringA, this.tabIndSpringB, this.frameDt);
      int ix = (int)Math.floor((double)this.tabInd.value);
      float ixSub = this.tabInd.value - (float)ix;
      g.pose().pushMatrix();
      g.pose().translate(ixSub, 0.0F);
      SmoothShapes.roundedRect(g, ix - 2, ty0 - 2, this.tabW() + 4, th + 4, 8, argb((int)((float)headA * 0.1F), 0xFF4D4D));
      g.pose().popMatrix();

      for(int slot = 0; slot < this.visibleTabCount(); ++slot) {
         int t = this.logicalForSlot(slot);
         int tx0 = this.tabX(slot);
         int tw = this.tabW();
         boolean isActive = active == t;
         boolean hv = !this.detailOpen && contains(mouseX, mouseY, tx0, ty0, tw, th);
         this.tabHover[t] = spring(this.tabHover[t], hv ? 1.0F : 0.0F, 0.35F, this.frameDt);
         float h = this.tabHover[t];
         this.tabActive[t] = spring(this.tabActive[t], isActive ? 1.0F : 0.0F, this.tabActiveSpring, this.frameDt);
         float act = this.tabActive[t];
         float tabEnter = easeOutExpo(clamp01((float)(ms - this.openTime - 70L - (long)t * 42L) / 360.0F));
         int alpha = (int)((float)headA * (0.35F + 0.65F * tabEnter));
         float lift = Math.max(h, act);
         float tyF = (float)ty0 - lift * this.tabLiftScale + (1.0F - tabEnter) * 5.0F;
         int ty = (int)Math.floor((double)tyF);
         float tySub = tyF - (float)ty;
         g.pose().pushMatrix();
         g.pose().translate(0.0F, tySub);
         if (lift > 0.02F) {
            softShadow(g, tx0, ty, tw, th, 6, (int)((float)alpha * (0.1F + 0.22F * lift)));
         }

         int bg = mix(mix(0x1D0D16, 0x2A1018, h), this.tabBgActive, act);
         fillRounded(g, tx0, ty, tw, th, 6, argb((int)((float)alpha * 0.64F), bg));
         int border = mix(mix(0x5A2432, this.tabBorderHover, h), 0xFF4D4D, act);
         this.drawBorder(g, tx0, ty, tw, th, argb((int)((float)alpha * (0.62F + 0.3F * act)), border));
         String label = this.ellipsis(GuiTextCache.localized(TAB_KEYS[t]), Math.max(8, tw - 8 - iconSize - gap));
         int groupW = iconSize + gap + GuiTextCache.width(this.font, label);
         int gx = tx0 + (tw - groupW) / 2;
         int col = mix(mix(this.tabTextA, this.tabTextB, h), this.tabTextActive, act);
         GuiIcons.draw(g, this.tabIcon(t), gx, ty + (th - iconSize) / 2, argb(alpha, col));
         Font var10001 = this.font;
         int var10003 = gx + iconSize + gap;
         Objects.requireNonNull(this.font);
         g.text(var10001, label, var10003, ty + (th - 9) / 2, argb(alpha, col));
         g.pose().popMatrix();
         this.tabBounds[t][0] = tx0;
         this.tabBounds[t][1] = ty0;
         this.tabBounds[t][2] = tx0 + tw;
         this.tabBounds[t][3] = ty0 + th;
      }

   }

protected void init() {
      super.init();
      this.initScreenFields();
      if (this.hardcoreMode() && (this.showTips || this.showStudy)) {
         this.showTips = false;
         this.showStudy = false;
         this.showWorlds = !this.inWorld();
         if (!this.showWorlds && this.selectedArchiveId == null) {
            this.selectedArchiveId = this.preferredArchiveId();
         }
      }

      if (this.openTime == 0L) {
         this.openTime = System.currentTimeMillis();
         this.onOpenTimeFirst();
      }

      this.onViewClockInit();
      this.scrollPos = 0.0F;
      this.scrollTarget = 0.0F;
      this.armDeleteMs = 0L;
      this.armClearMs = 0L;
      MessageHistoryManager.get().refreshRestoreAvailable();
      this.restoreAvailable = MessageHistoryManager.get().canRestoreCurrent();

      MessageHistoryManager.get().loadAllWorlds();
      PiglinFavoritesClient.request();
      PiglinDiscoveredClient.request();
      this.searchBox = new EditBox(this.font, this.searchBoxInitX(),
              this.searchY() + 3, this.searchBoxInitW(), 12,
              Component.translatable("gui.smartanimals.history.search"));
      this.searchBox.setBordered(false);
      this.searchBox.setHint(Component.translatable("gui.smartanimals.history.search"));
      this.searchBox.setTextColor(argb(255, 16643059));
      this.searchBox.setValue(this.filter);
      this.searchBox.setResponder((s) -> {
         this.filter = this.normalizeSearchText(s);
         this.scrollTarget = 0.0F;
         this.onSearchFilterChanged();
      });
      this.registerSearchBox();
   }

int drawHeaderControls(GuiGraphicsExtractor g, int mouseX, int mouseY, int count, int headA, int hy, int favButtonW) {
      int cs = 16;
      this.closeX1 = this.listRight();
      this.closeX0 = this.listRight() - cs;
      this.closeY0 = hy;
      this.closeY1 = hy + cs;
      boolean cHover = !this.detailOpen && contains(mouseX, mouseY, this.closeX0, this.closeY0, cs, cs);
      this.closeHover = spring(this.closeHover, cHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
      float ch = this.closeHover;
      if (ch > 0.02F) {
         softShadow(g, this.closeX0, this.closeY0, cs, cs, 6, (int)((float)headA * (0.1F + 0.26F * ch)));
      }

      fillRounded(g, this.closeX0, this.closeY0, cs, cs, 6, argb(headA, mix(2822685, 5906978, ch)));
      this.drawBorder(g, this.closeX0, this.closeY0, cs, cs, argb(headA, mix(5907506, -16751258, ch)));
      GuiIcons.drawCentered(g, 5, this.closeX0, this.closeY0, cs, cs, argb(headA, mix(11570838, 16767439, ch)));
      if (cHover) {
         g.setTooltipForNextFrame(TIP_CLOSE, mouseX, mouseY);
      }

      this.gearX1 = this.closeX0 - 4;
      this.gearX0 = this.gearX1 - cs;
      this.gearY0 = hy;
      this.gearY1 = hy + cs;
      boolean gHover = !this.detailOpen && contains(mouseX, mouseY, this.gearX0, this.gearY0, cs, cs);
      this.gearHover = spring(this.gearHover, gHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
      float gh = this.gearHover;
      if (gh > 0.02F) {
         softShadow(g, this.gearX0, this.gearY0, cs, cs, 6, (int)((float)headA * (0.1F + 0.24F * gh)));
      }

      fillRounded(g, this.gearX0, this.gearY0, cs, cs, 6, argb(headA, mix(2822685, 4069414, gh)));
      this.drawBorder(g, this.gearX0, this.gearY0, cs, cs, argb(headA, mix(5907506, 16731469, gh)));
      GuiIcons.drawCentered(g, 3, this.gearX0, this.gearY0, cs, cs, argb(headA, mix(11570838, 16756912, gh)));
      if (gHover) {
         g.setTooltipForNextFrame(TIP_SETTINGS, mouseX, mouseY);
      }

      this.verX1 = this.gearX0 - 4;
      this.verX0 = this.verX1 - cs;
      this.verY0 = hy;
      this.verY1 = hy + cs;
      boolean vHover = !this.detailOpen && contains(mouseX, mouseY, this.verX0, this.verY0, cs, cs);
      this.verHover = spring(this.verHover, vHover ? 1.0F : 0.0F, 0.35F, this.frameDt);
      float vh = this.verHover;
      if (vh > 0.02F) {
         softShadow(g, this.verX0, this.verY0, cs, cs, 6, (int)((float)headA * (0.1F + 0.24F * vh)));
      }

      fillRounded(g, this.verX0, this.verY0, cs, cs, 6, argb(headA, mix(2822685, 4069414, vh)));
      this.drawBorder(g, this.verX0, this.verY0, cs, cs, argb(headA, mix(5907506, 16731469, vh)));
      GuiIcons.drawCentered(g, 7, this.verX0, this.verY0, cs, cs, argb(headA, mix(11570838, 16756912, vh)));
      if (vHover) {
         g.setTooltipForNextFrame(TIP_GUI_VERSION, mouseX, mouseY);
      }

      long countEpoch = GuiCacheCore.get().epoch();
      if (this.cachedCountValue != count || this.cachedCountWorlds != this.showWorlds || this.countTextEpoch != countEpoch) {
         this.cachedCountWorlds = this.showWorlds;
         this.cachedCountValue = count;
         this.countTextEpoch = countEpoch;
         this.countText = Component.translatable(this.showWorlds ? "gui.smartanimals.history.count_worlds" : "gui.smartanimals.history.count_shown", new Object[]{count}).getString();
      }

      String countText = this.countText;
      int textW = GuiTextCache.width(this.font, countText);
      int badgeW = this.headerBadgeWidth(textW);
      int badgeX = this.verX0 - this.headerBadgeGap(favButtonW) - badgeW;
      fillRounded(g, badgeX, hy, badgeW, cs, 6, argb(headA, this.headerBadgeBg));
      this.drawBorder(g, badgeX, hy, badgeW, cs, argb(headA, this.headerBadgeBorder));
      Font var10001 = this.font;
      int var10003 = this.headerBadgeTextX(badgeX, badgeW, textW);
      Objects.requireNonNull(this.font);
      g.text(var10001, countText, var10003, hy + (cs - 9) / 2,
              argb((int)((float)headA * this.headerBadgeTextAlpha), this.headerBadgeTextColor), false);
      return badgeX;
   }
   abstract int pressedKeyCode(KeyEvent event);

   abstract boolean escapeKey(KeyEvent event, int key);

   abstract boolean escapeDismissOverlay();

   abstract boolean searchInputFocused();

   abstract boolean overlaySwallowsKeys();

   abstract boolean tabHotkeysAllowed();

   abstract boolean scrollHotkeysAllowed();

   abstract Comparator<MessageHistoryManager.WorldIndex> recentWorldOrder();

   abstract boolean filtersShareSearchRow();

public boolean keyPressed(KeyEvent event) {
      int key = this.pressedKeyCode(event);
      if (this.escapeKey(event, key)) {
         if (this.piglinFavoritesOpen) {
            this.piglinFavoritesOpen = false;
            this.playClickSound();
            return true;
         }

         if (this.detailOpen) {
            this.closeDetail();
            this.playClickSound();
            return true;
         }

         if (this.escapeDismissOverlay()) {
            return true;
         }

         if (this.backVisible) {
            this.backToWorlds();
            this.playClickSound();
            return true;
         }
      }

      if (this.piglinFavoritesOpen && !this.searchInputFocused()) {
         if (key == 264) {
            this.pfScroll = Math.min(this.pfScroll + 1, this.pfMaxScroll);
            return true;
         }

         if (key == 265) {
            this.pfScroll = Math.max(this.pfScroll - 1, 0);
            return true;
         }
      }

      if (this.overlaySwallowsKeys()) {
         return true;
      }

      if (!this.detailOpen && !this.searchInputFocused() && this.tabHotkeysAllowed() && key >= 49 && key <= 52) {
         int t = key - 49;
         if ((t != 0 || this.worldsTabVisible())
                 && (!this.hardcoreMode() || t != 2 && t != 3)) {
            if (t != this.activeTab()) {
               this.playClickSound();
               this.applyTab(t);
            }
            return true;
         }
      }

      if (!this.detailOpen && !this.searchInputFocused() && this.scrollHotkeysAllowed()) {
         int page = Math.max(this.rowPitch(), this.listBottom() - this.listTop());
         if (key == 264) {
            this.scrollTarget = clamp(this.scrollTarget + (float)this.rowPitch(), 0.0F, (float)this.maxScroll);
            return true;
         }

         if (key == 265) {
            this.scrollTarget = clamp(this.scrollTarget - (float)this.rowPitch(), 0.0F, (float)this.maxScroll);
            return true;
         }

         if (key == 267) {
            this.scrollTarget = clamp(this.scrollTarget + (float)page, 0.0F, (float)this.maxScroll);
            return true;
         }

         if (key == 266) {
            this.scrollTarget = clamp(this.scrollTarget - (float)page, 0.0F, (float)this.maxScroll);
            return true;
         }

         if (key == 268) {
            this.scrollTarget = 0.0F;
            return true;
         }

         if (key == 269) {
            this.scrollTarget = (float)this.maxScroll;
            return true;
         }
      }

      return super.keyPressed(event);
   }

   String mostRecentArchiveId() {
      return MessageHistoryManager.get().worldsSnapshot().stream()
              .max(this.recentWorldOrder())
              .map(world -> world.archiveId)
              .orElse(null);
   }

   int listTop() {
      int filterRow = this.showFilterRow() && !this.filtersShareSearchRow() ? 20 : 0;
      return this.searchY() + 18 + 5 + filterRow;
   }
}
