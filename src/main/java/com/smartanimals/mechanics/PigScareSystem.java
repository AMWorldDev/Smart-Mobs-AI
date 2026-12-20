package com.smartanimals.mechanics;

import com.smartanimals.entity.PigScareState;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class PigScareSystem {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    private static final int COOLDOWN_TICKS = 600;
    private static final int COOLDOWN_JITTER = 200;

    private static final int FIRST_SCARE_SPREAD = 100;

    private PigScareSystem() {
    }

    public static boolean isActive(Pig pig) {
        return PigScareState.isActive(pig);
    }

    public static void tryScare(Pig pig, LivingEntity threat) {
        if (!(pig.level() instanceof ServerLevel)
                || pig.isBaby()
                || threat == null
                || !Mechanics.enabled(Mechanic.SHEEP_SCARE)
                || !PigScareState.cooldownReady(pig)
                || isActive(pig)
                || !facesThreat(pig, threat)) {
            return;
        }
        RandomSource random = pig.getRandom();
        PigScareState.startScare(
                pig, COOLDOWN_TICKS + random.nextInt(COOLDOWN_JITTER));
        pig.getNavigation().stop();
        LOGGER.info("[PigScare] scare started for pig #{}", pig.getId());
    }

    public static void tick(Pig pig) {
        if (!(pig.level() instanceof ServerLevel)) {
            return;
        }
        if (PigScareState.cooldownUntil(pig) < 0) {
            PigScareState.setCooldownUntil(pig,
                    (int) (pig.level().getGameTime()
                            + pig.getRandom().nextInt(FIRST_SCARE_SPREAD)));
        }
        int start = PigScareState.scareStart(pig);
        if (start < 0) {
            return;
        }
        long age = pig.level().getGameTime() - start;
        if (age >= PigScareState.ANIM_TICKS) {
            PigScareState.clearScare(pig);
            return;
        }
        pig.getNavigation().stop();
    }

    private static boolean facesThreat(Pig pig, LivingEntity threat) {
        double dx = threat.getX() - pig.getX();
        double dz = threat.getZ() - pig.getZ();
        double distSq = dx * dx + dz * dz;
        if (distSq < 1.0E-4) {
            return true;
        }
        double inv = 1.0 / Math.sqrt(distSq);
        double dirX = dx * inv;
        double dirZ = dz * inv;
        double yawRad = Math.toRadians(pig.getYRot());
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        return forwardX * dirX + forwardZ * dirZ > 0.1;
    }
}
