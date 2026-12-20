package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.animal.chicken.Chicken;

public final class ChickenScareState {

    public static final int ANIM_TICKS = 5;

    private static final int IDLE = -1;

    private static final EntityDataAccessor<Integer> START =
            SynchedEntityData.defineId(Chicken.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COOLDOWN_UNTIL =
            SynchedEntityData.defineId(Chicken.class, EntityDataSerializers.INT);

    private ChickenScareState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(START, "chicken scare start accessor");
        java.util.Objects.requireNonNull(COOLDOWN_UNTIL, "chicken scare cooldown accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(START, IDLE);
        builder.define(COOLDOWN_UNTIL, IDLE);
    }

    public static int scareStart(Chicken chicken) {
        return chicken.getEntityData().get(START);
    }

    public static int cooldownUntil(Chicken chicken) {
        return chicken.getEntityData().get(COOLDOWN_UNTIL);
    }

    public static float scareAgeTicks(Chicken chicken, float partialTick) {
        int start = scareStart(chicken);
        if (start < 0) {
            return -1.0F;
        }
        float ageTicks = (float) (chicken.level().getGameTime() - start) + partialTick;
        return ageTicks < ANIM_TICKS ? ageTicks : -1.0F;
    }

    public static boolean isActive(Chicken chicken) {
        int start = scareStart(chicken);
        return start >= 0
                && chicken.level().getGameTime() - start < ANIM_TICKS;
    }

    public static boolean cooldownReady(Chicken chicken) {
        int until = cooldownUntil(chicken);
        return until < 0 || chicken.level().getGameTime() >= until;
    }

    public static void startScare(Chicken chicken, int cooldownTicks) {
        long gameTime = chicken.level().getGameTime();
        chicken.getEntityData().set(START, (int) gameTime);
        chicken.getEntityData().set(COOLDOWN_UNTIL, (int) (gameTime + cooldownTicks));
    }

    public static void setCooldownUntil(Chicken chicken, int gameTime) {
        chicken.getEntityData().set(COOLDOWN_UNTIL, gameTime);
    }

    public static void clearScare(Chicken chicken) {
        chicken.getEntityData().set(START, IDLE);
    }
}
