package com.smartanimals.ai;

import com.smartanimals.item.ModItems;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public final class PiglinTradeItemFactory {

    private PiglinTradeItemFactory() {
    }

    public static ItemStack createReward(
            ServerLevel level,
            PiglinTradeReward reward,
            int amount
    ) {

        if (reward == null) {
            return ItemStack.EMPTY;
        }

        if (amount <= 0) {
            return ItemStack.EMPTY;
        }

        Holder<Enchantment> soulSpeed =
                level.registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.SOUL_SPEED);

        if (reward.getType()
                == PiglinTradeReward.RewardType.FIRE_RESISTANCE) {

            ItemStack stack =
                    PotionContents.createItemStack(
                            Items.POTION,
                            Potions.FIRE_RESISTANCE
                    );

            stack.setCount(amount);

            return stack;
        }

        if (reward.getType()
                == PiglinTradeReward.RewardType.SPLASH_FIRE_RESISTANCE) {

            ItemStack stack =
                    PotionContents.createItemStack(
                            Items.SPLASH_POTION,
                            Potions.FIRE_RESISTANCE
                    );

            stack.setCount(amount);

            return stack;
        }

        if (reward.getType()
                == PiglinTradeReward.RewardType.SOUL_SPEED_I) {

            return createEnchantedBook(
                    soulSpeed,
                    1,
                    amount
            );
        }

        if (reward.getType()
                == PiglinTradeReward.RewardType.SOUL_SPEED_II) {

            return createEnchantedBook(
                    soulSpeed,
                    2,
                    amount
            );
        }

        if (reward.getType()
                == PiglinTradeReward.RewardType.SOUL_SPEED_III) {

            return createEnchantedBook(
                    soulSpeed,
                    3,
                    amount
            );
        }

        int bootsSoulSpeedLevel = switch (reward.getType()) {
            case SOUL_SPEED_BOOTS_I -> 1;
            case SOUL_SPEED_BOOTS_II -> 2;
            case SOUL_SPEED_BOOTS -> 3;
            default -> 0;
        };
        if (bootsSoulSpeedLevel > 0) {
            ItemStack stack = new ItemStack(Items.GOLDEN_BOOTS, amount);
            addEnchantment(stack, soulSpeed, bootsSoulSpeedLevel);
            return stack;
        }

        if (reward.getType()
                == PiglinTradeReward.RewardType.SILENT_BLADE) {

            return new ItemStack(
                    ModItems.SILENT_BLADE,
                    amount
            );
        }

        if (reward.getItem() == null) {
            return ItemStack.EMPTY;
        }

        return new ItemStack(
                reward.getItem(),
                amount
        );
    }

    private static ItemStack createEnchantedBook(
            Holder<Enchantment> enchantment,
            int level,
            int amount
    ) {

        ItemStack stack =
                new ItemStack(
                        Items.ENCHANTED_BOOK
                );

        addEnchantment(
                stack,
                enchantment,
                level
        );

        stack.setCount(amount);

        return stack;
    }

    private static void addEnchantment(
            ItemStack stack,
            Holder<Enchantment> enchantment,
            int level
    ) {

        if (stack.isEmpty()) {
            return;
        }

        stack.enchant(
                enchantment,
                level
        );
    }
}
