package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.animal.cow.Cow;

public final class CowScareState {

    public static final int ANIM_TICKS = 7;

    private static final int IDLE = -1;

    private static final EntityDataAccessor<Integer> START =
            SynchedEntityData.defineId(Cow.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COOLDOWN_UNTIL =
            SynchedEntityData.defineId(Cow.class, EntityDataSerializers.INT);

    private CowScareState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(START, "cow scare start accessor");
        java.util.Objects.requireNonNull(COOLDOWN_UNTIL, "cow scare cooldown accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(START, IDLE);
        builder.define(COOLDOWN_UNTIL, IDLE);
    }

    public static int scareStart(Cow cow) {
        return cow.getEntityData().get(START);
    }

    public static int cooldownUntil(Cow cow) {
        return cow.getEntityData().get(COOLDOWN_UNTIL);
    }

    public static float scareAgeTicks(Cow cow, float partialTick) {
        int start = scareStart(cow);
        if (start < 0) {
            return -1.0F;
        }
        float ageTicks = (float) (cow.level().getGameTime() - start) + partialTick;
        return ageTicks < ANIM_TICKS ? ageTicks : -1.0F;
    }

    public static boolean isActive(Cow cow) {
        int start = scareStart(cow);
        return start >= 0
                && cow.level().getGameTime() - start < ANIM_TICKS;
    }

    public static boolean cooldownReady(Cow cow) {
        int until = cooldownUntil(cow);
        return until < 0 || cow.level().getGameTime() >= until;
    }

    public static void startScare(Cow cow, int cooldownTicks) {
        long gameTime = cow.level().getGameTime();
        cow.getEntityData().set(START, (int) gameTime);
        cow.getEntityData().set(COOLDOWN_UNTIL, (int) (gameTime + cooldownTicks));
    }

    public static void setCooldownUntil(Cow cow, int gameTime) {
        cow.getEntityData().set(COOLDOWN_UNTIL, gameTime);
    }

    public static void clearScare(Cow cow) {
        cow.getEntityData().set(START, IDLE);
    }
}
