package com.smartanimals.ai;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class PiglinBarterSlots {

    static volatile boolean hideTradeSlots;

    static volatile boolean sellSlotsActive;

    static volatile Item sellInputFilter;

    private PiglinBarterSlots() {
    }

    static Slot goldInput(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.GOLD_INGOT);
            }
        };
    }

    static Slot result(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        };
    }

    static Slot sellInput(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return sellInputFilter == null || stack.is(sellInputFilter);
            }
        };
    }

    static Slot sellOutput(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return true;
            }
        };
    }

    static Slot inventory(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y);
    }

    static Slot hotbar(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y);
    }
}
