package com.smartanimals.ai;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

import java.util.List;

public enum PiglinBarterRefuse {

    NONE(),

    NOT_ENOUGH_GOLD(
            "message.smartmobs.piglin_not_enough_gold"
    ),

    TRADE_UNAVAILABLE(
            "message.smartmobs.piglin_offer_unavailable"
    ),

    REWARD_CLAIMED(
            "message.smartmobs.piglin_offer_already_bought"
    ),

    SPECIAL_CONDITION(
            "message.smartmobs.piglin_refuse_special_1",
            "message.smartmobs.piglin_refuse_special_2"
    ),

    SPAM_WAIT(
            "message.smartmobs.piglin_spam_wait"
    ),

    INVENTORY_FULL(
            "message.smartmobs.piglin_inventory_full"
    ),

    CURSOR_BLOCKED(
            "message.smartmobs.piglin_cursor_blocked"
    ),

    NOTHING_TO_TAKE(
            "message.smartmobs.piglin_nothing_to_take"
    ),

    NO_GOLD(
            "message.smartmobs.piglin_no_gold"
    ),

    ARMOR_REQUIRED(
            "message.smartmobs.piglin_armor_required"
    ),

    SELL_LIMIT(
            "message.smartmobs.piglin_nothing_left"
    );

    private final List<String> keys;

    PiglinBarterRefuse(
            String... keys
    ) {

        this.keys =
                List.of(
                        keys
                );
    }

    public boolean isNone() {

        return this == NONE;
    }

    public boolean isPresent() {

        return !isNone();
    }

    public String getLangKey(
            RandomSource random
    ) {

        if (keys.isEmpty()) {

            return "";
        }

        if (keys.size() == 1) {

            return keys.get(0);
        }

        return keys.get(
                random.nextInt(
                        keys.size()
                )
        );
    }

    public String getPrimaryLangKey() {

        if (keys.isEmpty()) {

            return "";
        }

        return keys.get(0);
    }

    public Component getComponent(
            RandomSource random
    ) {

        return Component.translatable(
                getLangKey(
                        random
                )
        );
    }

    public static PiglinBarterRefuse byOrdinal(
            int ordinal
    ) {

        PiglinBarterRefuse[] values =
                values();

        if (ordinal < 0
                || ordinal >= values.length) {

            return NONE;
        }

        return values[ordinal];
    }
}

