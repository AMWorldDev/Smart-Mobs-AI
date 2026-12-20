package com.smartanimals.ai;

import com.smartanimals.advancement.FriendOfShadows;
import com.smartanimals.item.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class PiglinSilentBlade {
    public static final double SPAWN_CHANCE = 0.02D;
    public static final double DEATH_DROP_MIN_CHANCE = 2.0D / 3.0D;
    public static final double DEATH_DROP_MAX_CHANCE = 2.5D / 3.0D;
    public static final int DARKNESS_DURATION_TICKS = 100;
    public static final String DARK_CITY_PIGLIN_TAG = "smartanimals.dark_city_piglin";
    public static final double WARRIOR_AGGRO_RANGE_SQR = 144.0D;
    public static final int WARRIOR_AGGRO_INTERVAL_TICKS = 10;

    private PiglinSilentBlade() {
    }

    public static boolean rollSpawn(RandomSource random) {
        return rollSpawnValue(random.nextDouble());
    }

    public static boolean rollSpawnValue(double roll) {
        return roll < SPAWN_CHANCE;
    }

    public static boolean rollDeathDrop(RandomSource random) {
        double chance = deathDropChance(random.nextDouble());
        return random.nextDouble() < chance;
    }

    public static double deathDropChance(double roll) {
        return DEATH_DROP_MIN_CHANCE
                + roll * (DEATH_DROP_MAX_CHANCE - DEATH_DROP_MIN_CHANCE);
    }

    public static boolean rollDeathDropValue(double chanceRoll, double outcomeRoll) {
        return outcomeRoll < deathDropChance(chanceRoll);
    }

    public static boolean holdsSilentBlade(Piglin piglin) {
        return piglin.getMainHandItem().is(ModItems.SILENT_BLADE);
    }

    public static boolean isVisiblyHoldingSilentBlade(Player player) {
        return player.getMainHandItem().is(ModItems.SILENT_BLADE)
                || player.getOffhandItem().is(ModItems.SILENT_BLADE);
    }

    public static boolean isEligibleWarriorTarget(Piglin piglin, LivingEntity target) {
        return isDarkCityPiglin(piglin)
                && holdsSilentBlade(piglin)
                && target instanceof Player player
                && player.isAlive()
                && !player.isSpectator()
                && !player.getAbilities().instabuild
                && !isVisiblyHoldingSilentBlade(player)
                && !(player instanceof ServerPlayer serverPlayer
                        && FriendOfShadows.isAdvancementDone(serverPlayer))
                && piglin.distanceToSqr(player) <= WARRIOR_AGGRO_RANGE_SQR;
    }

    public static void setWarriorTarget(Piglin piglin, LivingEntity target) {
        if (isEligibleWarriorTarget(piglin, target)) {
            piglin.getBrain().setMemoryWithExpiry(
                    MemoryModuleType.ATTACK_TARGET, target, 100L);
        }
    }

    public static void clearWarriorTarget(Piglin piglin) {
        piglin.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    public static void markDarkCityPiglin(Piglin piglin) {
        piglin.addTag(DARK_CITY_PIGLIN_TAG);
    }

    public static boolean isDarkCityPiglin(Piglin piglin) {
        return piglin.entityTags().contains(DARK_CITY_PIGLIN_TAG);
    }

    public static ItemStack createBlade() {
        return new ItemStack(ModItems.SILENT_BLADE);
    }

    public static LivingEntity findWarriorTarget(Piglin piglin) {
        return selectNearestTarget(
                piglin.level().players(),
                player -> piglin.distanceToSqr(player),
                player -> !player.isAlive()
                        || player.isSpectator()
                        || player.getAbilities().instabuild
                        || isVisiblyHoldingSilentBlade(player)
                        || (player instanceof ServerPlayer serverPlayer
                                && FriendOfShadows.isAdvancementDone(serverPlayer)),
                WARRIOR_AGGRO_RANGE_SQR
        );
    }

    static <T> T selectNearestTarget(
            Iterable<? extends T> candidates,
            java.util.function.ToDoubleFunction<T> distanceSqr,
            java.util.function.Predicate<T> excluded,
            double maxDistanceSqr
    ) {
        T best = null;
        double bestDistance = maxDistanceSqr;
        for (T candidate : candidates) {
            double distance = distanceSqr.applyAsDouble(candidate);
            if (distance > bestDistance || excluded.test(candidate)) {
                continue;
            }
            bestDistance = distance;
            best = candidate;
        }
        return best;
    }

    public static void applyDarkness(LivingEntity entity) {
        entity.addEffect(new MobEffectInstance(
                MobEffects.DARKNESS,
                DARKNESS_DURATION_TICKS,
                0,
                false,
                false,
                true
        ));
    }
}
