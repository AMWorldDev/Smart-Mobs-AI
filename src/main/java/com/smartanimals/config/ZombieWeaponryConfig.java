package com.smartanimals.config;

import net.minecraft.world.Difficulty;

public final class ZombieWeaponryConfig {

    private ZombieWeaponryConfig() {
    }

    public static final float SWORD_CHANCE = 0.0275F;

    public static final float SWORD_AND_SHIELD_CHANCE = 0.0025F;

    public static final float SHIELD_ONLY_CHANCE = 0.0075F;

    public static final float AXE_CHANCE_EASY   = 0.0075F;
    public static final float AXE_CHANCE_NORMAL = 0.0225F;
    public static final float AXE_CHANCE_HARD   = 0.0475F;

    public static final float MACE_CHANCE_EASY   = 0.0F;
    public static final float MACE_CHANCE_NORMAL = 0.0075F;
    public static final float MACE_CHANCE_HARD   = 0.0075F;

    public static final float TOTAL_WEAPONIZED_THRESHOLD
            = SWORD_CHANCE
            + SWORD_AND_SHIELD_CHANCE
            + SHIELD_ONLY_CHANCE
            + Math.max(AXE_CHANCE_EASY, Math.max(AXE_CHANCE_NORMAL, AXE_CHANCE_HARD))
            + Math.max(MACE_CHANCE_EASY, Math.max(MACE_CHANCE_NORMAL, MACE_CHANCE_HARD));

    public static final float SHIELD_BLOCK_CHANCE = 0.20F;

    public static final int SHIELD_BLOCK_COOLDOWN_TICKS = 40;

    public static final int SWORD_ATTACK_COOLDOWN_TICKS = 20;

    public static final int AXE_ATTACK_COOLDOWN_TICKS = 10;

    public static final float AXE_JUMP_ANIMATION_CHANCE = 0.5F;

    public static final float AXE_JUMP_ANIMATION_OVERHEAD_CHANCE = 0.5F;

    public static final float SWORD_SWEEP_ANIMATION_CHANCE = 0.4F;

    public static final double MACE_SEARCH_RANGE = 10.0D;

    public static final int MACE_SPECIAL_TIMER_TICKS = 40;

    public static final double MACE_DAMAGE_MULTIPLIER = 1.0D;

    public static final double MACE_FALL_DAMAGE_BONUS_PER_BLOCK = 2.0D;

    public static final double MACE_MAX_FALL_BLOCKS = 3.0D;

    public static final int MACE_ATTACK_COOLDOWN_TICKS = 0;

    public static float getAxeChance(Difficulty difficulty) {
        if (difficulty == Difficulty.EASY) {
            return AXE_CHANCE_EASY;
        }
        if (difficulty == Difficulty.NORMAL) {
            return AXE_CHANCE_NORMAL;
        }
        if (difficulty == Difficulty.HARD) {
            return AXE_CHANCE_HARD;
        }
        return 0.0F;
    }

    public static float getMaceChance(Difficulty difficulty) {
        if (difficulty == Difficulty.EASY) {
            return MACE_CHANCE_EASY;
        }
        if (difficulty == Difficulty.NORMAL) {
            return MACE_CHANCE_NORMAL;
        }
        if (difficulty == Difficulty.HARD) {
            return MACE_CHANCE_HARD;
        }
        return 0.0F;
    }
}
