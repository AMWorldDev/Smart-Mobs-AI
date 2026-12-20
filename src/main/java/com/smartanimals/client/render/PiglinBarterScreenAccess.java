package com.smartanimals.client.render;

import net.minecraft.world.inventory.Slot;

public interface PiglinBarterScreenAccess {
    boolean shouldHideRewardSlot(Slot slot);

    float rewardRollRotation();

    int slotHighlightSize(Slot slot);

    int slotHighlightInset(Slot slot);

    int slotHighlightRadius(Slot slot);

    boolean isInsideRoundedSlot(Slot slot, double mouseX, double mouseY);
}
