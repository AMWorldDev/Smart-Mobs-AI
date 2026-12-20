package com.smartanimals.mechanics;

import com.smartanimals.entity.CowScareState;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CowScareSystem {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    private static final int COOLDOWN_TICKS = 600;
    private static final int COOLDOWN_JITTER = 200;

    private static final int FIRST_SCARE_SPREAD = 100;

    private CowScareSystem() {
    }

    public static boolean isActive(Cow cow) {
        return CowScareState.isActive(cow);
    }

    public static void tryScare(Cow cow, LivingEntity threat) {
        if (!(cow.level() instanceof ServerLevel)
                || cow.isBaby()
                || threat == null
                || !Mechanics.enabled(Mechanic.SHEEP_SCARE)
                || !CowScareState.cooldownReady(cow)
                || isActive(cow)
                || !facesThreat(cow, threat)) {
            return;
        }
        RandomSource random = cow.getRandom();
        CowScareState.startScare(
                cow, COOLDOWN_TICKS + random.nextInt(COOLDOWN_JITTER));
        cow.getNavigation().stop();
        LOGGER.info("[CowScare] scare started for cow #{}", cow.getId());
    }

    public static void tick(Cow cow) {
        if (!(cow.level() instanceof ServerLevel)) {
            return;
        }
        if (CowScareState.cooldownUntil(cow) < 0) {
            CowScareState.setCooldownUntil(cow,
                    (int) (cow.level().getGameTime()
                            + cow.getRandom().nextInt(FIRST_SCARE_SPREAD)));
        }
        int start = CowScareState.scareStart(cow);
        if (start < 0) {
            return;
        }
        long age = cow.level().getGameTime() - start;
        if (age >= CowScareState.ANIM_TICKS) {
            CowScareState.clearScare(cow);
            return;
        }
        cow.getNavigation().stop();
    }

    private static boolean facesThreat(Cow cow, LivingEntity threat) {
        double dx = threat.getX() - cow.getX();
        double dz = threat.getZ() - cow.getZ();
        double distSq = dx * dx + dz * dz;
        if (distSq < 1.0E-4) {
            return true;
        }
        double inv = 1.0 / Math.sqrt(distSq);
        double dirX = dx * inv;
        double dirZ = dz * inv;
        double yawRad = Math.toRadians(cow.getYRot());
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        return forwardX * dirX + forwardZ * dirZ > 0.1;
    }
}
