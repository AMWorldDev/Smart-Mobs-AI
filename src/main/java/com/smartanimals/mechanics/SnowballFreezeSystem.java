package com.smartanimals.mechanics;

import com.smartanimals.mixin.FrogVariantAccessor;
import com.smartanimals.mixin.PigVariantAccessor;
import com.smartanimals.entity.WinterZombieCompat;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.chicken.ChickenVariants;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.CowVariants;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.FrogVariants;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.pig.PigVariants;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

public final class SnowballFreezeSystem {

    private static final long SNOWBALL_WINDOW_TICKS = 20L * 60L;
    private static final int PLAYER_FREEZE_THRESHOLD = 10;
    private static final int MOB_FREEZE_THRESHOLD = 10;
    private static final int WINTER_VARIANT_THRESHOLD = 25;
    private static final int MAX_FREEZE_TICKS = 140;
    private static final long PLAYER_FREEZE_PER_HIT_TICKS = 20L;
    private static final int WINTER_REVERSION_TICKS = 15 * 20;

    private static final Map<LivingEntity, Deque<Long>> RECENT_SNOWBALL_HITS = new WeakHashMap<>();
    private static final Map<Player, Long> PLAYER_FREEZE_UNTIL = new WeakHashMap<>();
    private static final Map<Mob, Integer> WINTER_SUN_EXPOSURE_TICKS = new WeakHashMap<>();

    private static final java.util.Set<Mob> WINTER_FORMS =
            java.util.Collections.newSetFromMap(new WeakHashMap<>());

    private SnowballFreezeSystem() {
    }

    public static void onSnowballHit(Entity hitEntity) {
        onSnowballHit(hitEntity, 1);
    }

    public static void onSnowballHit(Entity hitEntity, int hitWeight) {
        if (!(hitEntity instanceof LivingEntity living)
                || living.level().isClientSide()
                || !living.isAlive()
                || (!(living instanceof Player)
                && (!(living instanceof Mob mob) || !hasWinterForm(mob)))) {
            return;
        }

        long gameTime = living.level().getGameTime();
        Deque<Long> hits = RECENT_SNOWBALL_HITS.computeIfAbsent(living, ignored -> new ArrayDeque<>());
        pruneExpiredHits(hits, gameTime);
        for (int i = 0; i < hitWeight; i++) {
            hits.addLast(gameTime);
        }
        if (living instanceof Player player) {
            if (hits.size() >= PLAYER_FREEZE_THRESHOLD) {
                long freezeUntil = Math.max(gameTime, PLAYER_FREEZE_UNTIL.getOrDefault(player, gameTime))
                        + PLAYER_FREEZE_PER_HIT_TICKS;
                PLAYER_FREEZE_UNTIL.put(player, freezeUntil);
            }
        } else {
            applySnowballHits(living, hits.size());
        }
    }

    public static void tick(LivingEntity living) {
        if (living.level().isClientSide() || !living.isAlive()) {
            return;
        }

        if (living instanceof Player player) {
            long gameTime = living.level().getGameTime();
            Long freezeUntil = PLAYER_FREEZE_UNTIL.get(player);
            if (freezeUntil != null) {
                if (gameTime < freezeUntil) {
                    player.setTicksFrozen(MAX_FREEZE_TICKS);
                } else {
                    PLAYER_FREEZE_UNTIL.remove(player);
                }
            }
        }

        Deque<Long> hits = RECENT_SNOWBALL_HITS.get(living);
        if (hits != null) {
            pruneExpiredHits(hits, living.level().getGameTime());
            if (hits.isEmpty()) {
                RECENT_SNOWBALL_HITS.remove(living);
            } else if (!(living instanceof Player)) {
                applySnowballHits(living, hits.size());
            }
        }

        if (living instanceof Mob mob && canRevertWinterForm(mob)) {
            revertWinterFormInSun(mob);
        }
    }

    private static void applySnowballHits(LivingEntity living, int hitCount) {
        if (living instanceof Player) {
            return;
        }

        if (!(living instanceof Mob mob) || !hasWinterForm(mob) || hitCount < MOB_FREEZE_THRESHOLD) {
            return;
        }

        if (hitCount >= WINTER_VARIANT_THRESHOLD) {
            Mob winterForm = transformToWinterForm(mob);
            Mob transformed = winterForm == null ? mob : winterForm;
            WINTER_FORMS.add(transformed);
            transformed.setTicksFrozen(MAX_FREEZE_TICKS);
            RECENT_SNOWBALL_HITS.remove(living);
            return;
        }

        int freezeTicks = 70 + (hitCount - MOB_FREEZE_THRESHOLD) * 5;
        living.setTicksFrozen(Math.max(living.getTicksFrozen(), freezeTicks));
    }

    private static boolean hasWinterForm(Mob mob) {
        return WinterZombieCompat.canBecomeWinterZombie(mob)
                || WinterZombieCompat.isWinterZombie(mob)
                || mob instanceof Skeleton
                || mob instanceof Stray
                || mob instanceof Cow
                || mob instanceof Pig
                || mob instanceof Chicken
                || mob instanceof Frog;
    }

    private static boolean canRevertWinterForm(Mob mob) {
        return WINTER_FORMS.contains(mob) && (WinterZombieCompat.isWinterZombie(mob)
                || mob instanceof Stray
                || mob instanceof Cow cow && cow.getVariant().is(CowVariants.COLD)
                || mob instanceof Pig pig && pig.getVariant().is(PigVariants.COLD)
                || mob instanceof Chicken chicken && chicken.getVariant().is(ChickenVariants.COLD)
                || mob instanceof Frog frog && frog.getVariant().is(FrogVariants.COLD));
    }

    private static Mob transformToWinterForm(Mob mob) {
        if (WinterZombieCompat.canBecomeWinterZombie(mob)) {
            return WinterZombieCompat.convertToWinterZombie(mob);
        }
        if (mob instanceof Skeleton skeleton) {
            return skeleton.convertTo(
                    EntityTypes.STRAY,
                    ConversionParams.single(skeleton, true, true),
                    EntitySpawnReason.CONVERSION,
                    ignored -> {}
            );
        }
        if (mob instanceof Stray) {
            return mob;
        }
        if (mob instanceof Cow cow) {
            if (!cow.getVariant().is(CowVariants.COLD)) {
                cow.setVariant(getVariant(cow.level().registryAccess(), Registries.COW_VARIANT, CowVariants.COLD));
            }
            return cow;
        }
        if (mob instanceof Pig pig) {
            if (!pig.getVariant().is(PigVariants.COLD)) {
                ((PigVariantAccessor) pig).smartAnimals$setVariant(
                        getVariant(pig.level().registryAccess(), Registries.PIG_VARIANT, PigVariants.COLD)
                );
            }
            return pig;
        }
        if (mob instanceof Chicken chicken) {
            if (!chicken.getVariant().is(ChickenVariants.COLD)) {
                chicken.setVariant(
                        getVariant(chicken.level().registryAccess(), Registries.CHICKEN_VARIANT, ChickenVariants.COLD)
                );
            }
            return chicken;
        }
        if (mob instanceof Frog frog) {
            if (!frog.getVariant().is(FrogVariants.COLD)) {
                ((FrogVariantAccessor) frog).smartAnimals$setVariant(
                        getVariant(frog.level().registryAccess(), Registries.FROG_VARIANT, FrogVariants.COLD)
                );
            }
            return frog;
        }
        return null;
    }

    private static void revertWinterFormInSun(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }

        if (!isSunnyNonWinterBiome(level, mob.blockPosition())) {
            WINTER_SUN_EXPOSURE_TICKS.remove(mob);
            return;
        }

        int exposureTicks = WINTER_SUN_EXPOSURE_TICKS.merge(mob, 1, Integer::sum);
        if (exposureTicks < WINTER_REVERSION_TICKS) {
            return;
        }

        WINTER_SUN_EXPOSURE_TICKS.remove(mob);
        WINTER_FORMS.remove(mob);
        if (WinterZombieCompat.isWinterZombie(mob)) {
            WinterZombieCompat.revertWinterZombie(mob);
        } else if (mob instanceof Stray stray) {
            stray.convertTo(
                    EntityTypes.SKELETON,
                    ConversionParams.single(stray, true, true),
                    EntitySpawnReason.CONVERSION,
                    ignored -> {}
            );
        } else if (mob instanceof Cow cow && cow.getVariant().is(CowVariants.COLD)) {
            cow.setVariant(getVariant(level.registryAccess(), Registries.COW_VARIANT, CowVariants.TEMPERATE));
        } else if (mob instanceof Pig pig && pig.getVariant().is(PigVariants.COLD)) {
            ((PigVariantAccessor) pig).smartAnimals$setVariant(
                    getVariant(level.registryAccess(), Registries.PIG_VARIANT, PigVariants.TEMPERATE)
            );
        } else if (mob instanceof Chicken chicken && chicken.getVariant().is(ChickenVariants.COLD)) {
            chicken.setVariant(
                    getVariant(level.registryAccess(), Registries.CHICKEN_VARIANT, ChickenVariants.TEMPERATE)
            );
        } else if (mob instanceof Frog frog && frog.getVariant().is(FrogVariants.COLD)) {
            ((FrogVariantAccessor) frog).smartAnimals$setVariant(
                    getVariant(level.registryAccess(), Registries.FROG_VARIANT, FrogVariants.TEMPERATE)
            );
        }
    }

    private static boolean isSunnyNonWinterBiome(ServerLevel level, BlockPos pos) {
        if (!level.isBrightOutside()
                || !level.canSeeSkyFromBelowWater(pos)
                || level.isRainingAt(pos)) {
            return false;
        }

        Biome biome = level.getBiome(pos).value();
        return biome.getPrecipitationAt(pos, level.getSeaLevel()) != Biome.Precipitation.SNOW;
    }

    private static <T> Holder<T> getVariant(
            RegistryAccess registryAccess,
            ResourceKey<? extends net.minecraft.core.Registry<T>> registryKey,
            ResourceKey<T> variantKey
    ) {
        HolderGetter<T> variants = registryAccess.lookupOrThrow(registryKey);
        return variants.getOrThrow(variantKey);
    }

    private static void pruneExpiredHits(Deque<Long> hits, long currentTime) {
        while (!hits.isEmpty() && currentTime - hits.peekFirst() >= SNOWBALL_WINDOW_TICKS) {
            hits.removeFirst();
        }
    }
}
