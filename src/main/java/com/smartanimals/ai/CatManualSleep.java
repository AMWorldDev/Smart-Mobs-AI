package com.smartanimals.ai;

import net.minecraft.world.entity.animal.feline.Cat;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class CatManualSleep {

    private static final Map<UUID, Long> REQUESTED = new WeakHashMap<>();

    private CatManualSleep() {
    }

    public static boolean isRequested(Cat cat) {
        return REQUESTED.containsKey(cat.getUUID());
    }

    public static boolean toggle(Cat cat) {
        if (REQUESTED.remove(cat.getUUID()) != null) {
            return false;
        }
        REQUESTED.put(cat.getUUID(), cat.level().getGameTime());
        return true;
    }

    public static void clear(Cat cat) {
        REQUESTED.remove(cat.getUUID());
    }
}
