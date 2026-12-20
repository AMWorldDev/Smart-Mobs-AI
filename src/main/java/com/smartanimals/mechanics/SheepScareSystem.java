package com.smartanimals.mechanics;

import com.smartanimals.entity.SheepScareState;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class SheepScareSystem {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    private static final int COOLDOWN_TICKS = 600;
    private static final int COOLDOWN_JITTER = 200;

    private static final int FIRST_SCARE_SPREAD = 100;

    private SheepScareSystem() {
    }

    public static boolean isActive(Sheep sheep) {
        return SheepScareState.isActive(sheep);
    }

    public static void tryScare(Sheep sheep, LivingEntity threat) {
        if (!(sheep.level() instanceof ServerLevel)
                || sheep.isBaby()
                || threat == null
                || !Mechanics.enabled(Mechanic.SHEEP_SCARE)
                || !SheepScareState.cooldownReady(sheep)
                || isActive(sheep)
                || !facesThreat(sheep, threat)) {
            return;
        }
        RandomSource random = sheep.getRandom();
        SheepScareState.startScare(
                sheep, COOLDOWN_TICKS + random.nextInt(COOLDOWN_JITTER));
        sheep.getNavigation().stop();
        LOGGER.info("[SheepScare] scare started for sheep #{}", sheep.getId());
    }

    public static void tick(Sheep sheep) {
        if (!(sheep.level() instanceof ServerLevel)) {
            return;
        }
        if (SheepScareState.cooldownUntil(sheep) < 0) {
            SheepScareState.setCooldownUntil(sheep,
                    (int) (sheep.level().getGameTime()
                            + sheep.getRandom().nextInt(FIRST_SCARE_SPREAD)));
        }
        int start = SheepScareState.scareStart(sheep);
        if (start < 0) {
            return;
        }
        long age = sheep.level().getGameTime() - start;
        if (age >= SheepScareState.ANIM_TICKS) {
            SheepScareState.clearScare(sheep);
            return;
        }
        sheep.getNavigation().stop();
    }

    private static boolean facesThreat(Sheep sheep, LivingEntity threat) {
        double dx = threat.getX() - sheep.getX();
        double dz = threat.getZ() - sheep.getZ();
        double distSq = dx * dx + dz * dz;
        if (distSq < 1.0E-4) {
            return true;
        }
        double inv = 1.0 / Math.sqrt(distSq);
        double dirX = dx * inv;
        double dirZ = dz * inv;
        double yawRad = Math.toRadians(sheep.getYRot());
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        return forwardX * dirX + forwardZ * dirZ > 0.1;
    }
}
