package com.smartanimals.entity;

import net.minecraft.world.entity.Mob;

public final class WinterZombieCompat {
    private WinterZombieCompat() {
    }

    public static boolean canBecomeWinterZombie(Mob mob) {
        return false;
    }

    public static boolean isWinterZombie(Mob mob) {
        return false;
    }

    public static Mob convertToWinterZombie(Mob mob) {
        return null;
    }

    public static void revertWinterZombie(Mob mob) {
    }
}
