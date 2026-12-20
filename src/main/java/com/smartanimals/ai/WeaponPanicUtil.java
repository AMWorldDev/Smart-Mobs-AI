package com.smartanimals.ai;

import com.smartanimals.item.ModItems;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class WeaponPanicUtil {

    private WeaponPanicUtil() {
    }

    public static boolean isWeapon(
            ItemStack item) {

        return item.getItem() != ModItems.SILENT_BLADE
                && (item.is(ItemTags.SWORDS)
                    || item.is(ItemTags.AXES)
                    || item.is(ItemTags.SPEARS));
    }

    public static boolean isHoldingWeapon(
            Player player) {

        boolean mainHand = isWeapon(
                player.getMainHandItem()
        );
        boolean offhand = isWeapon(
                player.getOffhandItem()
        );

        boolean result = mainHand || offhand;

        return result;
    }

    public static ItemStack getThreatItem(Player player) {
        if (player.isCreative()) {
            return ItemStack.EMPTY;
        }

        ItemStack mainHand = player.getMainHandItem();
        if (isWeapon(mainHand)) {
            return mainHand;
        }

        ItemStack offhand = player.getOffhandItem();
        return isWeapon(offhand) ? offhand : ItemStack.EMPTY;
    }

}
