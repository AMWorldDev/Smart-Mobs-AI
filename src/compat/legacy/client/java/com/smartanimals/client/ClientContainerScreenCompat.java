package com.smartanimals.client;

import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public abstract class ClientContainerScreenCompat<T extends AbstractContainerMenu>
        extends AbstractContainerScreen<T> {
    protected ClientContainerScreenCompat(
            T menu,
            Inventory inventory,
            Component title,
            int imageWidth,
            int imageHeight
    ) {
        super(menu, inventory, title, imageWidth, imageHeight);
    }

    protected final void extractParentState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    protected final void extractParentContents(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
    }

    protected final void extractParentBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
    }

    protected final void extractParentTooltip(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY
    ) {
        super.extractTooltip(graphics, mouseX, mouseY);
    }

    protected final void extractParentSlot(
            GuiGraphicsExtractor graphics,
            Slot slot,
            int mouseX,
            int mouseY
    ) {
        super.extractSlot(graphics, slot, mouseX, mouseY);
    }

    protected final boolean isContainerSlotHovered(Slot slot) {
        return this.hoveredSlot == slot;
    }

    protected void configureContainerSlots(Predicate<Slot> hidden, Slot hiddenSlot) {
    }

    protected boolean allowContainerSlotClick(Slot slot) {
        return true;
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ContainerInput input) {
        if (slot == null || this.allowContainerSlotClick(slot)) {
            super.slotClicked(slot, slotId, button, input);
        }
    }
}
