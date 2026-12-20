package com.smartanimals.client.gui;

import net.minecraft.network.chat.Component;

public enum BarterGuiTabs {

    OFFER(
            "smartmobs.gui.barter.tab.offer"
    ),

    CUSTOMER(
            "smartmobs.gui.barter.tab.customer"
    ),

    PIGLIN_STATUS(
            "smartmobs.gui.barter.tab.piglin_status"
    ),

    HISTORY(
            "smartmobs.gui.barter.tab.history"
    ),

    STATISTICS(
            "smartmobs.gui.barter.tab.statistics"
    ),

    REWARD_TABLE(
            "smartmobs.gui.barter.tab.reward_table"
    );

    private final String key;

    BarterGuiTabs(
            String key
    ) {

        this.key =
                key;
    }

    public String getKey() {

        return key;
    }

    public Component title() {

        return Component.translatable(key);
    }
}
