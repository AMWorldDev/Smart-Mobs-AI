package com.smartanimals.client;

import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
        super.extractRenderState(graphics);
    }

    protected final void extractParentContents(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.extractContents(graphics);
    }

    protected final void extractParentBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.extractBackground(graphics);
    }

    protected final void extractParentTooltip(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY
    ) {
    }

    protected final void extractParentSlot(
            GuiGraphicsExtractor graphics,
            Slot slot,
            int mouseX,
            int mouseY
    ) {
    }

    protected final boolean isContainerSlotHovered(Slot slot) {
        SlotWidget widget = this.getHoveredSlot();
        return widget != null && widget.slot() == slot;
    }

    protected void configureContainerSlots(Predicate<Slot> hidden, Slot hiddenSlot) {
        for (GuiEventListener child : this.children()) {
            if (child instanceof SlotWidget widget) {
                Slot slot = widget.slot();
                widget.setVisible(!hidden.test(slot) && slot != hiddenSlot);
            }
        }
    }

    protected boolean allowContainerSlotClick(Slot slot) {
        return true;
    }

    @Override
    protected void slotClicked(SlotWidget widget, int slotId, int button, ContainerInput input) {
        if (widget == null || this.allowContainerSlotClick(widget.slot())) {
            super.slotClicked(widget, slotId, button, input);
        }
    }
}
