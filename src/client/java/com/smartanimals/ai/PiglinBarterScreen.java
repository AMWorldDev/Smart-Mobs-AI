package com.smartanimals.ai;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@Environment(EnvType.CLIENT)
public class PiglinBarterScreen extends PiglinBarterScreenBase {

   public PiglinBarterScreen(PiglinBarterMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 220, 253);
   }
}
