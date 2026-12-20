package com.smartanimals.ai;

import com.smartanimals.client.gui.BarterClientSession;
import com.smartanimals.client.ClientWidgetCompat;
import com.smartanimals.network.MechanicsClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

@Environment(EnvType.CLIENT)
public class PiglinBarterDisplayScreen extends PiglinBarterScreenBase {

   private final boolean worldMirror;

   public PiglinBarterDisplayScreen(PiglinBarterMenu menu, Inventory inventory, Component title) {
      this(menu, inventory, title, false);
   }

   public PiglinBarterDisplayScreen(PiglinBarterMenu menu, Inventory inventory, Component title, boolean worldMirror) {
      super(menu, inventory, title, 220, 253);
      this.worldMirror = worldMirror;
   }

   @Override
   protected boolean initRequestsSync() {
      return !this.worldMirror;
   }

   @Override
   protected boolean extractSlotHidden(Slot slot) {
      PiglinBarterMenu menu = (PiglinBarterMenu)this.menu;
      return this.worldMirror
              && slot != menu.getSlot(0)
              && slot != menu.getSlot(1)
              && slot != menu.getSlot(PiglinBarterMenu.RESULT_SLOT);
   }

   @Override
   protected BarterDataSnapshot barterSnapshot() {
      return this.worldMirror ? null : BarterClientSession.get().getSnapshot();
   }

   @Override
   protected boolean discountActive(BarterDataSnapshot snapshot) {
      return this.worldMirror
              ? ((PiglinBarterMenu)this.menu).isDiscountActive()
              : snapshot != null && snapshot.discountActive;
   }

   @Override
   protected int discountPercent(BarterDataSnapshot snapshot) {
      return this.worldMirror
              ? ((PiglinBarterMenu)this.menu).getDiscountPercent()
              : snapshot == null ? 0 : snapshot.discountPercent;
   }

   @Override
   protected boolean goldPickupEnabled() {
      return this.worldMirror
              ? ((PiglinBarterMenu)this.menu).displayGoldPickup()
              : MechanicsClient.goldPickup();
   }

   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      if (!this.worldMirror) {
         this.extractParentBackground(g, mouseX, mouseY, partialTick);
      }
   }

   public void extractBackground(GuiGraphicsExtractor g) {
      if (!this.worldMirror) {
         this.extractParentBackground(
                 g,
                 ClientWidgetCompat.mouseX(),
                 ClientWidgetCompat.mouseY(),
                 0.0F
         );
      }
   }
}
