package com.smartanimals.ai;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PiglinUtil {

    private PiglinUtil() {}

    public static boolean hasAnyGoldArmor(Player player) {
        return isGoldArmor(player.getItemBySlot(EquipmentSlot.HEAD))
                || isGoldArmor(player.getItemBySlot(EquipmentSlot.CHEST))
                || isGoldArmor(player.getItemBySlot(EquipmentSlot.LEGS))
                || isGoldArmor(player.getItemBySlot(EquipmentSlot.FEET));
    }

    public static boolean hasPiglinGoldProtection(Player player) {
        return hasAnyGoldArmor(player) || PiglinTrust.hasGoldSave(player);
    }

    public static boolean isGoldArmor(ItemStack stack) {
        return stack.getItem() == Items.GOLDEN_HELMET
                || stack.getItem() == Items.GOLDEN_CHESTPLATE
                || stack.getItem() == Items.GOLDEN_LEGGINGS
                || stack.getItem() == Items.GOLDEN_BOOTS;
    }
}

