package com.smartanimals.ai;

public enum BarterRewardCategory {

    MATERIAL,

    EQUIPMENT,

    ENCHANTMENT,

    SPECIAL;

    public boolean isSpecial() {

        return this == SPECIAL;
    }
}

