package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;

public final class PiglinBarterAnimationState {
    public static final int NONE = 0;
    public static final int OPENING = 1;
    public static final int IDLE = 2;
    public static final int BUYING = 3;
    public static final int CLOSING = 4;

    private static final int PHASE_START_TICKS = 10;
    private static final int PHASE_BUY_TICKS = 80;
    private static final int PHASE_END_TICKS = 12;

    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPEN =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BOUGHT =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> GUI_PAGE =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GUI_PAGE_COUNT =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GUI_PRICE =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> GUI_REWARD =
            SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.ITEM_STACK);

    private PiglinBarterAnimationState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(PHASE, "piglin barter animation phase accessor");
        java.util.Objects.requireNonNull(AGE, "piglin barter animation age accessor");
        java.util.Objects.requireNonNull(OPEN, "piglin barter menu accessor");
        java.util.Objects.requireNonNull(BOUGHT, "piglin barter purchase accessor");
        java.util.Objects.requireNonNull(GUI_PAGE, "piglin barter page accessor");
        java.util.Objects.requireNonNull(GUI_PAGE_COUNT, "piglin barter page-count accessor");
        java.util.Objects.requireNonNull(GUI_PRICE, "piglin barter price accessor");
        java.util.Objects.requireNonNull(GUI_REWARD, "piglin barter reward accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(PHASE, NONE);
        builder.define(AGE, 0);
        builder.define(OPEN, false);
        builder.define(BOUGHT, false);
        builder.define(GUI_PAGE, 0);
        builder.define(GUI_PAGE_COUNT, 0);
        builder.define(GUI_PRICE, 0);
        builder.define(GUI_REWARD, ItemStack.EMPTY);
    }

    public static int phase(Piglin piglin) {
        return piglin.getEntityData().get(PHASE);
    }

    public static int age(Piglin piglin) {
        return piglin.getEntityData().get(AGE);
    }

    public static boolean bought(Piglin piglin) {
        return piglin.getEntityData().get(BOUGHT);
    }

    public static boolean isGuiOpen(Piglin piglin) {
        return piglin.getEntityData().get(OPEN);
    }

    public static int page(Piglin piglin) {
        return piglin.getEntityData().get(GUI_PAGE);
    }

    public static int pageCount(Piglin piglin) {
        return piglin.getEntityData().get(GUI_PAGE_COUNT);
    }

    public static int price(Piglin piglin) {
        return piglin.getEntityData().get(GUI_PRICE);
    }

    public static ItemStack reward(Piglin piglin) {
        return piglin.getEntityData().get(GUI_REWARD);
    }

    public static void updateGui(Piglin piglin, int page, int pageCount, int price, ItemStack reward) {
        piglin.getEntityData().set(GUI_PAGE, Math.max(0, page));
        piglin.getEntityData().set(GUI_PAGE_COUNT, Math.max(0, pageCount));
        piglin.getEntityData().set(GUI_PRICE, Math.max(0, price));
        piglin.getEntityData().set(GUI_REWARD, reward == null ? ItemStack.EMPTY : reward.copy());
    }

    public static void open(Piglin piglin) {
        piglin.getEntityData().set(PHASE, OPENING);
        piglin.getEntityData().set(AGE, 0);
        piglin.getEntityData().set(OPEN, true);
        piglin.getEntityData().set(BOUGHT, false);
    }

    public static void purchased(Piglin piglin) {
        if (phase(piglin) == NONE) {
            return;
        }
        piglin.getEntityData().set(BOUGHT, true);
    }

    public static void close(Piglin piglin) {
        if (phase(piglin) == NONE) {
            return;
        }
        piglin.getEntityData().set(OPEN, false);
        piglin.getEntityData().set(PHASE, bought(piglin) ? BUYING : CLOSING);
        piglin.getEntityData().set(AGE, 0);
    }

    public static void tick(Piglin piglin) {
        int phase = phase(piglin);
        int age = age(piglin) + 1;
        switch (phase) {
            case OPENING -> {
                if (age >= PHASE_START_TICKS) {
                    set(piglin, IDLE, 0);
                } else {
                    piglin.getEntityData().set(AGE, age);
                }
            }
            case IDLE -> piglin.getEntityData().set(AGE, age >= 600 ? 0 : age);
            case BUYING -> {
                if (age >= PHASE_BUY_TICKS) {
                    set(piglin, piglin.getEntityData().get(OPEN) ? IDLE : CLOSING, 0);
                } else {
                    piglin.getEntityData().set(AGE, age);
                }
            }
            case CLOSING -> {
                if (age >= PHASE_END_TICKS) {
                    set(piglin, NONE, 0);
                    piglin.getEntityData().set(BOUGHT, false);
                    updateGui(piglin, 0, 0, 0, ItemStack.EMPTY);
                } else {
                    piglin.getEntityData().set(AGE, age);
                }
            }
            default -> {
            }
        }
    }

    private static void set(Piglin piglin, int phase, int age) {
        piglin.getEntityData().set(PHASE, phase);
        piglin.getEntityData().set(AGE, age);
    }
}
