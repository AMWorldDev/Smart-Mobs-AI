package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.animal.pig.Pig;

public final class PigScareState {

    public static final int ANIM_TICKS = 7;

    private static final int IDLE = -1;

    private static final EntityDataAccessor<Integer> START =
            SynchedEntityData.defineId(Pig.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COOLDOWN_UNTIL =
            SynchedEntityData.defineId(Pig.class, EntityDataSerializers.INT);

    private PigScareState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(START, "pig scare start accessor");
        java.util.Objects.requireNonNull(COOLDOWN_UNTIL, "pig scare cooldown accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(START, IDLE);
        builder.define(COOLDOWN_UNTIL, IDLE);
    }

    public static int scareStart(Pig pig) {
        return pig.getEntityData().get(START);
    }

    public static int cooldownUntil(Pig pig) {
        return pig.getEntityData().get(COOLDOWN_UNTIL);
    }

    public static float scareAgeTicks(Pig pig, float partialTick) {
        int start = scareStart(pig);
        if (start < 0) {
            return -1.0F;
        }
        float ageTicks = (float) (pig.level().getGameTime() - start) + partialTick;
        return ageTicks < ANIM_TICKS ? ageTicks : -1.0F;
    }

    public static boolean isActive(Pig pig) {
        int start = scareStart(pig);
        return start >= 0
                && pig.level().getGameTime() - start < ANIM_TICKS;
    }

    public static boolean cooldownReady(Pig pig) {
        int until = cooldownUntil(pig);
        return until < 0 || pig.level().getGameTime() >= until;
    }

    public static void startScare(Pig pig, int cooldownTicks) {
        long gameTime = pig.level().getGameTime();
        pig.getEntityData().set(START, (int) gameTime);
        pig.getEntityData().set(COOLDOWN_UNTIL, (int) (gameTime + cooldownTicks));
    }

    public static void setCooldownUntil(Pig pig, int gameTime) {
        pig.getEntityData().set(COOLDOWN_UNTIL, gameTime);
    }

    public static void clearScare(Pig pig) {
        pig.getEntityData().set(START, IDLE);
    }
}
