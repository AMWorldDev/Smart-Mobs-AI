package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.animal.sheep.Sheep;

public final class SheepScareState {

    public static final int ANIM_TICKS = 7;

    private static final int IDLE = -1;

    private static final EntityDataAccessor<Integer> START =
            SynchedEntityData.defineId(Sheep.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COOLDOWN_UNTIL =
            SynchedEntityData.defineId(Sheep.class, EntityDataSerializers.INT);

    private SheepScareState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(START, "sheep scare start accessor");
        java.util.Objects.requireNonNull(COOLDOWN_UNTIL, "sheep scare cooldown accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(START, IDLE);
        builder.define(COOLDOWN_UNTIL, IDLE);
    }

    public static int scareStart(Sheep sheep) {
        return sheep.getEntityData().get(START);
    }

    public static int cooldownUntil(Sheep sheep) {
        return sheep.getEntityData().get(COOLDOWN_UNTIL);
    }

    public static float scareAgeTicks(Sheep sheep, float partialTick) {
        int start = scareStart(sheep);
        if (start < 0) {
            return -1.0F;
        }
        float ageTicks = (float) (sheep.level().getGameTime() - start) + partialTick;
        return ageTicks < ANIM_TICKS ? ageTicks : -1.0F;
    }

    public static boolean isActive(Sheep sheep) {
        int start = scareStart(sheep);
        return start >= 0
                && sheep.level().getGameTime() - start < ANIM_TICKS;
    }

    public static boolean cooldownReady(Sheep sheep) {
        int until = cooldownUntil(sheep);
        return until < 0 || sheep.level().getGameTime() >= until;
    }

    public static void startScare(Sheep sheep, int cooldownTicks) {
        long gameTime = sheep.level().getGameTime();
        sheep.getEntityData().set(START, (int) gameTime);
        sheep.getEntityData().set(COOLDOWN_UNTIL, (int) (gameTime + cooldownTicks));
    }

    public static void setCooldownUntil(Sheep sheep, int gameTime) {
        sheep.getEntityData().set(COOLDOWN_UNTIL, gameTime);
    }

    public static void clearScare(Sheep sheep) {
        sheep.getEntityData().set(START, IDLE);
    }
}
