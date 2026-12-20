package com.smartanimals.ai;

import net.minecraft.network.chat.Component;

public enum PiglinBarterReaction {

    NONE(
            ""
    ),

    SUCCESS(
            "message.smartmobs.piglin_trade_success"
    ),

    REFUSE(
            "message.smartmobs.piglin_trade_refuse"
    ),

    PRICE_RAISE(
            "message.smartmobs.piglin_need_more"
    ),

    RARE_REWARD(
            "message.smartmobs.piglin_trade_rare"
    ),

    UNUSUAL(
            "message.smartmobs.piglin_trade_unusual"
    ),

    BUY_UNAVAILABLE(
            "message.smartmobs.piglin_buy_unavailable"
    ),

    WARNING(
            "message.smartmobs.piglin_warning_stop"
    ),

    ANGER(
            "message.smartmobs.piglin_anger"
    ),

    OPEN(
            "message.smartmobs.piglin_dialogue_open"
    ),

    DISCOUNT(
            "message.smartmobs.piglin_dialogue_discount"
    ),

    HIGH_TRUST(
            "message.smartmobs.piglin_dialogue_high_trust"
    ),

    VERY_RARE_REWARD(
            "message.smartmobs.piglin_dialogue_very_rare"
    ),

    SILENT_BLADE(
            "message.smartmobs.piglin_dialogue_silent_blade"
    ),

    NOTHING_LEFT(
            "message.smartmobs.piglin_nothing_left"
    ),

    TRUST_CHANGED(
            "message.smartmobs.piglin_trust_changed"
    ),

    PRICE_CHANGED(
            "message.smartmobs.piglin_price_changed"
    ),

    DISCOUNT_ACTIVATED(
            "message.smartmobs.piglin_discount_activated"
    ),

    BONUS_PAGES_OPENED(
            "message.smartmobs.piglin_bonus_pages_opened"
    ),

    GOLD_RETURNED(
            "message.smartmobs.piglin_gold_returned"
    ),

    GOLD_SAVE_GRANTED(
            "message.smartmobs.piglin_gold_save"
    );

    private final String langKey;

    PiglinBarterReaction(
            String langKey
    ) {

        this.langKey =
                langKey;
    }

    public boolean isNone() {

        return this == NONE;
    }

    public boolean isPresent() {

        return !isNone();
    }

    public String getLangKey() {

        return langKey;
    }

    public Component getComponent() {

        if (langKey.isEmpty()) {

            return Component.empty();
        }

        return Component.translatable(
                langKey
        );
    }

    public static PiglinBarterReaction byOrdinal(
            int ordinal
    ) {

        PiglinBarterReaction[] values =
                values();

        if (ordinal < 0
                || ordinal >= values.length) {

            return NONE;
        }

        return values[ordinal];
    }
}

