package com.smartanimals.ai;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class PiglinTradeReward {

    public enum RewardType {
        NORMAL,
        FIRE_RESISTANCE,
        SPLASH_FIRE_RESISTANCE,
        SOUL_SPEED_I,
        SOUL_SPEED_II,
        SOUL_SPEED_III,
        SOUL_SPEED_BOOTS_I,
        SOUL_SPEED_BOOTS_II,
        SOUL_SPEED_BOOTS,
        SILENT_BLADE
    }

    private final Item item;
    private final RewardType type;
    private final PiglinTradeRarity rarity;
    private final double chance;
    private final int minAmount;
    private final int maxAmount;
    private final int minPrice;
    private final int maxPrice;
    private final int purchaseLimit;
    private String customId;
    private BarterRewardCategory category;
    private Boolean uniqueOverride;

    public PiglinTradeReward(
            Item item,
            double chance,
            int minAmount,
            int maxAmount,
            int minPrice,
            int maxPrice,
            int purchaseLimit
    ) {
        this(item, RewardType.NORMAL, chance, minAmount, maxAmount, minPrice, maxPrice, purchaseLimit);
    }

    public PiglinTradeReward(
            Item item,
            RewardType type,
            double chance,
            int minAmount,
            int maxAmount,
            int minPrice,
            int maxPrice,
            int purchaseLimit
    ) {
        this(item, type, defaultRarity(type), chance, minAmount, maxAmount, minPrice, maxPrice, purchaseLimit);
    }

    public PiglinTradeReward(
            Item item,
            RewardType type,
            PiglinTradeRarity rarity,
            double chance,
            int minAmount,
            int maxAmount,
            int minPrice,
            int maxPrice,
            int purchaseLimit
    ) {
        this.item = item;
        this.type = type == null ? RewardType.NORMAL : type;
        this.rarity = rarity == null ? PiglinTradeRarity.COMMON : rarity;
        this.chance = chance;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.purchaseLimit = purchaseLimit;
    }

    private static PiglinTradeRarity defaultRarity(RewardType type) {
        if (type == null) {
            return PiglinTradeRarity.COMMON;
        }
        return switch (type) {
            case FIRE_RESISTANCE, SPLASH_FIRE_RESISTANCE, SOUL_SPEED_I ->
                    PiglinTradeRarity.UNCOMMON;
            case SOUL_SPEED_II -> PiglinTradeRarity.RARE;
            case SOUL_SPEED_III, SOUL_SPEED_BOOTS_I, SOUL_SPEED_BOOTS_II, SOUL_SPEED_BOOTS ->
                    PiglinTradeRarity.VERY_RARE;
            case SILENT_BLADE -> PiglinTradeRarity.SILENT_BLADE;
            case NORMAL -> PiglinTradeRarity.COMMON;
        };
    }

    public Item getItem() {
        return item;
    }

    public RewardType getType() {
        return type;
    }

    public PiglinTradeRarity getRarity() {
        return rarity;
    }

    public double getChance() {
        return chance;
    }

    public int getMinAmount() {
        return minAmount;
    }

    public int getMaxAmount() {
        return maxAmount;
    }

    public int getMinPrice() {
        return minPrice;
    }

    public int getMaxPrice() {
        return maxPrice;
    }

    public int getPurchaseLimit() {
        return purchaseLimit;
    }

    public boolean isSpecial() {
        return type != RewardType.NORMAL;
    }

    public boolean isSilentBlade() {
        return type == RewardType.SILENT_BLADE;
    }

    public String getId() {
        return customId != null ? customId : PiglinTrading.createRewardId(this);
    }

    public BarterRewardCategory getCategory() {
        return category != null ? category : deriveCategory();
    }

    public boolean isUnique() {
        return uniqueOverride != null ? uniqueOverride : isSpecial();
    }

    private BarterRewardCategory deriveCategory() {
        if (type == RewardType.SILENT_BLADE) {
            return BarterRewardCategory.SPECIAL;
        }
        if (item == Items.ENCHANTED_BOOK) {
            return BarterRewardCategory.ENCHANTMENT;
        }
        if (item == Items.GOLDEN_BOOTS) {
            return BarterRewardCategory.EQUIPMENT;
        }
        return BarterRewardCategory.MATERIAL;
    }

    public PiglinTradeReward id(String id) {
        this.customId = id;
        return this;
    }

    public PiglinTradeReward category(BarterRewardCategory category) {
        this.category = category;
        return this;
    }

    public PiglinTradeReward unique(boolean unique) {
        this.uniqueOverride = unique;
        return this;
    }
}
